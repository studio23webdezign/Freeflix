package com.studio23webdezign.mpfinder

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Fully on-device search pipeline. It uses Google's public HTML search page,
 * not a paid search API or a remote application backend.
 */
class NativeGoogleSearch {
    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .callTimeout(35, TimeUnit.SECONDS)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun search(term: String): List<AudioResult> {
        val clean = term.trim()
        require(clean.isNotEmpty()) { "Enter an artist or track name." }

        val dorks = listOf(
            """intitle:"index of" ("/music" OR "/mp3" OR "/audio") "$clean"""",
            """intitle:"index of" "$clean" (mp3 OR m4a OR flac OR aac)""",
            """("$clean") (inurl:mp3 OR inurl:music OR inurl:audio)"""
        )

        val directoryPages = linkedSetOf<String>()
        dorks.forEach { dork ->
            googleResults(dork).forEach { directoryPages.add(it) }
        }

        val found = linkedMapOf<String, AudioResult>()
        directoryPages.take(18).forEach { pageUrl ->
            runCatching { extractAudioLinks(pageUrl) }
                .getOrDefault(emptyList())
                .forEach { result ->
                    val key = result.url.substringBefore("?").lowercase(Locale.ROOT)
                    val previous = found[key]
                    if (previous == null || score(clean, result) > score(clean, previous)) {
                        found[key] = result
                    }
                }
        }
        return found.values.sortedByDescending { score(clean, it) }.take(100)
    }

    private fun googleResults(dork: String): List<String> {
        val url = "https://www.google.com/search".toHttpUrl().newBuilder()
            .addQueryParameter("q", dork)
            .addQueryParameter("num", "20")
            .build()
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Accept", "text/html,application/xhtml+xml")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Google search returned HTTP ${response.code}")
            val html = response.body?.string().orEmpty()
            if (html.contains("unusual traffic", true) ||
                html.contains("Our systems have detected", true) ||
                html.contains("consent.google.com", true) && html.length < 80_000) {
                error("Google is asking to verify this search. Wait a while and try again.")
            }
            val document = Jsoup.parse(html, response.request.url.toString())
            return document.select("a[href]")
                .mapNotNull { anchor -> unwrapGoogleUrl(anchor.attr("href")) }
                .filter { it.startsWith("https://") || it.startsWith("http://") }
                .filterNot { it.contains("google.com") || it.contains("googleusercontent.com") }
                .filter { urlString ->
                    val host = runCatching { urlString.toHttpUrl().host }.getOrNull().orEmpty()
                    host.isNotBlank()
                }
                .distinct()
        }
    }

    private fun unwrapGoogleUrl(href: String): String? {
        if (href.startsWith("/url?")) {
            val query = href.substringAfter("?", "")
            val target = query.split("&").firstOrNull { it.startsWith("q=") }?.substringAfter("q=")
                ?: return null
            return runCatching { URLDecoder.decode(target, StandardCharsets.UTF_8.name()) }.getOrNull()
        }
        if (href.startsWith("http://") || href.startsWith("https://")) return href
        return null
    }

    private fun extractAudioLinks(pageUrl: String): List<AudioResult> {
        val request = Request.Builder().url(pageUrl).header("User-Agent", USER_AGENT).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val type = response.header("Content-Type").orEmpty()
            if (!type.contains("text/html", true)) return emptyList()
            val html = response.body?.string()?.take(MAX_PAGE_CHARS).orEmpty()
            val document = Jsoup.parse(html, pageUrl)
            return document.select("a[href]")
                .mapNotNull { anchor ->
                    val absolute = anchor.absUrl("href")
                    val path = runCatching { absolute.substringBefore("?").substringBefore("#") }.getOrNull() ?: return@mapNotNull null
                    val extension = AUDIO_EXTENSIONS.firstOrNull { path.lowercase(Locale.ROOT).endsWith(it) }
                        ?: return@mapNotNull null
                    if (!absolute.startsWith("http://") && !absolute.startsWith("https://")) return@mapNotNull null
                    val filename = path.substringAfterLast("/")
                    AudioResult(
                        title = filename.ifBlank { anchor.text().ifBlank { "Audio file" } },
                        url = absolute,
                        source = runCatching { pageUrl.toHttpUrl().host }.getOrDefault("directory"),
                        format = extension.removePrefix(".").uppercase(Locale.ROOT)
                    )
                }.distinctBy { it.url }
        }
    }

    private fun score(query: String, result: AudioResult): Int {
        val terms = query.lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.length > 1 }.toSet()
        val filename = result.title.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), " ")
        val matched = terms.count { filename.contains(it) }
        return matched * 10 + if (filename.contains(query.lowercase(Locale.ROOT))) 20 else 0
    }

    companion object {
        private const val MAX_PAGE_CHARS = 1_500_000
        private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        private val AUDIO_EXTENSIONS = listOf(".mp3", ".m4a", ".aac", ".flac", ".ogg", ".opus", ".wav", ".wma")
    }
}
