package com.dooraidee.tv.model

import java.io.Serializable

data class MediaItem(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val overview: String,
    val posterUrl: String,
    val backdropUrl: String,
    val releaseDate: String,
    val year: String,
    val imdbRating: Double?,
    val imdbId: String? = null,
    val category: Category,
    val platforms: List<Platform>,
    val directLinks: Map<Platform, String> = emptyMap(),
    val isTrending: Boolean = false,
    val popularityScore: Double = 0.0,
    val genres: List<String> = emptyList(),
    val episodeCount: Int? = null,
    val latestEpisodeNumber: Int? = null,
    val latestEpisodeDate: String? = null
) : Serializable {

    fun effectiveNewestDate(): String {
        val epDate = latestEpisodeDate.orEmpty()
        return if (epDate > releaseDate) epDate else releaseDate
    }

    fun hasNewEpisode(): Boolean {
        val epDate = latestEpisodeDate?.takeIf { it.isNotBlank() } ?: return false
        return epDate > releaseDate || (latestEpisodeNumber != null && latestEpisodeNumber > 1)
    }

    fun episodeBadgeText(): String? {
        val total = episodeCount ?: 0
        val latest = latestEpisodeNumber ?: 0
        if (total <= 1 && latest <= 1) return null
        return when {
            latest > 1 && hasNewEpisode() -> "EP $latest ใหม่"
            total > 1 -> "$total ตอน"
            latest > 1 -> "$latest ตอน"
            else -> null
        }
    }
}
