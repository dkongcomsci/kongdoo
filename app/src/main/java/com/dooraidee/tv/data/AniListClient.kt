package com.dooraidee.tv.data

import com.dooraidee.tv.model.Category
import com.dooraidee.tv.model.MediaItem
import com.dooraidee.tv.model.Platform
import com.dooraidee.tv.model.SortMode
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

class AniListClient {

    companion object {
        private const val ENDPOINT = "https://graphql.anilist.co"
        private const val SECONDS_PER_WEEK = 7L * 86_400L
        private val HTML_TAG_REGEX = Regex("<[^>]*>")
        private val WHITESPACE_REGEX = Regex("\\s+")

        private const val MEDIA_FIELDS = """
                  id
                  title {
                    romaji
                    english
                    native
                  }
                  description(asHtml: false)
                  coverImage {
                    extraLarge
                    large
                  }
                  bannerImage
                  startDate {
                    year
                    month
                    day
                  }
                  episodes
                  status
                  updatedAt
                  nextAiringEpisode {
                    episode
                    airingAt
                  }
                  trailer {
                    id
                    site
                  }
                  averageScore
                  popularity
                  trending
                  genres
                  externalLinks {
                    site
                    url
                  }
        """

        private const val MEDIA_QUERY = """
            query (${"$"}sort: [MediaSort], ${"$"}page: Int, ${"$"}perPage: Int) {
              Page(page: ${"$"}page, perPage: ${"$"}perPage) {
                media(type: ANIME, status_not: NOT_YET_RELEASED, sort: ${"$"}sort, isAdult: false) {
$MEDIA_FIELDS
                }
              }
            }
        """

        private const val RELEASING_QUERY = """
            query (${"$"}page: Int, ${"$"}perPage: Int) {
              Page(page: ${"$"}page, perPage: ${"$"}perPage) {
                media(type: ANIME, status: RELEASING, status_not: NOT_YET_RELEASED, sort: [UPDATED_AT_DESC, POPULARITY_DESC], isAdult: false) {
$MEDIA_FIELDS
                }
              }
            }
        """
    }

    suspend fun fetchAnimeCatalog(): List<MediaItem> = coroutineScope {
        val trendingDeferred = async { queryBySort("TRENDING_DESC", page = 1, perPage = 25, markTrending = true) }
        val popularDeferred = async { queryBySort("POPULARITY_DESC", page = 1, perPage = 25, markTrending = false) }
        val newestDeferred = async { queryBySort("START_DATE_DESC", page = 1, perPage = 25, markTrending = false) }
        val releasingDeferred = async { queryReleasing(page = 1, perPage = 25) }

        val merged = LinkedHashMap<String, MediaItem>()
        for (item in trendingDeferred.await() + releasingDeferred.await() + popularDeferred.await() + newestDeferred.await()) {
            val existing = merged[item.id]
            if (existing == null) {
                merged[item.id] = item
            } else if (item.isTrending && !existing.isTrending) {
                merged[item.id] = existing.copy(isTrending = true)
            }
        }
        merged.values.toList()
    }

    suspend fun fetchAnimePage(
        page: Int,
        sortMode: SortMode,
        platform: Platform? = null
    ): List<MediaItem> {
        val sort = when (sortMode) {
            SortMode.NEWEST -> "START_DATE_DESC"
            SortMode.IMDB -> "SCORE_DESC"
            SortMode.POPULAR -> "POPULARITY_DESC"
        }
        val items = queryBySort(sort = sort, page = page.coerceAtLeast(1), perPage = 25, markTrending = false)
        return if (platform != null) {
            items.filter { platform in it.platforms }
        } else {
            items
        }
    }

    suspend fun queryBySort(
        sort: String,
        page: Int = 1,
        perPage: Int = 25,
        markTrending: Boolean = false
    ): List<MediaItem> {
        val payload = JSONObject().apply {
            put("query", MEDIA_QUERY)
            put("variables", JSONObject().apply {
                put("sort", sort)
                put("page", page)
                put("perPage", perPage)
            })
        }

        val body = HttpHelper.postJson(ENDPOINT, payload.toString()) ?: return emptyList()
        return parseResponse(body, markTrending)
    }

