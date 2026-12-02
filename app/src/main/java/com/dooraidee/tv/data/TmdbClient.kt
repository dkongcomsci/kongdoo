package com.dooraidee.tv.data

import com.dooraidee.tv.model.Category
import com.dooraidee.tv.model.MediaItem
import com.dooraidee.tv.model.Platform
import com.dooraidee.tv.model.SortMode
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class TmdbClient(private val apiKey: String) {

    companion object {
        private const val BASE_URL = "https://api.themoviedb.org/3"
        private const val POSTER_BASE = "https://image.tmdb.org/t/p/w500"
        private const val BACKDROP_BASE = "https://image.tmdb.org/t/p/w1280"
        private const val REGION_TH = "TH"
        private const val LANGUAGE_TH = "th-TH"
        private const val LANGUAGE_EN = "en-US"
        private const val ALL_TH_PROVIDER_IDS = "8|337|122|1899|384|119|9|283|581"

        fun isReadableThaiOrEnglish(text: String): Boolean {
            if (text.isBlank()) return false
            var totalLetters = 0
            var readableLetters = 0
            var digitCount = 0
            for (ch in text) {
                when {
                    Character.isLetter(ch) -> {
                        totalLetters++
                        val isThai = ch in '\u0E00'..'\u0E7F'
                        val isLatin = ch in '\u0041'..'\u005A' ||
                            ch in '\u0061'..'\u007A' ||
                            ch in '\u00C0'..'\u024F'
                        if (isThai || isLatin) readableLetters++
                    }

                    Character.isDigit(ch) -> digitCount++
                }
            }
            if (totalLetters == 0) return digitCount > 0
            return (readableLetters.toDouble() / totalLetters.toDouble()) >= 0.80
        }

        private val GENRE_MAP = mapOf(
            28 to "แอ็กชัน",
            12 to "ผจญภัย",
            16 to "แอนิเมชัน",
            35 to "ตลก",
            80 to "อาชญากรรม",
            99 to "สารคดี",
            18 to "ดราม่า",
            10751 to "ครอบครัว",
            14 to "แฟนตาซี",
            36 to "ประวัติศาสตร์",
            27 to "สยองขวัญ",
            10402 to "ดนตรี",
            9648 to "ลึกลับ",
            10749 to "โรแมนติก",
            878 to "ไซไฟ",
            53 to "ระทึกขวัญ",
            10752 to "สงคราม",
            10759 to "แอ็กชัน & ผจญภัย",
            10765 to "ไซไฟ & แฟนตาซี"
        )
    }

    suspend fun fetchCatalog(): List<MediaItem> {
        if (apiKey.isBlank()) return emptyList()

        return coroutineScope {
            val trendingDeferred = async { fetchTrending() }
            val moviesP1Deferred = async { discover("movie", page = 1) }
            val moviesP2Deferred = async { discover("movie", page = 2) }
            val seriesP1Deferred = async { discover("tv", page = 1) }
            val seriesP2Deferred = async { discover("tv", page = 2) }
            val onTheAirDeferred = async { fetchOnTheAir() }

            val merged = LinkedHashMap<String, RawTmdbEntry>()
            for (entry in trendingDeferred.await()) {
                merged[entry.key] = entry
            }
            val additional = onTheAirDeferred.await() +
                moviesP1Deferred.await() +
                seriesP1Deferred.await() +
                moviesP2Deferred.await() +
                seriesP2Deferred.await()

            for (entry in additional) {
                val existing = merged[entry.key]
                if (existing == null) {
                    merged[entry.key] = entry
                } else if (existing.item.overview.isBlank() && entry.item.overview.isNotBlank()) {
                    merged[entry.key] = existing.copy(
                        item = existing.item.copy(overview = entry.item.overview)
                    )
                }
            }

            // Enrich with real TH flatrate watch providers (no fake defaults) and drop unstreamable items
            val entries = merged.values.take(48)
            val tvKeysToEnrich = entries.asSequence()
                .filter { it.mediaType == "tv" }
                .take(15)
                .map { it.key }
                .toSet()

            entries.mapIndexed { idx, entry ->
                async {
                    val providersDeferred = async {
                        withTimeoutOrNull(4_000L) { fetchWatchProviders(entry.mediaType, entry.tmdbId) }
                    }
                    val imdbDeferred = if (idx < 24) {
                        async { withTimeoutOrNull(4_000L) { fetchImdbId(entry.mediaType, entry.tmdbId) } }
                    } else null
                    val episodeDeferred = if (entry.key in tvKeysToEnrich) {
                        async { withTimeoutOrNull(4_000L) { fetchTvEpisodeDetails(entry.tmdbId) } }
                    } else null

                    val providersResult = providersDeferred.await()
                    val platforms = providersResult?.first.orEmpty()
                    if (platforms.isEmpty()) return@async null

                    val imdbId = imdbDeferred?.await()
                    val epDetails = episodeDeferred?.await()

                    entry.item.copy(
                        imdbId = imdbId ?: entry.item.imdbId,
                        platforms = platforms,
                        directLinks = entry.item.directLinks,
                        episodeCount = epDetails?.episodeCount ?: entry.item.episodeCount,
                        latestEpisodeNumber = epDetails?.latestEpisodeNumber ?: entry.item.latestEpisodeNumber,
                        latestEpisodeDate = epDetails?.latestEpisodeDate ?: entry.item.latestEpisodeDate
                    )
                }
            }.awaitAll().filterNotNull()
        }
    }

    suspend fun fetchByPlatform(platform: Platform, page: Int = 1): List<MediaItem> {
        if (apiKey.isBlank()) return emptyList()
        if (platform.tmdbProviderIds.isEmpty() && platform != Platform.IQIYI) return emptyList()
        val providerParam = HttpHelper.encodeQuery(platform.tmdbProviderIds.joinToString("|"))
        val today = todayIso()

        return coroutineScope {
            val movieDeferred = if (platform.tmdbProviderIds.isNotEmpty()) {
                async<List<RawTmdbEntry>> {
                    val baseUrl = "$BASE_URL/discover/movie" +
                        "?api_key=${HttpHelper.encodeQuery(apiKey)}" +
                        "&watch_region=$REGION_TH" +
                        "&with_watch_monetization_types=flatrate" +
                        "&with_watch_providers=$providerParam" +
                        "&primary_release_date.lte=$today" +
                        "&sort_by=popularity.desc" +
                        "&vote_count.gte=20" +
                        "&page=$page"
                    fetchListWithEnFallback(baseUrl, defaultMediaType = "movie", isTrending = false)
                }
            } else null

            val tvDeferred = if (platform.tmdbProviderIds.isNotEmpty()) {
                async<List<RawTmdbEntry>> {
                    val baseUrl = "$BASE_URL/discover/tv" +
                        "?api_key=${HttpHelper.encodeQuery(apiKey)}" +
                        "&watch_region=$REGION_TH" +
                        "&with_watch_monetization_types=flatrate" +
                        "&with_watch_providers=$providerParam" +
                        "&first_air_date.lte=$today" +
                        "&sort_by=popularity.desc" +
                        "&vote_count.gte=20" +
                        "&page=$page"
                    fetchListWithEnFallback(baseUrl, defaultMediaType = "tv", isTrending = false)
                }
            } else null

            val iqiyiNetworkDeferred = if (platform == Platform.IQIYI) {
                async<List<RawTmdbEntry>> {
                    val baseUrl = "$BASE_URL/discover/tv" +
                        "?api_key=${HttpHelper.encodeQuery(apiKey)}" +
                        "&with_networks=1330" +
                        "&first_air_date.lte=$today" +
                        "&sort_by=popularity.desc" +
                        "&page=$page"
                    fetchListWithEnFallback(baseUrl, defaultMediaType = "tv", isTrending = false)
                }
            } else null

            val combined = LinkedHashMap<String, MediaItem>()
            val allEntries = movieDeferred?.await().orEmpty() +
                tvDeferred?.await().orEmpty() +
                iqiyiNetworkDeferred?.await().orEmpty()
            for (entry in allEntries) {
                if (entry.item.id !in combined) {
                    combined[entry.item.id] = entry.item.copy(platforms = listOf(platform))
                }
            }
            combined.values.toList()
        }
    }

    suspend fun fetchDiscoverPage(
        category: Category?,
        page: Int,
        sortMode: SortMode
    ): List<MediaItem> {
        if (apiKey.isBlank()) return emptyList()
        val today = todayIso()
        val providersParam = HttpHelper.encodeQuery(ALL_TH_PROVIDER_IDS)

        suspend fun query(mediaType: String, extraParams: String = ""): List<MediaItem> {
            val sortParam = when (sortMode) {
                SortMode.NEWEST -> if (mediaType == "movie") {
                    "primary_release_date.desc&vote_count.gte=20"
                } else {
                    "first_air_date.desc&vote_count.gte=20"
                }

                SortMode.IMDB -> "vote_average.desc&vote_count.gte=100"
                SortMode.POPULAR -> "popularity.desc"
            }
            val dateCap = if (mediaType == "movie") {
                "&primary_release_date.lte=$today"
            } else {
                "&first_air_date.lte=$today"
            }
            val baseUrl = "$BASE_URL/discover/$mediaType" +
                "?api_key=${HttpHelper.encodeQuery(apiKey)}" +
                "&watch_region=$REGION_TH" +
                "&with_watch_monetization_types=flatrate" +
                "&with_watch_providers=$providersParam" +
                dateCap +
                "&sort_by=$sortParam" +
                "&page=$page$extraParams"
            val rawEntries = fetchListWithEnFallback(baseUrl, defaultMediaType = mediaType, isTrending = false)
            return coroutineScope {
                rawEntries.map { entry ->
                    async {
                        val result = withTimeoutOrNull(4_000L) {
                            fetchWatchProviders(entry.mediaType, entry.tmdbId)
                        }
                        val platforms = result?.first.orEmpty()
                        if (platforms.isEmpty()) return@async null
                        entry.item.copy(platforms = platforms, directLinks = emptyMap())
                    }
                }.awaitAll().filterNotNull()
            }
        }

        return coroutineScope {
            when (category) {
                Category.MOVIE -> query("movie")
                Category.SERIES -> query("tv")
                Category.ANIME -> query("tv", "&with_genres=16&with_original_language=ja")
                null -> {
                    val m = async { query("movie") }
                    val t = async { query("tv") }
                    m.await() + t.await()
                }
            }
        }
    }

    suspend fun fetchOnTheAir(): List<RawTmdbEntry> {
        if (apiKey.isBlank()) return emptyList()
        val baseUrl = "$BASE_URL/tv/on_the_air" +
            "?api_key=${HttpHelper.encodeQuery(apiKey)}" +
            "&page=1"
        return fetchListWithEnFallback(baseUrl, defaultMediaType = "tv", isTrending = false)
    }

    suspend fun fetchTvEpisodeDetails(tmdbId: Int): TvEpisodeDetails? {
        if (apiKey.isBlank()) return null
        val url = "$BASE_URL/tv/$tmdbId?api_key=${HttpHelper.encodeQuery(apiKey)}&language=$LANGUAGE_TH"
        val body = HttpHelper.get(url) ?: return null
        return try {
            val obj = JSONObject(body)
            val episodeCount = obj.optInt("number_of_episodes", 0).takeIf { it > 0 }
            val lastEp = obj.optJSONObject("last_episode_to_air")
            val latestEpNum = lastEp?.optInt("episode_number", 0)?.takeIf { it > 0 }
            val latestEpDate = lastEp?.optString("air_date")?.takeIf { it.isNotBlank() && it != "null" }
            TvEpisodeDetails(
                episodeCount = episodeCount,
                latestEpisodeNumber = latestEpNum,
                latestEpisodeDate = latestEpDate
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchTrending(): List<RawTmdbEntry> {
        if (apiKey.isBlank()) return emptyList()
        val baseUrl = "$BASE_URL/trending/all/day?api_key=${HttpHelper.encodeQuery(apiKey)}"
        return fetchListWithEnFallback(baseUrl, defaultMediaType = null, isTrending = true)
    }

    suspend fun discover(mediaType: String, page: Int = 1): List<RawTmdbEntry> {
        if (apiKey.isBlank()) return emptyList()
        val today = todayIso()
        val dateCap = if (mediaType == "movie") {
            "&primary_release_date.lte=$today"
        } else {
            "&first_air_date.lte=$today"
        }
        val baseUrl = "$BASE_URL/discover/$mediaType" +
            "?api_key=${HttpHelper.encodeQuery(apiKey)}" +
            "&watch_region=$REGION_TH" +
            "&with_watch_monetization_types=flatrate" +
            "&with_watch_providers=${HttpHelper.encodeQuery(ALL_TH_PROVIDER_IDS)}" +
            dateCap +
            "&sort_by=popularity.desc" +
            "&page=$page"
        return fetchListWithEnFallback(baseUrl, defaultMediaType = mediaType, isTrending = false)
    }

    private suspend fun fetchListWithEnFallback(
        baseUrlWithoutLanguage: String,
        defaultMediaType: String?,
        isTrending: Boolean
    ): List<RawTmdbEntry> = coroutineScope {
        val thDeferred = async { HttpHelper.get("$baseUrlWithoutLanguage&language=$LANGUAGE_TH") }
        val enDeferred = async { HttpHelper.get("$baseUrlWithoutLanguage&language=$LANGUAGE_EN") }
        val thBody = thDeferred.await()
        val enBody = enDeferred.await()

        val enFallback = if (enBody != null) {
            parseEnglishFallbackMap(enBody, defaultMediaType)
        } else {
            emptyMap()
        }
        val primaryBody = thBody ?: enBody ?: return@coroutineScope emptyList()
        parseResultList(primaryBody, defaultMediaType, isTrending, enFallback)
    }

    private fun parseEnglishFallbackMap(
        jsonBody: String,
        defaultMediaType: String?
    ): Map<String, Pair<String, String>> {
        return try {
            val results = JSONObject(jsonBody).optJSONArray("results") ?: return emptyMap()
            val map = HashMap<String, Pair<String, String>>(results.length())
            for (i in 0 until results.length()) {
                val obj = results.optJSONObject(i) ?: continue
                val mediaType = defaultMediaType ?: obj.optString("media_type", "")
                if (mediaType != "movie" && mediaType != "tv") continue
                val tmdbId = obj.optInt("id", -1)
                if (tmdbId <= 0) continue
                val enTitle = if (mediaType == "movie") {
                    obj.optString("title")
                } else {
                    obj.optString("name")
                }
                val enOverview = obj.optString("overview")
                map["${mediaType}_$tmdbId"] = enTitle to enOverview
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    suspend fun fetchWatchProviders(
        mediaType: String,
        tmdbId: Int,
        region: String = REGION_TH
    ): Pair<List<Platform>, String?> {
        if (apiKey.isBlank()) return emptyList<Platform>() to null
        val url = "$BASE_URL/$mediaType/$tmdbId/watch/providers?api_key=${HttpHelper.encodeQuery(apiKey)}"
        val body = HttpHelper.get(url) ?: return emptyList<Platform>() to null
        return try {
            val root = JSONObject(body)
            val regionObj = root.optJSONObject("results")?.optJSONObject(region) ?: return emptyList<Platform>() to null
            val link = regionObj.optString("link").takeIf { it.isNotBlank() }
            val found = LinkedHashSet<Platform>()
            val flatrateArr = regionObj.optJSONArray("flatrate")
            if (flatrateArr != null) {
                for (i in 0 until flatrateArr.length()) {
                    val providerId = flatrateArr.optJSONObject(i)?.optInt("provider_id", -1) ?: -1
                    val platform = Platform.fromTmdbProviderId(providerId) ?: continue
                    if (platform != Platform.YOUTUBE) {
                        found.add(platform)
                    }
                }
            }
            found.toList() to link
        } catch (_: Exception) {
            emptyList<Platform>() to null
        }
    }

    suspend fun fetchImdbId(mediaType: String, tmdbId: Int): String? {
        if (apiKey.isBlank()) return null
        val url = "$BASE_URL/$mediaType/$tmdbId/external_ids?api_key=${HttpHelper.encodeQuery(apiKey)}"
        val body = HttpHelper.get(url) ?: return null
        return try {
            JSONObject(body).optString("imdb_id").takeIf { it.isNotBlank() && it != "null" }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchYouTubeTrailerUrl(mediaType: String, tmdbId: Int): String? {
        if (apiKey.isBlank()) return null
        val encodedKey = HttpHelper.encodeQuery(apiKey)
        val languages = listOf(LANGUAGE_TH, "en-US")
        for (lang in languages) {
            val url = "$BASE_URL/$mediaType/$tmdbId/videos?api_key=$encodedKey&language=$lang"
            val body = HttpHelper.get(url) ?: continue
            val videoUrl = parseBestYouTubeVideo(body)
            if (videoUrl != null) return videoUrl
        }
        return null
    }

    private fun parseBestYouTubeVideo(jsonBody: String): String? {
        return try {
            val results = JSONObject(jsonBody).optJSONArray("results") ?: return null
            var trailerKey: String? = null
            var teaserKey: String? = null
            var fallbackKey: String? = null

            for (i in 0 until results.length()) {
                val obj = results.optJSONObject(i) ?: continue
                val site = obj.optString("site")
                if (!site.equals("YouTube", ignoreCase = true)) continue
                val key = obj.optString("key").trim()
                if (key.isBlank()) continue
                val type = obj.optString("type")
                when {
                    type.equals("Trailer", ignoreCase = true) && trailerKey == null -> trailerKey = key
                    type.equals("Teaser", ignoreCase = true) && teaserKey == null -> teaserKey = key
                    fallbackKey == null -> fallbackKey = key
                }
            }

            val bestKey = trailerKey ?: teaserKey ?: fallbackKey ?: return null
            "https://www.youtube.com/watch?v=$bestKey"
        } catch (_: Exception) {
            null
        }
    }

    private fun parseResultList(
        jsonBody: String,
        defaultMediaType: String?,
        isTrending: Boolean,
        enFallback: Map<String, Pair<String, String>> = emptyMap()
    ): List<RawTmdbEntry> {
        return try {
            val results = JSONObject(jsonBody).optJSONArray("results") ?: return emptyList()
            val list = ArrayList<RawTmdbEntry>(results.length())
            for (i in 0 until results.length()) {
                val obj = results.optJSONObject(i) ?: continue
                val mediaType = defaultMediaType ?: obj.optString("media_type", "")
                if (mediaType != "movie" && mediaType != "tv") continue
                val tmdbId = obj.optInt("id", -1)
                if (tmdbId <= 0) continue

                val thTitle = if (mediaType == "movie") obj.optString("title") else obj.optString("name")
                val originalTitle = if (mediaType == "movie") {
                    obj.optString("original_title")
                } else {
                    obj.optString("original_name")
                }
                val (enTitle, enOverview) = enFallback["${mediaType}_$tmdbId"] ?: ("" to "")

                val title = when {
                    isReadableThaiOrEnglish(thTitle) -> thTitle
                    isReadableThaiOrEnglish(enTitle) -> enTitle
                    isReadableThaiOrEnglish(originalTitle) -> originalTitle
                    else -> continue
                }

                val subtitle = when {
                    isReadableThaiOrEnglish(enTitle) && !enTitle.equals(title, ignoreCase = true) -> enTitle
                    isReadableThaiOrEnglish(originalTitle) && !originalTitle.equals(title, ignoreCase = true) -> originalTitle
                    else -> ""
                }

                val releaseDate = if (mediaType == "movie") {
                    obj.optString("release_date")
                } else {
                    obj.optString("first_air_date")
                }
                if (releaseDate.isBlank() || releaseDate > todayIso()) continue
                val year = releaseDate.take(4)

                val posterPath = obj.optString("poster_path")
                val backdropPath = obj.optString("backdrop_path")
                val posterUrl = if (posterPath.isNotBlank() && posterPath != "null") "$POSTER_BASE$posterPath" else ""
                val backdropUrl = if (backdropPath.isNotBlank() && backdropPath != "null") {
                    "$BACKDROP_BASE$backdropPath"
                } else {
                    posterUrl
                }

                val genreIds = parseIntArray(obj.optJSONArray("genre_ids"))
                val originalLang = obj.optString("original_language")
                val category = when {
                    16 in genreIds && originalLang == "ja" -> Category.ANIME
                    mediaType == "movie" -> Category.MOVIE
                    else -> Category.SERIES
                }
                val genres = genreIds.mapNotNull { GENRE_MAP[it] }.distinct()

                val voteAverage = obj.optDouble("vote_average", 0.0)
                val rating = if (voteAverage > 0.0) (voteAverage * 10.0).roundToInt() / 10.0 else null
                val popularity = obj.optDouble("popularity", 0.0)

                val thOverview = obj.optString("overview")
                val overview = when {
                    isReadableThaiOrEnglish(thOverview) -> thOverview
                    isReadableThaiOrEnglish(enOverview) -> enOverview
                    else -> "ไม่มีคำอธิบายเพิ่มเติม"
                }

                val item = MediaItem(
                    id = "tmdb_${mediaType}_$tmdbId",
                    title = title,
                    subtitle = subtitle,
                    overview = overview,
                    posterUrl = posterUrl,
                    backdropUrl = backdropUrl,
                    releaseDate = releaseDate,
                    year = year,
                    imdbRating = rating,
                    imdbId = null,
                    category = category,
                    platforms = emptyList(),
                    directLinks = emptyMap(),
                    isTrending = isTrending,
                    popularityScore = popularity,
                    genres = genres
                )
                list.add(RawTmdbEntry(key = "${mediaType}_$tmdbId", mediaType = mediaType, tmdbId = tmdbId, item = item))
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseIntArray(array: JSONArray?): List<Int> {
        if (array == null) return emptyList()
        return (0 until array.length()).map { array.optInt(it) }
    }

    private fun todayIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    data class RawTmdbEntry(
        val key: String,
        val mediaType: String,
        val tmdbId: Int,
        val item: MediaItem
    )

    data class TvEpisodeDetails(
        val episodeCount: Int?,
        val latestEpisodeNumber: Int?,
        val latestEpisodeDate: String?
    )
}
