package com.dooraidee.tv

import com.dooraidee.tv.data.CatalogRepository
import com.dooraidee.tv.data.SampleCatalog
import com.dooraidee.tv.data.TmdbClient
import com.dooraidee.tv.model.Category
import com.dooraidee.tv.model.MediaItem
import com.dooraidee.tv.model.Platform
import com.dooraidee.tv.model.SortMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogFilterSortTest {

    private val repository = CatalogRepository(tmdbKey = "", omdbKey = "", youtubeKey = "")

    private fun testItem(
        id: String,
        category: Category = Category.MOVIE,
        platforms: List<Platform> = listOf(Platform.NETFLIX),
        releaseDate: String = "2024-01-01",
        imdbRating: Double? = 7.5,
        popularityScore: Double = 100.0,
        isTrending: Boolean = false,
        genres: List<String> = listOf("ดราม่า"),
        episodeCount: Int? = null,
        latestEpisodeNumber: Int? = null,
        latestEpisodeDate: String? = null
    ) = MediaItem(
        id = id,
        title = "Title $id",
        subtitle = "Subtitle $id",
        overview = "Overview $id",
        posterUrl = "",
        backdropUrl = "",
        releaseDate = releaseDate,
        year = releaseDate.take(4),
        imdbRating = imdbRating,
        category = category,
        platforms = platforms,
        isTrending = isTrending,
        popularityScore = popularityScore,
        genres = genres,
        episodeCount = episodeCount,
        latestEpisodeNumber = latestEpisodeNumber,
        latestEpisodeDate = latestEpisodeDate
    )

    @Test
    fun sortNewestOrdersByReleaseDateDescending() {
        val items = listOf(
            testItem("old", releaseDate = "2022-05-10"),
            testItem("newest", releaseDate = "2025-03-15"),
            testItem("mid", releaseDate = "2024-11-01")
        )

        val sorted = repository.getFilteredAndSorted(items, sortMode = SortMode.NEWEST)

        assertEquals(listOf("newest", "mid", "old"), sorted.map { it.id })
    }

    @Test
    fun sortImdbOrdersByRatingDescendingWithNullsLast() {
        val items = listOf(
            testItem("no_rating", imdbRating = null, popularityScore = 999.0),
            testItem("mid", imdbRating = 7.8),
            testItem("top", imdbRating = 9.1),
            testItem("low", imdbRating = 6.2)
        )

        val sorted = repository.getFilteredAndSorted(items, sortMode = SortMode.IMDB)

        assertEquals(listOf("top", "mid", "low", "no_rating"), sorted.map { it.id })
    }

    @Test
    fun sortPopularOrdersByPopularityScoreDescending() {
        val items = listOf(
            testItem("p1", popularityScore = 250.0),
            testItem("p3", popularityScore = 980.0),
            testItem("p2", popularityScore = 540.0)
        )

        val sorted = repository.getFilteredAndSorted(items, sortMode = SortMode.POPULAR)

        assertEquals(listOf("p3", "p2", "p1"), sorted.map { it.id })
    }

    @Test
    fun sampleCatalogCoversAllSevenBrowsePlatformsAndExcludesYouTubeFromFeed() {
        val catalog = SampleCatalog.items
        assertEquals(7, Platform.browsePlatforms.size)
        assertFalse(Platform.YOUTUBE in Platform.browsePlatforms)

        for (platform in Platform.browsePlatforms) {
            val filtered = repository.getFilteredAndSorted(catalog, platform = platform)
            assertTrue("Expected SampleCatalog to contain items for ${platform.displayName}", filtered.isNotEmpty())
            assertTrue(
                "All filtered items must include ${platform.displayName}",
                filtered.all { platform in it.platforms }
            )
        }

        val youtubeFeedItems = repository.getFilteredAndSorted(catalog, platform = Platform.YOUTUBE)
        assertTrue("YouTube should not appear in browse feed platforms", youtubeFeedItems.isEmpty())
    }

    @Test
    fun sampleCatalogCoversAllThreeCategories() {
        val catalog = SampleCatalog.items
        assertEquals(3, Category.entries.size)

        for (category in Category.entries) {
            val top = repository.getTop10(catalog, category = category)
            assertTrue("Expected SampleCatalog to contain items for ${category.name}", top.isNotEmpty())
            assertTrue("All items must match category ${category.name}", top.all { it.category == category })
            assertTrue("Top 10 must not exceed 10 items", top.size <= 10)
        }
    }

    @Test
    fun top10CapsResultsAtTenAndRespectsCategoryAndSort() {
        val items = (1..15).map { idx ->
            testItem(
                id = "m$idx",
                category = Category.MOVIE,
                imdbRating = 5.0 + (idx * 0.25),
                popularityScore = idx * 50.0
            )
        } + listOf(
            testItem(id = "s1", category = Category.SERIES, popularityScore = 9999.0)
        )

        val top10Popular = repository.getTop10(items, category = Category.MOVIE, sortMode = SortMode.POPULAR)
        assertEquals(10, top10Popular.size)
        assertEquals("m15", top10Popular.first().id)
        assertEquals("m6", top10Popular.last().id)
        assertTrue(top10Popular.all { it.category == Category.MOVIE })

        val top10Imdb = repository.getTop10(items, category = Category.MOVIE, sortMode = SortMode.IMDB)
        assertEquals(10, top10Imdb.size)
        assertEquals("m15", top10Imdb.first().id)
    }

    @Test
    fun getTrendingFiltersByPlatformAndPrefersTrendingItems() {
        val items = listOf(
            testItem("n_trend", platforms = listOf(Platform.NETFLIX), isTrending = true, popularityScore = 500.0),
            testItem("n_normal", platforms = listOf(Platform.NETFLIX), isTrending = false, popularityScore = 900.0),
            testItem("yt_trend", platforms = listOf(Platform.YOUTUBE), isTrending = true, popularityScore = 800.0)
        )

        val netflixTrending = repository.getTrending(items, platform = Platform.NETFLIX)
        assertEquals(listOf("n_trend"), netflixTrending.map { it.id })
    }

    @Test
    fun getSimilarExcludesTargetAndPrioritizesSharedCategoryAndGenres() {
        val target = testItem(
            id = "target",
            category = Category.ANIME,
            platforms = listOf(Platform.CRUNCHYROLL),
            genres = listOf("แอ็กชัน", "แฟนตาซี")
        )
        val bestMatch = testItem(
            id = "best",
            category = Category.ANIME,
            platforms = listOf(Platform.CRUNCHYROLL),
            genres = listOf("แอ็กชัน", "แฟนตาซี")
        )
        val partialMatch = testItem(
            id = "partial",
            category = Category.ANIME,
            platforms = listOf(Platform.NETFLIX),
            genres = listOf("ตลก")
        )
        val unrelated = testItem(
            id = "unrelated",
            category = Category.MOVIE,
            platforms = listOf(Platform.HBO_MAX),
            genres = listOf("ดนตรี")
        )

        val similar = repository.getSimilar(listOf(target, unrelated, partialMatch, bestMatch), target, limit = 2)
        assertEquals(2, similar.size)
        assertFalse(similar.any { it.id == target.id })
        assertEquals("best", similar.first().id)
        assertEquals("partial", similar[1].id)
    }

    @Test
    fun sortNewestRanksOlderSeriesWithRecentNewEpisodeAheadOfNewerPremiere() {
        val olderSeriesWithNewEp = testItem(
            id = "ongoing_series",
            category = Category.SERIES,
            releaseDate = "2022-03-01",
            episodeCount = 24,
            latestEpisodeNumber = 18,
            latestEpisodeDate = "2025-05-20"
        )
        val newerMoviePremiere = testItem(
            id = "new_movie",
            category = Category.MOVIE,
            releaseDate = "2025-04-01"
        )
        val oldCompletedSeries = testItem(
            id = "old_series",
            category = Category.SERIES,
            releaseDate = "2023-08-10",
            episodeCount = 12,
            latestEpisodeNumber = 12
        )

        val sorted = repository.getFilteredAndSorted(
            listOf(oldCompletedSeries, newerMoviePremiere, olderSeriesWithNewEp),
            sortMode = SortMode.NEWEST
        )

        assertEquals(listOf("ongoing_series", "new_movie", "old_series"), sorted.map { it.id })
        assertEquals("2025-05-20", olderSeriesWithNewEp.effectiveNewestDate())
        assertTrue(olderSeriesWithNewEp.hasNewEpisode())
    }

    @Test
    fun episodeBadgeTextHidesSingleEpisodeAndShowsMultiEpisodeOrNewEpisode() {
        val movieNull = testItem("m_null", category = Category.MOVIE)
        val movieOneEp = testItem(
            "m_one",
            category = Category.MOVIE,
            episodeCount = 1,
            latestEpisodeNumber = 1,
            latestEpisodeDate = "2025-05-01"
        )
        val completedSeries = testItem(
            "s_done",
            category = Category.SERIES,
            releaseDate = "2024-02-01",
            episodeCount = 10,
            latestEpisodeNumber = 10
        )
        val airingAnime = testItem(
            "a_new",
            category = Category.ANIME,
            releaseDate = "2023-10-01",
            episodeCount = 24,
            latestEpisodeNumber = 12,
            latestEpisodeDate = "2025-05-15"
        )

        assertNull(movieNull.episodeBadgeText())
        assertNull(movieOneEp.episodeBadgeText())
        assertEquals("10 ตอน", completedSeries.episodeBadgeText())
        assertEquals("EP 12 ใหม่", airingAnime.episodeBadgeText())

        // Verify SampleCatalog movies stay badge-free while series/anime carry episode badges
        val sampleMovies = SampleCatalog.items.filter { it.category == Category.MOVIE }
        val sampleSeriesAndAnime = SampleCatalog.items.filter {
            it.category == Category.SERIES || it.category == Category.ANIME
        }
        assertTrue(sampleMovies.all { it.episodeBadgeText() == null })
        assertTrue(sampleSeriesAndAnime.all { it.episodeBadgeText() != null })
    }

    @Test
    fun mergeCatalogItemsDeduplicatesByIdAndUnionsPlatformsAndDirectLinks() {
        val existingItem = testItem(
            id = "tmdb_movie_100",
            platforms = listOf(Platform.NETFLIX),
            popularityScore = 500.0
        ).copy(
            directLinks = mapOf(Platform.NETFLIX to "https://www.netflix.com/title/100")
        )
        val incomingDuplicate = testItem(
            id = "tmdb_movie_100",
            platforms = listOf(Platform.PRIME_VIDEO, Platform.NETFLIX),
            popularityScore = 620.0
        ).copy(
            directLinks = mapOf(
                Platform.PRIME_VIDEO to "https://www.primevideo.com/detail/100",
                Platform.YOUTUBE to "https://www.youtube.com/watch?v=abc123"
            )
        )
        val incomingNew = testItem(
            id = "tmdb_movie_200",
            platforms = listOf(Platform.DISNEY_PLUS)
        )

        val merged = CatalogRepository.mergeCatalogItems(
            existing = listOf(existingItem),
            incoming = listOf(incomingDuplicate, incomingNew)
        )

        assertEquals(2, merged.size)
        val mergedItem = merged.first { it.id == "tmdb_movie_100" }
        assertEquals(listOf(Platform.NETFLIX, Platform.PRIME_VIDEO), mergedItem.platforms)
        assertEquals("https://www.netflix.com/title/100", mergedItem.directLinks[Platform.NETFLIX])
        assertEquals("https://www.primevideo.com/detail/100", mergedItem.directLinks[Platform.PRIME_VIDEO])
        assertEquals("https://www.youtube.com/watch?v=abc123", mergedItem.directLinks[Platform.YOUTUBE])
        assertEquals(620.0, mergedItem.popularityScore, 0.001)
    }

    @Test
    fun liveTmdbItemOutranksSampleCatalogFallbackInTop10() {
        val liveHit = testItem(
            id = "tmdb_movie_live_hit",
            category = Category.MOVIE,
            platforms = listOf(Platform.NETFLIX),
            releaseDate = "2025-02-01",
            popularityScore = 200.0,
            isTrending = false
        )

        val top10 = repository.getTop10(
            items = SampleCatalog.items + liveHit,
            category = Category.MOVIE,
            platform = Platform.NETFLIX,
            sortMode = SortMode.POPULAR
        )

        assertTrue(SampleCatalog.items.all { it.popularityScore in 10.0..50.0 })
        assertEquals("tmdb_movie_live_hit", top10.first().id)
    }

    @Test
    fun getPlatformSectionsReturnsExpectedSevenPlatformOrder() {
        val sections = repository.getPlatformSections(
            items = SampleCatalog.items,
            sectionType = "TOP10",
            category = null,
            sortMode = SortMode.POPULAR
        )

        val expectedOrder = listOf(
            Platform.NETFLIX,
            Platform.PRIME_VIDEO,
            Platform.DISNEY_PLUS,
            Platform.HBO_MAX,
            Platform.CRUNCHYROLL,
            Platform.IQIYI,
            Platform.BILIBILI
        )
        assertEquals(expectedOrder, sections.map { it.first })
        assertTrue(sections.all { (_, list) -> list.isNotEmpty() && list.size <= 10 })
    }

    @Test
    fun filterReleasedAndStreamableDropsFutureAndTheaterOnlyTitles() {
        val futureMovie = testItem(
            id = "future_avengers",
            category = Category.MOVIE,
            platforms = listOf(Platform.DISNEY_PLUS),
            releaseDate = "2026-12-18"
        )
        val theaterOnlyMovie = testItem(
            id = "theater_only",
            category = Category.MOVIE,
            platforms = emptyList(),
            releaseDate = "2026-11-15"
        )
        val youtubeOnlyItem = testItem(
            id = "yt_only",
            category = Category.MOVIE,
            platforms = listOf(Platform.YOUTUBE),
            releaseDate = "2026-11-10"
        )
        val releasedStreamable = testItem(
            id = "netflix_hit",
            category = Category.MOVIE,
            platforms = listOf(Platform.NETFLIX, Platform.PRIME_VIDEO),
            releaseDate = "2026-11-20"
        )

        val filtered = CatalogRepository.filterReleasedAndStreamable(
            items = listOf(futureMovie, theaterOnlyMovie, youtubeOnlyItem, releasedStreamable),
            todayIso = "2026-12-02"
        )

        assertEquals(listOf("netflix_hit"), filtered.map { it.id })
    }

    @Test
    fun isReadableThaiOrEnglishAcceptsThaiAndEnglishAndRejectsOtherScripts() {
        // Readable Thai / English / mixed / numeric
        assertTrue(TmdbClient.isReadableThaiOrEnglish("สไปเดอร์-แมน"))
        assertTrue(TmdbClient.isReadableThaiOrEnglish("Kalki 2898-AD"))
        assertTrue(TmdbClient.isReadableThaiOrEnglish("ดูน ภาคสอง (Dune 2)"))
        assertTrue(TmdbClient.isReadableThaiOrEnglish("1917"))

        // Unreadable scripts & blank
        assertFalse(TmdbClient.isReadableThaiOrEnglish(""))
        assertFalse(TmdbClient.isReadableThaiOrEnglish("   "))
        assertFalse(TmdbClient.isReadableThaiOrEnglish("కల్కి 2898-AD"))
        assertFalse(TmdbClient.isReadableThaiOrEnglish("流浪地球"))
        assertFalse(TmdbClient.isReadableThaiOrEnglish("오징어 게임"))
        assertFalse(TmdbClient.isReadableThaiOrEnglish("進撃の巨人"))
        assertFalse(TmdbClient.isReadableThaiOrEnglish("فيلم رائع"))
        assertFalse(TmdbClient.isReadableThaiOrEnglish("Брат 2"))
    }

    @Test
    fun sampleCatalogHasCleanUtf8ThaiTextWithZeroMojibake() {
        for (item in SampleCatalog.items) {
            val fields = listOf(item.title, item.overview) + item.genres
            for (text in fields) {
                assertFalse("Mojibake 'à¸' detected in ${item.id}: $text", text.contains("à¸"))
                assertFalse("Mojibake 'à¹' detected in ${item.id}: $text", text.contains("à¹"))
                assertFalse("Replacement char detected in ${item.id}: $text", text.contains("\uFFFD"))
                assertTrue("Unreadable text in ${item.id}: $text", TmdbClient.isReadableThaiOrEnglish(text))
            }
        }
    }
}
