package com.dooraidee.tv.data

import com.dooraidee.tv.model.Category
import com.dooraidee.tv.model.MediaItem
import com.dooraidee.tv.model.Platform
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

class JustWatchClient {

    private val cache = ConcurrentHashMap<String, Map<Platform, String>>()

    suspend fun fetchDirectLinks(item: MediaItem): Map<Platform, String> {
        val searchTitle = item.subtitle.ifBlank { item.title }.trim()
        if (searchTitle.isBlank()) return emptyList<Pair<Platform, String>>().toMap()

        val cacheKey = "${searchTitle.lowercase()}|${item.year}|${item.category.name}"
        cache[cacheKey]?.let { return it }

        val merged = LinkedHashMap(queryCountry(searchTitle, "TH", item))

        // If title is on Disney+ but TH only returned hotstar.com (or no disneyplus.com offer),
        // fall back to SG to get a real www.disneyplus.com / disneyplus:// title URL.
        if (Platform.DISNEY_PLUS in item.platforms && Platform.DISNEY_PLUS !in merged) {
            val sgOffers = queryCountry(searchTitle, "SG", item)
            sgOffers[Platform.DISNEY_PLUS]?.let { merged[Platform.DISNEY_PLUS] = it }
        }

        cache[cacheKey] = merged
        return merged
    }

    private suspend fun queryCountry(
        searchTitle: String,
        country: String,
        item: MediaItem
    ): Map<Platform, String> {
        val payload = JSONObject().apply {
            put("operationName", "GetSearchTitles")
            put("query", SEARCH_QUERY)
            put("variables", JSONObject().apply {
                put("searchQuery", searchTitle)
                put("country", country)
                put("language", "en")
                put("first", 5)
            })
        }

        val body = withTimeoutOrNull(4_000L) {
            HttpHelper.postJson(ENDPOINT, payload.toString())
        } ?: return emptyMap()

        return parseBestMatchOffers(body, item, searchTitle)
    }

