package com.dooraidee.tv.data

import com.dooraidee.tv.model.Category
import com.dooraidee.tv.model.MediaItem
import com.dooraidee.tv.model.Platform
import com.dooraidee.tv.model.SortMode
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale

class CatalogRepository(
    private val tmdbKey: String = "",
    private val omdbKey: String = "",
    private val youtubeKey: String = ""
) {
    private val tmdbClient = TmdbClient(tmdbKey)
    private val omdbClient = OmdbClient(omdbKey)
    private val aniListClient = AniListClient()
    private val justWatchClient = JustWatchClient()

    private val cacheLock = Any()

    @Volatile
    private var cachedCatalog: List<MediaItem> = emptyList()

    private val loadedPages: MutableSet<String> = Collections.synchronizedSet(HashSet())

    suspend fun loadCatalog(forceRefresh: Boolean = false): List<MediaItem> {
        if (!forceRefresh && cachedCatalog.isNotEmpty()) {
            return cachedCatalog
        }
        if (forceRefresh) {
            loadedPages.clear()
        }

        val liveItems = coroutineScope {
            val tmdbDeferred = async {
                withTimeoutOrNull(15_000L) {
                    runCatching { tmdbClient.fetchCatalog() }.getOrDefault(emptyList())
                }.orEmpty()
            }
            val aniListDeferred = async {
                withTimeoutOrNull(15_000L) {
                    runCatching { aniListClient.fetchAnimeCatalog() }.getOrDefault(emptyList())
                }.orEmpty()
            }

            tmdbDeferred.await() + aniListDeferred.await()
        }

        val merged = filterReleasedAndStreamable(
            mergeWithFallback(liveItems, SampleCatalog.items),
            todayIso()
        )
        synchronized(cacheLock) {
            cachedCatalog = merged
        }
        return merged
    }

    suspend fun loadForPlatform(platform: Platform, page: Int = 1): List<MediaItem> {
        val safePage = page.coerceAtLeast(1)
        val pageKey = "platform:${platform.id}:$safePage"
        if (!loadedPages.add(pageKey)) {
            return cachedCatalog
        }

        val incoming = coroutineScope {
            val tmdbDeferred = async {
                withTimeoutOrNull(6_000L) {
                    runCatching { tmdbClient.fetchByPlatform(platform, safePage) }.getOrDefault(emptyList())
                }.orEmpty()
            }
            val aniListDeferred = if (platform in ANILIST_PLATFORMS) {
                async {
                    withTimeoutOrNull(6_000L) {
                        runCatching {
                            aniListClient.fetchAnimePage(safePage, SortMode.POPULAR, platform)
                        }.getOrDefault(emptyList())
                    }.orEmpty()
                }
            } else {
                null
            }

            tmdbDeferred.await() + aniListDeferred?.await().orEmpty()
        }

        val safeIncoming = filterReleasedAndStreamable(incoming, todayIso())
        return synchronized(cacheLock) {
            val base = cachedCatalog.ifEmpty { SampleCatalog.items }
            val updated = filterReleasedAndStreamable(mergeCatalogItems(base, safeIncoming), todayIso())
            cachedCatalog = updated
            updated
        }
    }

    suspend fun loadMore(
        category: Category?,
        platform: Platform?,
        sortMode: SortMode,
        page: Int
    ): List<MediaItem> {
        val safePage = page.coerceAtLeast(1)
        if (platform != null) {
            return loadForPlatform(platform, safePage)
        }

        val pageKey = "discover:${category?.name ?: "ALL"}:${sortMode.name}:$safePage"
        if (!loadedPages.add(pageKey)) {
            return cachedCatalog
        }

        val incoming = coroutineScope {
            val tmdbDeferred = async {
                withTimeoutOrNull(6_000L) {
                    runCatching {
                        tmdbClient.fetchDiscoverPage(category, safePage, sortMode)
                    }.getOrDefault(emptyList())
                }.orEmpty()
            }
            val aniListDeferred = if (category == null || category == Category.ANIME) {
                async {
                    withTimeoutOrNull(6_000L) {
                        runCatching {
                            aniListClient.fetchAnimePage(safePage, sortMode)
                        }.getOrDefault(emptyList())
                    }.orEmpty()
                }
            } else {
                null
            }

            tmdbDeferred.await() + aniListDeferred?.await().orEmpty()
        }

        val safeIncoming = filterReleasedAndStreamable(incoming, todayIso())
        return synchronized(cacheLock) {
            val base = cachedCatalog.ifEmpty { SampleCatalog.items }
            val updated = filterReleasedAndStreamable(mergeCatalogItems(base, safeIncoming), todayIso())
            cachedCatalog = updated
            updated
        }
    }

    suspend fun loadAllPlatformCatalogs(): List<MediaItem> {
        withTimeoutOrNull(7_000L) {
            coroutineScope {
                Platform.browsePlatforms.map { platform ->
                    async {
                        runCatching { loadForPlatform(platform, page = 1) }
                    }
                }.forEach { it.await() }
            }
        }
        return synchronized(cacheLock) {
            val base = cachedCatalog.ifEmpty { SampleCatalog.items }
            val filtered = filterReleasedAndStreamable(base, todayIso())
            cachedCatalog = filtered
            filtered
        }
    }

    suspend fun enrichImdbRating(item: MediaItem): MediaItem {
        if (omdbKey.isBlank()) return item
        val queryTitle = item.subtitle.ifBlank { item.title }
        val rating = runCatching {
            omdbClient.fetchRating(
                imdbId = item.imdbId,
                title = queryTitle,
                year = item.year
            )
        }.getOrNull()

        return if (rating != null) {
            item.copy(imdbRating = rating)
        } else {
            item
        }
    }

    suspend fun enrichEpisodeInfo(item: MediaItem): MediaItem {
        if (tmdbKey.isBlank()) return item
        if (!item.id.startsWith("tmdb_tv_")) return item
        if (item.episodeCount != null && item.latestEpisodeDate != null) return item
        val tmdbId = item.id.removePrefix("tmdb_tv_").toIntOrNull() ?: return item
        val details = runCatching {
            withTimeoutOrNull(4_000L) { tmdbClient.fetchTvEpisodeDetails(tmdbId) }
        }.getOrNull() ?: return item
        return item.copy(
            episodeCount = details.episodeCount ?: item.episodeCount,
            latestEpisodeNumber = details.latestEpisodeNumber ?: item.latestEpisodeNumber,
            latestEpisodeDate = details.latestEpisodeDate ?: item.latestEpisodeDate
        )
    }

    suspend fun enrichYouTubeLink(item: MediaItem): MediaItem {
        if (!item.directLinks[Platform.YOUTUBE].isNullOrBlank()) return item
        if (tmdbKey.isBlank()) return item

        val (mediaType, tmdbId) = when {
            item.id.startsWith("tmdb_movie_") -> "movie" to item.id.removePrefix("tmdb_movie_").toIntOrNull()
            item.id.startsWith("tmdb_tv_") -> "tv" to item.id.removePrefix("tmdb_tv_").toIntOrNull()
            else -> null to null
        }
        if (mediaType == null || tmdbId == null) return item

        val url = runCatching {
            withTimeoutOrNull(4_000L) { tmdbClient.fetchYouTubeTrailerUrl(mediaType, tmdbId) }
        }.getOrNull()

        return if (!url.isNullOrBlank()) {
            item.copy(directLinks = item.directLinks + (Platform.YOUTUBE to url))
        } else {
            item
        }
    }

    suspend fun enrichDirectLinks(item: MediaItem): MediaItem {
        val resolved = runCatching {
            justWatchClient.fetchDirectLinks(item)
        }.getOrDefault(emptyMap())

        if (resolved.isEmpty()) return item

        val mergedLinks = LinkedHashMap<Platform, String>(item.directLinks)
        for ((platform, url) in resolved) {
            if (platform != Platform.YOUTUBE && url.isNotBlank()) {
                mergedLinks[platform] = url
            }
        }
        return item.copy(directLinks = mergedLinks)
    }

    fun getTrending(items: List<MediaItem>, platform: Platform? = null): List<MediaItem> {
        val platformFiltered = if (platform == null) {
            items
        } else {
            items.filter { platform in it.platforms }
        }
        val trending = platformFiltered.filter { it.isTrending }
        val source = trending.ifEmpty { platformFiltered }
        return source.sortedWith(
            compareByDescending<MediaItem> { effectiveRankScore(it) }
                .thenByDescending { it.imdbRating ?: -1.0 }
        )
    }

    fun getTop10(
        items: List<MediaItem>,
        category: Category,
        platform: Platform? = null,
        sortMode: SortMode = SortMode.POPULAR
    ): List<MediaItem> {
        return getFilteredAndSorted(
            items = items,
            category = category,
            platform = platform,
            sortMode = sortMode
        ).take(10)
    }

    fun getPlatformSections(
        items: List<MediaItem>,
        sectionType: String,
        category: Category?,
        sortMode: SortMode
    ): List<Pair<Platform, List<MediaItem>>> {
        val normalizedType = sectionType.uppercase()
        return PLATFORM_SECTION_ORDER.mapNotNull { platform ->
            val sectionItems = when (normalizedType) {
                "TOP10" -> getFilteredAndSorted(
                    items = items,
                    category = category,
                    platform = platform,
                    sortMode = sortMode
                ).take(10)

                "TRENDS" -> {
                    val base = items.filter { item ->
                        platform in item.platforms && (category == null || item.category == category)
                    }
                    val trending = base.filter { it.isTrending }
                    val combined = if (trending.size >= 5) {
                        trending
                    } else {
                        val seen = trending.mapTo(HashSet()) { it.id }
                        trending + base
                            .filter { it.id !in seen }
                            .sortedByDescending { effectiveRankScore(it) }
                    }
                    getFilteredAndSorted(
                        items = combined,
                        category = null,
                        platform = null,
                        sortMode = sortMode
                    ).take(20)
                }

                "NEWEST" -> getFilteredAndSorted(
                    items = items,
                    category = category,
                    platform = platform,
                    sortMode = sortMode
                ).take(20)

                else -> getFilteredAndSorted(
                    items = items,
                    category = category,
                    platform = platform,
                    sortMode = sortMode
                ).take(20)
            }
            if (sectionItems.isNotEmpty()) platform to sectionItems else null
        }
    }

    fun getFilteredAndSorted(
        items: List<MediaItem>,
        category: Category? = null,
        platform: Platform? = null,
        sortMode: SortMode = SortMode.NEWEST
    ): List<MediaItem> {
        val filtered = items.filter { item ->
            val matchesCategory = category == null || item.category == category
            val matchesPlatform = platform == null || platform in item.platforms
            matchesCategory && matchesPlatform
        }

        val comparator = when (sortMode) {
            SortMode.NEWEST -> compareByDescending<MediaItem> { it.effectiveNewestDate() }
                .thenByDescending { it.releaseDate }
                .thenByDescending { it.year }
                .thenByDescending { effectiveRankScore(it) }

            SortMode.IMDB -> compareByDescending<MediaItem> { it.imdbRating ?: -1.0 }
                .thenByDescending { effectiveRankScore(it) }

            SortMode.POPULAR -> compareByDescending<MediaItem> { effectiveRankScore(it) }
                .thenByDescending { it.imdbRating ?: -1.0 }
        }

        return filtered.sortedWith(comparator)
    }

    fun getSimilar(items: List<MediaItem>, target: MediaItem, limit: Int = 6): List<MediaItem> {
        if (limit <= 0) return emptyList()
        val targetGenres = target.genres.map { it.lowercase() }.toSet()
        val targetPlatforms = target.platforms.toSet()

        return items
            .asSequence()
            .filter { it.id != target.id }
            .sortedWith(
                compareByDescending<MediaItem> { candidate ->
                    var score = 0
                    if (candidate.category == target.category) score += 4
                    val sharedGenres = candidate.genres.count { it.lowercase() in targetGenres }
                    score += sharedGenres * 3
                    val sharedPlatforms = candidate.platforms.count { it in targetPlatforms }
                    score += sharedPlatforms
                    score
                }.thenByDescending { it.imdbRating ?: -1.0 }
                    .thenByDescending { it.popularityScore }
            )
            .take(limit)
            .toList()
    }

    internal fun mergeWithFallback(
        liveItems: List<MediaItem>,
        fallbackItems: List<MediaItem>
    ): List<MediaItem> {
        val result = ArrayList<MediaItem>(liveItems.size + fallbackItems.size)
        val seenKeys = HashSet<String>()

        fun normalizeKey(item: MediaItem): String {
            val primary = item.subtitle.ifBlank { item.title }.trim().lowercase()
            return "${item.category.name}:$primary"
        }

        for (item in liveItems) {
            val key = normalizeKey(item)
            if (seenKeys.add(key)) {
                result.add(item)
            }
        }

        for (item in fallbackItems) {
            val key = normalizeKey(item)
            if (seenKeys.add(key)) {
                result.add(item)
            }
        }

        return result
    }

    companion object {
        private val PLATFORM_SECTION_ORDER = listOf(
            Platform.NETFLIX,
            Platform.PRIME_VIDEO,
            Platform.DISNEY_PLUS,
            Platform.HBO_MAX,
            Platform.CRUNCHYROLL,
            Platform.IQIYI,
            Platform.BILIBILI
        )

        private val ANILIST_PLATFORMS = setOf(
            Platform.BILIBILI,
            Platform.CRUNCHYROLL,
            Platform.IQIYI,
            Platform.NETFLIX,
            Platform.DISNEY_PLUS,
            Platform.PRIME_VIDEO
        )

        internal fun todayIso(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        fun filterReleasedAndStreamable(
            items: List<MediaItem>,
            todayIso: String
        ): List<MediaItem> {
            return items.filter { item ->
                val isFuture = item.releaseDate.isNotBlank() && item.releaseDate > todayIso
                val hasStreamPlatform = item.platforms.any { it in Platform.browsePlatforms }
                !isFuture && hasStreamPlatform
            }
        }

        internal fun effectiveRankScore(item: MediaItem): Double {
            val date = item.effectiveNewestDate()
            val multiplier = when {
                item.isTrending || date >= "2024-01-01" -> 1.5
                date >= "2021-01-01" -> 1.15
                date.isNotBlank() && date < "2018-01-01" -> 0.75
                else -> 1.0
            }
            return item.popularityScore * multiplier
        }

        fun mergeCatalogItems(
            existing: List<MediaItem>,
            incoming: List<MediaItem>
        ): List<MediaItem> {
            val byId = LinkedHashMap<String, MediaItem>(existing.size + incoming.size)
            for (item in existing) {
                byId[item.id] = item
            }
            for (item in incoming) {
                val current = byId[item.id]
                if (current == null) {
                    byId[item.id] = item
                } else {
                    val mergedPlatforms = (current.platforms + item.platforms).distinct()
                    val mergedLinks = LinkedHashMap<Platform, String>(current.directLinks).apply {
                        for ((platform, url) in item.directLinks) {
                            if (url.isNotBlank() && platform !in this) {
                                this[platform] = url
                            }
                        }
                    }
                    val newerEpDate = maxOf(
                        current.latestEpisodeDate.orEmpty(),
                        item.latestEpisodeDate.orEmpty()
                    ).ifBlank { null }

                    byId[item.id] = current.copy(
                        overview = current.overview.ifBlank { item.overview },
                        posterUrl = current.posterUrl.ifBlank { item.posterUrl },
                        backdropUrl = current.backdropUrl.ifBlank { item.backdropUrl },
                        imdbRating = current.imdbRating ?: item.imdbRating,
                        imdbId = current.imdbId ?: item.imdbId,
                        platforms = mergedPlatforms,
                        directLinks = mergedLinks,
                        isTrending = current.isTrending || item.isTrending,
                        popularityScore = maxOf(current.popularityScore, item.popularityScore),
                        genres = current.genres.ifEmpty { item.genres },
                        episodeCount = current.episodeCount ?: item.episodeCount,
                        latestEpisodeNumber = maxOf(
                            current.latestEpisodeNumber ?: 0,
                            item.latestEpisodeNumber ?: 0
                        ).takeIf { it > 0 },
                        latestEpisodeDate = newerEpDate
                    )
                }
            }
            return byId.values.toList()
        }
    }
}