    suspend fun queryReleasing(page: Int = 1, perPage: Int = 25): List<MediaItem> {
        val payload = JSONObject().apply {
            put("query", RELEASING_QUERY)
            put("variables", JSONObject().apply {
                put("page", page)
                put("perPage", perPage)
            })
        }

        val body = HttpHelper.postJson(ENDPOINT, payload.toString()) ?: return emptyList()
        return parseResponse(body, markTrending = false)
    }

    private fun parseResponse(jsonBody: String, markTrending: Boolean): List<MediaItem> {
        return try {
            val mediaArray = JSONObject(jsonBody)
                .optJSONObject("data")
                ?.optJSONObject("Page")
                ?.optJSONArray("media")
                ?: return emptyList()

            val items = ArrayList<MediaItem>(mediaArray.length())
            for (i in 0 until mediaArray.length()) {
                val obj = mediaArray.optJSONObject(i) ?: continue
                val id = obj.optInt("id", -1)
                if (id <= 0) continue

                val titleObj = obj.optJSONObject("title")
                val english = titleObj?.optString("english").orEmpty().takeIf { it != "null" }.orEmpty()
                val romaji = titleObj?.optString("romaji").orEmpty().takeIf { it != "null" }.orEmpty()

                val title = when {
                    TmdbClient.isReadableThaiOrEnglish(english) -> english
                    TmdbClient.isReadableThaiOrEnglish(romaji) -> romaji
                    else -> continue
                }
                val subtitle = if (TmdbClient.isReadableThaiOrEnglish(romaji) &&
                    !romaji.equals(title, ignoreCase = true)
                ) {
                    romaji
                } else {
                    ""
                }

                val rawDescription = obj.optString("description").takeIf { it != "null" }.orEmpty()
                val cleanedDescription = rawDescription
                    .replace(HTML_TAG_REGEX, " ")
                    .replace("&amp;", "&")
                    .replace("&quot;", "\"")
                    .replace("&#39;", "'")
                    .replace("&lt;", "<")
                    .replace("&gt;", ">")
                    .replace("&nbsp;", " ")
                    .replace(WHITESPACE_REGEX, " ")
                    .trim()
                val overview = if (TmdbClient.isReadableThaiOrEnglish(cleanedDescription)) {
                    cleanedDescription
                } else {
                    "อนิเมะยอดนิยมจาก AniList"
                }

                val coverObj = obj.optJSONObject("coverImage")
                val posterUrl = coverObj?.optString("extraLarge").orEmpty()
                    .takeIf { it.isNotBlank() && it != "null" }
                    ?: coverObj?.optString("large").orEmpty().takeIf { it.isNotBlank() && it != "null" }
                    ?: ""
                val bannerUrl = obj.optString("bannerImage")
                    .takeIf { it.isNotBlank() && it != "null" }
                    ?: posterUrl

                val startDateObj = obj.optJSONObject("startDate")
                val yearInt = startDateObj?.optInt("year", 0) ?: 0
                val monthInt = startDateObj?.optInt("month", 1)?.coerceIn(1, 12) ?: 1
                val dayInt = startDateObj?.optInt("day", 1)?.coerceIn(1, 28) ?: 1
                val year = if (yearInt > 0) yearInt.toString() else ""
                val releaseDate = if (yearInt > 0) {
                    String.format(Locale.US, "%04d-%02d-%02d", yearInt, monthInt, dayInt)
                } else {
                    ""
                }

                val episodes = obj.optInt("episodes", 0).takeIf { it > 0 }
                val status = obj.optString("status")
                if (status.equals("NOT_YET_RELEASED", ignoreCase = true)) continue
                if (releaseDate.isNotBlank() && releaseDate > todayIso()) continue
                val updatedAt = obj.optLong("updatedAt", 0L)
                val nextAiringObj = obj.optJSONObject("nextAiringEpisode")
                val nextEp = nextAiringObj?.optInt("episode", 0) ?: 0
                val nextAiringAt = nextAiringObj?.optLong("airingAt", 0L) ?: 0L

                val latestEpisodeNumber = when {
                    nextEp > 1 -> nextEp - 1
                    status == "FINISHED" && episodes != null && episodes > 1 -> episodes
                    else -> null
                }
                val latestEpisodeDate = if (status == "RELEASING") {
                    val lastAiredEpoch = when {
                        nextAiringAt > SECONDS_PER_WEEK -> nextAiringAt - SECONDS_PER_WEEK
                        updatedAt > 0L -> updatedAt
                        else -> 0L
                    }
                    if (lastAiredEpoch > 0L) formatEpochDate(lastAiredEpoch) else null
                } else {
                    null
                }

                val avgScore = obj.optInt("averageScore", 0)
                val rating = if (avgScore > 0) ((avgScore / 10.0) * 10.0).roundToInt() / 10.0 else null

                val popularity = obj.optInt("popularity", 0)
                val trending = obj.optInt("trending", 0)
                val popularityScore = (popularity / 1000.0) + (trending * 2.0)

                val genresArr = obj.optJSONArray("genres")
                val genres = if (genresArr != null) {
                    (0 until genresArr.length()).mapNotNull { idx ->
                        genresArr.optString(idx).takeIf { it.isNotBlank() }
                    }
                } else {
                    emptyList()
                }

                val platforms = LinkedHashSet<Platform>()
                val directLinks = LinkedHashMap<Platform, String>()

                val trailerObj = obj.optJSONObject("trailer")
                val trailerSite = trailerObj?.optString("site").orEmpty()
                val trailerId = trailerObj?.optString("id").orEmpty().takeIf { it != "null" }.orEmpty()
                if (trailerSite.equals("youtube", ignoreCase = true) && trailerId.isNotBlank()) {
                    directLinks[Platform.YOUTUBE] = "https://www.youtube.com/watch?v=$trailerId"
                }

                val linksArr = obj.optJSONArray("externalLinks")
                if (linksArr != null) {
                    for (j in 0 until linksArr.length()) {
                        val linkObj = linksArr.optJSONObject(j) ?: continue
                        val site = linkObj.optString("site")
                        val url = linkObj.optString("url")
                        val platform = Platform.fromAniListSite(site) ?: continue
                        if (platform == Platform.YOUTUBE) {
                            if (url.isNotBlank() && Platform.YOUTUBE !in directLinks) {
                                directLinks[Platform.YOUTUBE] = url
                            }
                            continue
                        }
                        platforms.add(platform)
                        if (url.isNotBlank() && platform !in directLinks) {
                            directLinks[platform] = url
                        }
                    }
                }
                if (platforms.none { it in Platform.browsePlatforms }) {
                    continue
                }

                items.add(
                    MediaItem(
                        id = "anilist_$id",
                        title = title,
                        subtitle = subtitle,
                        overview = overview,
                        posterUrl = posterUrl,
                        backdropUrl = bannerUrl,
                        releaseDate = releaseDate,
                        year = year,
                        imdbRating = rating,
                        imdbId = null,
                        category = Category.ANIME,
                        platforms = platforms.toList(),
                        directLinks = directLinks,
                        isTrending = markTrending || trending > 20,
                        popularityScore = popularityScore,
                        genres = genres,
                        episodeCount = episodes ?: latestEpisodeNumber,
                        latestEpisodeNumber = latestEpisodeNumber,
                        latestEpisodeDate = latestEpisodeDate
                    )
                )
            }
            items
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun formatEpochDate(epochSeconds: Long): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(Date(epochSeconds * 1000L))
    }

    private fun todayIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}
