package com.studio23webdezign.freeflix

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

data class YouTubeVideo(val videoId: String, val canonicalUrl: String)

object YouTubeUrlParser {
    private val validId = Regex("^[A-Za-z0-9_-]{11}$")

    fun parse(rawUrl: String?): YouTubeVideo? {
        if (rawUrl.isNullOrBlank()) return null
        return runCatching {
            val uri = URI(rawUrl.trim())
            val host = uri.host?.lowercase() ?: return null
            if (uri.scheme?.lowercase() !in setOf("https", "http")) return null
            val segments = uri.path.orEmpty().split('/').filter { it.isNotBlank() }
            val id = when {
                host == "youtu.be" || host == "www.youtu.be" -> segments.firstOrNull()
                host in setOf("youtube.com", "www.youtube.com", "m.youtube.com") -> when {
                    uri.path == "/watch" -> uri.rawQuery.orEmpty().split('&')
                        .mapNotNull { part ->
                            val pair = part.split('=', limit = 2)
                            if (pair.firstOrNull() == "v" && pair.size == 2) {
                                URLDecoder.decode(pair[1], StandardCharsets.UTF_8.name())
                            } else null
                        }.firstOrNull()
                    segments.firstOrNull() in setOf("shorts", "embed", "live") -> segments.getOrNull(1)
                    else -> null
                }
                else -> null
            }?.takeIf { validId.matches(it) } ?: return null
            YouTubeVideo(id, "https://www.youtube.com/watch?v=$id")
        }.getOrNull()
    }
}
