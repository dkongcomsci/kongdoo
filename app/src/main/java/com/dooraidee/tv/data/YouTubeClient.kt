package com.dooraidee.tv.data

import com.dooraidee.tv.model.Category
import com.dooraidee.tv.model.MediaItem
import com.dooraidee.tv.model.Platform
import org.json.JSONObject

class YouTubeClient(private val apiKey: String) {

    suspend fun fetchTrendingThailand(maxResults: Int = 15): List<MediaItem> {
        if (apiKey.isBlank()) return emptyList()

        val url = "https://www.googleapis.com/youtube/v3/videos" +
            "?part=snippet,statistics" +
            "&chart=mostPopular" +
            "&regionCode=TH" +
            "&maxResults=$maxResults" +
            "&key=${HttpHelper.encodeQuery(apiKey)}"

        val body = HttpHelper.get(url) ?: return emptyList()
        return parseVideos(body)
    }

    private fun parseVideos(jsonBody: String): List<MediaItem> {
        return try {
            val itemsArr = JSONObject(jsonBody).optJSONArray("items") ?: return emptyList()
            val list = ArrayList<MediaItem>(itemsArr.length())
            for (i in 0 until itemsArr.length()) {
                val obj = itemsArr.optJSONObject(i) ?: continue
                val videoId = obj.optString("id")
                if (videoId.isBlank()) continue

                val snippet = obj.optJSONObject("snippet") ?: continue
                val title = snippet.optString("title")
                if (title.isBlank()) continue
                val channelTitle = snippet.optString("channelTitle")
                val description = snippet.optString("description")
                    .lineSequence()
                    .firstOrNull { it.isNotBlank() }
                    ?.take(240)
                    ?: "วิดีโอยอดนิยมบน YouTube ประเทศไทย"

                val publishedAt = snippet.optString("publishedAt")
                val releaseDate = publishedAt.take(10)
                val year = releaseDate.take(4)

                val thumbs = snippet.optJSONObject("thumbnails")
                val bestThumb = thumbs?.optJSONObject("maxres")?.optString("url")
                    ?: thumbs?.optJSONObject("high")?.optString("url")
                    ?: thumbs?.optJSONObject("medium")?.optString("url")
                    ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

                val stats = obj.optJSONObject("statistics")
                val viewCount = stats?.optString("viewCount")?.toDoubleOrNull() ?: 0.0
                val popularityScore = (viewCount / 10_000.0).coerceAtLeast(10.0)

                val watchUrl = "https://www.youtube.com/watch?v=$videoId"

                list.add(
                    MediaItem(
                        id = "yt_$videoId",
                        title = title,
                        subtitle = channelTitle,
                        overview = description,
                        posterUrl = bestThumb,
                        backdropUrl = bestThumb,
                        releaseDate = releaseDate,
                        year = year,
                        imdbRating = null,
                        imdbId = null,
                        category = Category.MOVIE,
                        platforms = listOf(Platform.YOUTUBE),
                        directLinks = mapOf(Platform.YOUTUBE to watchUrl),
                        isTrending = true,
                        popularityScore = popularityScore,
                        genres = listOf("YouTube", "มาแรงในไทย")
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }
}
