package com.dooraidee.tv

import com.dooraidee.tv.data.JustWatchClient
import com.dooraidee.tv.launcher.AppLauncher
import com.dooraidee.tv.launcher.LaunchTarget
import com.dooraidee.tv.model.Category
import com.dooraidee.tv.model.MediaItem
import com.dooraidee.tv.model.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLauncherTest {

    private fun sampleItem(
        title: String = "Solo Leveling",
        subtitle: String = "Solo Leveling",
        directLinks: Map<Platform, String> = emptyMap()
    ) = MediaItem(
        id = "item_1",
        title = title,
        subtitle = subtitle,
        overview = "Test overview",
        posterUrl = "",
        backdropUrl = "",
        releaseDate = "2025-01-01",
        year = "2025",
        imdbRating = 8.6,
        category = Category.ANIME,
        platforms = Platform.entries,
        directLinks = directLinks
    )

    @Test
    fun resolvesValidDirectUriAcrossSupportedTvPlatforms() {
        val validDirectLinks = mapOf(
            Platform.NETFLIX to "https://www.netflix.com/title/81040344",
            Platform.YOUTUBE to "https://www.youtube.com/watch?v=Way9Dexny3w",
            Platform.IQIYI to "https://iq.com/play/12345",
            Platform.CRUNCHYROLL to "crunchyroll://series/GDKHZEJ0K",
            Platform.DISNEY_PLUS to "https://www.disneyplus.com/movies/inside-out-2/123",
            Platform.HBO_MAX to "https://play.max.com/show/123",
            Platform.PRIME_VIDEO to "https://app.primevideo.com/detail?gti=123"
        )

        for ((platform, url) in validDirectLinks) {
            val primaryPkg = platform.packages.first()
            val item = sampleItem(directLinks = mapOf(platform to url))

            val target = AppLauncher.resolveLaunchTarget(
                item = item,
                platform = platform,
                installedPackages = setOf(primaryPkg)
            )

            assertEquals(
                "Expected DirectUri for ${platform.displayName}",
                LaunchTarget.DirectUri(uri = url, packageName = primaryPkg),
                target
            )
        }

        // Bilibili TV ignores web URLs and launches app directly; mobile Bilibili accepts bilibili.tv
        val biliItem = sampleItem(directLinks = mapOf(Platform.BILIBILI to "https://www.bilibili.tv/en/play/123"))
        assertEquals(
            LaunchTarget.LaunchApp("com.bstar.intl.tv"),
            AppLauncher.resolveLaunchTarget(biliItem, Platform.BILIBILI, setOf("com.bstar.intl.tv"))
        )
        assertEquals(
            LaunchTarget.DirectUri("https://www.bilibili.tv/en/play/123", "com.bstar.intl"),
            AppLauncher.resolveLaunchTarget(biliItem, Platform.BILIBILI, setOf("com.bstar.intl"))
        )
    }

    @Test
    fun ignoresUnsupportedHostDirectLinksAndFallsBackToNativeSearch() {
        val tmdbWatchUrl = "https://www.themoviedb.org/movie/693134/watch?locale=TH"
        val item = sampleItem(
            title = "Dune Part Two",
            subtitle = "Dune Part Two",
            directLinks = Platform.entries.associateWith { tmdbWatchUrl }
        )

        // Netflix -> nflx:// search
        assertEquals(
            LaunchTarget.SearchUri("nflx://www.netflix.com/search?q=Dune+Part+Two", "com.netflix.ninja"),
            AppLauncher.resolveLaunchTarget(item, Platform.NETFLIX, setOf("com.netflix.ninja"))
        )
        // YouTube -> youtube results search
        assertEquals(
            LaunchTarget.SearchUri("https://www.youtube.com/results?search_query=Dune+Part+Two", "com.google.android.youtube.tv"),
            AppLauncher.resolveLaunchTarget(item, Platform.YOUTUBE, setOf("com.google.android.youtube.tv"))
        )
        // iQIYI TV -> verified ACTION_VIEW https://iq.com/search?query=...
        assertEquals(
            LaunchTarget.SearchUri("https://iq.com/search?query=Dune+Part+Two", "com.iqiyi.i18n.tv"),
            AppLauncher.resolveLaunchTarget(item, Platform.IQIYI, setOf("com.iqiyi.i18n.tv"))
        )
        // Bilibili TV -> LaunchApp
        assertEquals(
            LaunchTarget.LaunchApp("com.bstar.intl.tv"),
            AppLauncher.resolveLaunchTarget(item, Platform.BILIBILI, setOf("com.bstar.intl.tv"))
        )
        // Crunchyroll -> verified ACTION_VIEW crunchyroll://search?q=...
        assertEquals(
            LaunchTarget.SearchUri("crunchyroll://search?q=Dune+Part+Two", "com.crunchyroll.crunchyroid"),
            AppLauncher.resolveLaunchTarget(item, Platform.CRUNCHYROLL, setOf("com.crunchyroll.crunchyroid"))
        )
        // Disney+ -> disneyplus search
        assertEquals(
            LaunchTarget.SearchUri("https://www.disneyplus.com/search?q=Dune+Part+Two", "in.startv.hotstar.dplus.tv"),
            AppLauncher.resolveLaunchTarget(item, Platform.DISNEY_PLUS, setOf("in.startv.hotstar.dplus.tv"))
        )
        // HBO Max -> play.max.com search
        assertEquals(
            LaunchTarget.SearchUri("https://play.max.com/search?q=Dune+Part+Two", "com.wbd.stream"),
            AppLauncher.resolveLaunchTarget(item, Platform.HBO_MAX, setOf("com.wbd.stream"))
        )
        // Prime Video -> app.primevideo.com search
        assertEquals(
            LaunchTarget.SearchUri("https://app.primevideo.com/search?phrase=Dune+Part+Two", "com.amazon.amazonvideo.livingroom"),
            AppLauncher.resolveLaunchTarget(item, Platform.PRIME_VIDEO, setOf("com.amazon.amazonvideo.livingroom"))
        )
    }

    @Test
    fun resolvesLaunchAppFallbackAcrossAllEightPlatformsWhenNoLinkOrQuery() {
        for (platform in Platform.entries) {
            val primaryPkg = platform.packages.first()
            val item = sampleItem(title = "", subtitle = "", directLinks = emptyMap())

            val target = AppLauncher.resolveLaunchTarget(
                item = item,
                platform = platform,
                installedPackages = setOf(primaryPkg)
            )

            assertEquals(
                "Expected LaunchApp for ${platform.displayName}",
                LaunchTarget.LaunchApp(packageName = primaryPkg),
                target
            )
        }
    }

    @Test
    fun resolvesPlayStoreFallbackAcrossAllEightPlatformsWhenNotInstalled() {
        for (platform in Platform.entries) {
            val primaryPkg = platform.packages.first()
            val item = sampleItem(directLinks = mapOf(platform to "https://example.com/${platform.id}"))

            val target = AppLauncher.resolveLaunchTarget(
                item = item,
                platform = platform,
                installedPackages = emptySet()
            )

            assertEquals(
                "Expected PlayStore fallback for ${platform.displayName}",
                LaunchTarget.PlayStore(
                    marketUri = "market://details?id=$primaryPkg",
                    webUri = "https://play.google.com/store/apps/details?id=$primaryPkg"
                ),
                target
            )
        }
    }

    @Test
    fun resolvesSecondaryPackageWhenPrimaryTvPackageNotInstalled() {
        val secondaryPkg = Platform.NETFLIX.packages[1]
        val item = sampleItem(directLinks = mapOf(Platform.NETFLIX to "https://www.netflix.com/title/81040344"))

        val target = AppLauncher.resolveLaunchTarget(
            item = item,
            platform = Platform.NETFLIX,
            installedPackages = setOf(secondaryPkg)
        )

        assertEquals(
            LaunchTarget.DirectUri(uri = "https://www.netflix.com/title/81040344", packageName = secondaryPkg),
            target
        )
        assertTrue(AppLauncher.buildSearchUri("Test", Platform.PRIME_VIDEO).startsWith("https://app.primevideo.com/"))
    }

    @Test
    fun justWatchUrlNormalizationAndDirectLinkAcceptanceAcrossSixPlatforms() {
        val netflixUrl = JustWatchClient.normalizeOfferUrl(
            deeplinkUrl = "intent://www.netflix.com/watch/81749761#Intent;scheme=https;package=com.netflix.ninja;end",
            standardWebUrl = "https://www.netflix.com/title/81749761",
            platform = Platform.NETFLIX
        )
        val primeUrl = JustWatchClient.normalizeOfferUrl(
            deeplinkUrl = "intent://app.primevideo.com/watch?gti=amzn1.dv.gti.123#Intent;package=com.amazon.amazonvideo.livingroom;scheme=https;end",
            standardWebUrl = "https://www.primevideo.com/detail?gti=amzn1.dv.gti.123",
            platform = Platform.PRIME_VIDEO
        )
        val disneyUrl = JustWatchClient.normalizeOfferUrl(
            deeplinkUrl = null,
            standardWebUrl = "https://www.disneyplus.com/series/shogun/123",
            platform = Platform.DISNEY_PLUS
        )
        val maxUrl = JustWatchClient.normalizeOfferUrl(
            deeplinkUrl = "intent://play.hbomax.com/video/watch/abc#Intent;scheme=https;end",
            standardWebUrl = "https://play.hbomax.com/show/abc",
            platform = Platform.HBO_MAX
        )
        val crunchyUrl = JustWatchClient.normalizeOfferUrl(
            deeplinkUrl = "intent://series/GDKHZEJ0K#Intent;scheme=crunchyroll;end",
            standardWebUrl = "https://www.crunchyroll.com/series/GDKHZEJ0K",
            platform = Platform.CRUNCHYROLL
        )
        val iqiyiUrl = JustWatchClient.normalizeOfferUrl(
            deeplinkUrl = null,
            standardWebUrl = "https://www.iq.com/play/12345",
            platform = Platform.IQIYI
        )

        assertEquals("https://www.netflix.com/title/81749761", netflixUrl)
        assertEquals("https://app.primevideo.com/detail?gti=amzn1.dv.gti.123", primeUrl)
        assertEquals("https://www.disneyplus.com/series/shogun/123", disneyUrl)
        assertEquals("https://play.hbomax.com/show/abc", maxUrl)
        assertEquals("crunchyroll://series/GDKHZEJ0K", crunchyUrl)
        assertEquals("https://iq.com/play/12345", iqiyiUrl)

        val pairs = listOf(
            Platform.NETFLIX to netflixUrl!!,
            Platform.PRIME_VIDEO to primeUrl!!,
            Platform.DISNEY_PLUS to disneyUrl!!,
            Platform.HBO_MAX to maxUrl!!,
            Platform.CRUNCHYROLL to crunchyUrl!!,
            Platform.IQIYI to iqiyiUrl!!
        )
        for ((platform, url) in pairs) {
            val pkg = platform.packages.first()
            val item = sampleItem(directLinks = mapOf(platform to url))
            assertEquals(
                "Expected DirectUri for JustWatch URL on ${platform.displayName}",
                LaunchTarget.DirectUri(uri = url, packageName = pkg),
                AppLauncher.resolveLaunchTarget(item, platform, setOf(pkg))
            )
        }

        // Netflix deeplink /watch/ rewrites to /title/ when standardWebUrl is absent
        assertEquals(
            "https://www.netflix.com/title/81749761",
            JustWatchClient.normalizeOfferUrl(
                deeplinkUrl = "intent://www.netflix.com/watch/81749761#Intent;scheme=https;package=com.netflix.ninja;S.source=30;end",
                standardWebUrl = null,
                platform = Platform.NETFLIX
            )
        )

        // Prime Video deeplink /watch?gti= rewrites to /detail?gti= when standardWebUrl is absent
        assertEquals(
            "https://app.primevideo.com/detail?gti=amzn1.dv.gti.123",
            JustWatchClient.normalizeOfferUrl(
                deeplinkUrl = "intent://app.primevideo.com/watch?gti=amzn1.dv.gti.123#Intent;package=com.amazon.amazonvideo.livingroom;scheme=https;end",
                standardWebUrl = null,
                platform = Platform.PRIME_VIDEO
            )
        )

        // Disney+ global app rejects hotstar.com and falls back to www.disneyplus.com/search
        val hotstarItem = sampleItem(
            title = "Iron Man",
            subtitle = "Iron Man",
            directLinks = mapOf(Platform.DISNEY_PLUS to "https://www.hotstar.com/th/movies/iron-man/123")
        )
        assertEquals(
            LaunchTarget.SearchUri("https://www.disneyplus.com/search?q=Iron+Man", "com.disney.disneyplus"),
            AppLauncher.resolveLaunchTarget(hotstarItem, Platform.DISNEY_PLUS, setOf("com.disney.disneyplus"))
        )

        // JustWatchClient drops hotstar.com for DISNEY_PLUS (allowing SG fallback) and accepts disneyplus.com entity/movies URLs
        assertEquals(
            null,
            JustWatchClient.normalizeOfferUrl(
                deeplinkUrl = null,
                standardWebUrl = "https://www.hotstar.com/th/movies/iron-man/1260018147",
                platform = Platform.DISNEY_PLUS
            )
        )
        val sgEntityUrl = "https://www.disneyplus.com/browse/entity-0c520152-b81f-4c20-9310-003debd1947e"
        assertEquals(
            sgEntityUrl,
            JustWatchClient.normalizeOfferUrl(
                deeplinkUrl = "intent://www.disneyplus.com/play/0c520152-b81f-4c20-9310-003debd1947e#Intent;scheme=https;end",
                standardWebUrl = sgEntityUrl,
                platform = Platform.DISNEY_PLUS
            )
        )
        val disneyMovieUrl = "https://www.disneyplus.com/movies/iron-man/6aM2a8mZATiu"
        assertEquals(
            LaunchTarget.DirectUri(sgEntityUrl, "com.disney.disneyplus"),
            AppLauncher.resolveLaunchTarget(
                sampleItem(directLinks = mapOf(Platform.DISNEY_PLUS to sgEntityUrl)),
                Platform.DISNEY_PLUS,
                setOf("com.disney.disneyplus")
            )
        )
        assertEquals(
            LaunchTarget.DirectUri(disneyMovieUrl, "com.disney.disneyplus"),
            AppLauncher.resolveLaunchTarget(
                sampleItem(directLinks = mapOf(Platform.DISNEY_PLUS to disneyMovieUrl)),
                Platform.DISNEY_PLUS,
                setOf("com.disney.disneyplus")
            )
        )
    }
}