    private fun parseBestMatchOffers(
        jsonBody: String,
        item: MediaItem,
        searchTitle: String
    ): Map<Platform, String> {
        return try {
            val edges = JSONObject(jsonBody)
                .optJSONObject("data")
                ?.optJSONObject("popularTitles")
                ?.optJSONArray("edges")
                ?: return emptyMap()

            val targetType = if (item.category == Category.MOVIE) "MOVIE" else "SHOW"
            val targetYear = item.year.toIntOrNull()
            val normalizedQuery = searchTitle.lowercase().trim()

            var bestNode: JSONObject? = null
            var bestScore = Int.MIN_VALUE

            for (i in 0 until edges.length()) {
                val node = edges.optJSONObject(i)?.optJSONObject("node") ?: continue
                val objectType = node.optString("objectType")
                val content = node.optJSONObject("content") ?: continue
                val nodeTitle = content.optString("title").trim()
                val nodeYear = content.optInt("originalReleaseYear", 0).takeIf { it > 0 }

                var score = 0
                if (objectType.equals(targetType, ignoreCase = true)) score += 10
                val normNodeTitle = nodeTitle.lowercase()
                when {
                    normNodeTitle == normalizedQuery -> score += 20
                    normNodeTitle.contains(normalizedQuery) || normalizedQuery.contains(normNodeTitle) -> score += 10
                }
                if (targetYear != null && nodeYear != null) {
                    val diff = abs(targetYear - nodeYear)
                    score += when {
                        diff == 0 -> 15
                        diff == 1 -> 8
                        diff <= 3 -> 2
                        else -> -5
                    }
                }
                val offersCount = node.optJSONArray("offers")?.length() ?: 0
                if (offersCount > 0) score += 3

                if (score > bestScore) {
                    bestScore = score
                    bestNode = node
                }
            }

            val offers = bestNode?.optJSONArray("offers") ?: return emptyMap()
            extractPlatformUrls(offers)
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun extractPlatformUrls(offers: JSONArray): Map<Platform, String> {
        val bestByPlatform = LinkedHashMap<Platform, Pair<Int, String>>()

        for (i in 0 until offers.length()) {
            val offer = offers.optJSONObject(i) ?: continue
            val pkg = offer.optJSONObject("package") ?: continue
            val platform = mapPackageToPlatform(
                shortName = pkg.optString("shortName"),
                technicalName = pkg.optString("technicalName"),
                clearName = pkg.optString("clearName")
            ) ?: continue

            val monetization = offer.optString("monetizationType").uppercase()
            val priority = when (monetization) {
                "FLATRATE" -> 3
                "FREE", "ADS" -> 2
                else -> 1
            }

            val url = normalizeOfferUrl(
                deeplinkUrl = offer.optString("deeplinkURL").takeIf { it.isNotBlank() && it != "null" },
                standardWebUrl = offer.optString("standardWebURL").takeIf { it.isNotBlank() && it != "null" },
                platform = platform
            ) ?: continue

            val existing = bestByPlatform[platform]
            if (existing == null || priority > existing.first) {
                bestByPlatform[platform] = priority to url
            }
        }

        return bestByPlatform.mapValues { it.value.second }
    }

    companion object {
        private const val ENDPOINT = "https://apis.justwatch.com/graphql"
        private val INTENT_SCHEME_REGEX = Regex(";scheme=([^;]+)")

        private const val SEARCH_QUERY = """
            query GetSearchTitles(${"$"}searchQuery: String!, ${"$"}country: Country!, ${"$"}language: Language!, ${"$"}first: Int!) {
              popularTitles(
                country: ${"$"}country
                filter: { searchQuery: ${"$"}searchQuery }
                first: ${"$"}first
              ) {
                edges {
                  node {
                    objectType
                    content(country: ${"$"}country, language: ${"$"}language) {
                      title
                      originalReleaseYear
                    }
                    offers(country: ${"$"}country, platform: ANDROID_TV) {
                      monetizationType
                      standardWebURL
                      deeplinkURL(platform: ANDROID_TV)
                      package {
                        technicalName
                        shortName
                        clearName
                      }
                    }
                  }
                }
              }
            }
        """

        fun mapPackageToPlatform(
            shortName: String,
            technicalName: String,
            clearName: String
        ): Platform? {
            val s = shortName.trim().lowercase()
            val t = technicalName.trim().lowercase()
            val c = clearName.trim().lowercase()
            return when {
                s == "nfx" || t == "netflix" || c == "netflix" -> Platform.NETFLIX
                s in setOf("prv", "amp") || "prime" in t || "prime video" in c -> Platform.PRIME_VIDEO
                s in setOf("dnp", "dnp_th", "hts") || "disney" in t || "disney" in c -> Platform.DISNEY_PLUS
                s in setOf("mxx", "hbm", "max") || t in setOf("max", "hbomax") || c in setOf("max", "hbo max") -> Platform.HBO_MAX
                s == "cru" || "crunchyroll" in t || "crunchyroll" in c -> Platform.CRUNCHYROLL
                s == "iqi" || "iqiyi" in t || "iqiyi" in c -> Platform.IQIYI
                else -> null
            }
        }

        fun normalizeOfferUrl(
            deeplinkUrl: String?,
            standardWebUrl: String?,
            platform: Platform
        ): String? {
            val unwrappedDeeplink = deeplinkUrl?.trim()?.let { unwrapIntentUri(it) }
            val normalizedWeb = standardWebUrl?.trim()?.takeIf { it.isNotBlank() }?.let {
                rewriteTvHost(it, platform)
            }
            val normalizedDeeplink = unwrappedDeeplink?.let { rewriteTvHost(it, platform) }

            return when (platform) {
                // Crunchyroll Android TV only accepts crunchyroll:// scheme, not https://www.crunchyroll.com
                Platform.CRUNCHYROLL -> {
                    normalizedDeeplink?.takeIf { it.startsWith("crunchyroll://", ignoreCase = true) }
                }

                // Keep only real disneyplus.com / disneyplus:// URLs (drop hotstar.com so SG fallback triggers)
                Platform.DISNEY_PLUS -> {
                    val isDisneyPlusUrl: (String) -> Boolean = { u ->
                        val lower = u.lowercase()
                        lower.startsWith("disneyplus://") ||
                            lower.contains("://www.disneyplus.com/") ||
                            lower.contains("://disneyplus.com/")
                    }
                    normalizedWeb?.takeIf(isDisneyPlusUrl)
                        ?: normalizedDeeplink?.takeIf(isDisneyPlusUrl)
                }

                // Prefer clean title detail standardWebURL when available (opens title page), else unwrapped Android TV deeplink
                else -> normalizedWeb ?: normalizedDeeplink
            }
        }

        internal fun unwrapIntentUri(uri: String): String? {
            if (uri.isBlank()) return null
            if (!uri.startsWith("intent://", ignoreCase = true)) return uri
            val hashIdx = uri.indexOf("#Intent;")
            if (hashIdx <= 9) return null
            val body = uri.substring(9, hashIdx)
            val scheme = INTENT_SCHEME_REGEX.find(uri.substring(hashIdx))?.groupValues?.getOrNull(1)
                ?: "https"
            return "$scheme://$body"
        }

        private fun rewriteTvHost(url: String, platform: Platform): String {
            return when (platform) {
                Platform.NETFLIX -> url.replace("/watch/", "/title/", ignoreCase = true)
                Platform.PRIME_VIDEO -> url
                    .replace("https://www.primevideo.com/", "https://app.primevideo.com/", ignoreCase = true)
                    .replace("https://app.primevideo.com/watch?", "https://app.primevideo.com/detail?", ignoreCase = true)
                Platform.IQIYI -> url.replace("https://www.iq.com/", "https://iq.com/", ignoreCase = true)
                else -> url
            }
        }
    }
}
