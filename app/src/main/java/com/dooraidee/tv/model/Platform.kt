package com.dooraidee.tv.model

enum class Platform(
    val id: String,
    val displayName: String,
    val brandColorHex: String,
    val packages: List<String>,
    val tmdbProviderIds: List<Int>,
    val aniListSiteNames: List<String>
) {
    NETFLIX(
        id = "netflix",
        displayName = "Netflix",
        brandColorHex = "#E50914",
        packages = listOf("com.netflix.ninja", "com.netflix.mediaclient"),
        tmdbProviderIds = listOf(8),
        aniListSiteNames = listOf("Netflix")
    ),
    YOUTUBE(
        id = "youtube",
        displayName = "YouTube",
        brandColorHex = "#FF0000",
        packages = listOf("com.google.android.youtube.tv", "com.google.android.youtube"),
        tmdbProviderIds = listOf(192),
        aniListSiteNames = listOf("YouTube")
    ),
    IQIYI(
        id = "iqiyi",
        displayName = "iQIYI",
        brandColorHex = "#00C234",
        packages = listOf("com.iqiyi.i18n.tv", "com.iqiyi.i18n"),
        tmdbProviderIds = listOf(581),
        aniListSiteNames = listOf("iQ", "iQIYI")
    ),
    BILIBILI(
        id = "bilibili",
        displayName = "Bilibili",
        brandColorHex = "#00A1D6",
        packages = listOf("com.bstar.intl.tv", "com.bstar.intl"),
        tmdbProviderIds = listOf(),
        aniListSiteNames = listOf("Bilibili", "Bilibili TV")
    ),
    CRUNCHYROLL(
        id = "crunchyroll",
        displayName = "Crunchyroll",
        brandColorHex = "#F47521",
        packages = listOf("com.crunchyroll.crunchyroid"),
        tmdbProviderIds = listOf(283),
        aniListSiteNames = listOf("Crunchyroll")
    ),
    DISNEY_PLUS(
        id = "disney_plus",
        displayName = "Disney+",
        brandColorHex = "#113CCF",
        packages = listOf("in.startv.hotstar.dplus.tv", "com.disney.disneyplus"),
        tmdbProviderIds = listOf(337, 122),
        aniListSiteNames = listOf("Disney Plus")
    ),
    HBO_MAX(
        id = "hbo_max",
        displayName = "HBO Max",
        brandColorHex = "#991EEB",
        packages = listOf("com.wbd.stream", "com.hbo.hbonow"),
        tmdbProviderIds = listOf(1899, 384),
        aniListSiteNames = listOf("Max", "HBO Max")
    ),
    PRIME_VIDEO(
        id = "prime_video",
        displayName = "Prime Video",
        brandColorHex = "#00A8E1",
        packages = listOf("com.amazon.amazonvideo.livingroom", "com.amazon.avod.thirdpartyclient"),
        tmdbProviderIds = listOf(119, 9),
        aniListSiteNames = listOf("Amazon", "Prime Video")
    );

    companion object {
        val browsePlatforms: List<Platform> = entries.filter { it != YOUTUBE }

        fun fromTmdbProviderId(providerId: Int): Platform? =
            entries.firstOrNull { providerId in it.tmdbProviderIds }

        fun fromAniListSite(site: String): Platform? =
            entries.firstOrNull { platform ->
                platform.aniListSiteNames.any { it.equals(site, ignoreCase = true) }
            }
    }
}
