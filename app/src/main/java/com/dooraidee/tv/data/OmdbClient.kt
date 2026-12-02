package com.dooraidee.tv.data

import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

class OmdbClient(private val apiKey: String) {

    private data class CachedRating(val value: Double?)

    private val cache = ConcurrentHashMap<String, CachedRating>()

    suspend fun fetchRating(
        imdbId: String? = null,
        title: String? = null,
        year: String? = null
    ): Double? {
        if (apiKey.isBlank()) return null

        val cacheKey = buildCacheKey(imdbId, title, year) ?: return null
        cache[cacheKey]?.let { return it.value }

        val url = buildUrl(imdbId, title, year) ?: return null
        val body = HttpHelper.get(url) ?: return null
        val rating = parseRating(body)
        cache[cacheKey] = CachedRating(rating)
        return rating
    }

    private fun buildCacheKey(imdbId: String?, title: String?, year: String?): String? {
        val cleanId = imdbId?.trim()?.takeIf { it.isNotBlank() }
        if (cleanId != null) return "id:$cleanId"
        val cleanTitle = title?.trim()?.lowercase()?.takeIf { it.isNotBlank() } ?: return null
        val cleanYear = year?.trim()?.take(4).orEmpty()
        return "title:$cleanTitle|$cleanYear"
    }

    private fun buildUrl(imdbId: String?, title: String?, year: String?): String? {
        val encodedKey = HttpHelper.encodeQuery(apiKey)
        val cleanId = imdbId?.trim()?.takeIf { it.isNotBlank() }
        if (cleanId != null) {
            return "https://www.omdbapi.com/?apikey=$encodedKey&i=${HttpHelper.encodeQuery(cleanId)}"
        }
        val cleanTitle = title?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val base = "https://www.omdbapi.com/?apikey=$encodedKey&t=${HttpHelper.encodeQuery(cleanTitle)}"
        val cleanYear = year?.trim()?.takeIf { it.length == 4 && it.all(Char::isDigit) }
        return if (cleanYear != null) "$base&y=$cleanYear" else base
    }

    private fun parseRating(jsonBody: String): Double? {
        return try {
            val obj = JSONObject(jsonBody)
            if (obj.optString("Response").equals("False", ignoreCase = true)) return null
            val raw = obj.optString("imdbRating")
            if (raw.isBlank() || raw.equals("N/A", ignoreCase = true)) null else raw.toDoubleOrNull()
        } catch (_: Exception) {
            null
        }
    }
}
