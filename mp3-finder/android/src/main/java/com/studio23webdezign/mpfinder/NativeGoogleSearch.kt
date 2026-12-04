package com.studio23webdezign.mpfinder

import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * On-device Google dork discovery. Requests run sequentially and are bounded
 * to avoid aggressive traffic and excessive memory use on mobile devices.
 */
class NativeGoogleSearch(
    private val client: OkHttpClient = defaultClient()
) {
    fun search(term: String): List<AudioResult> {
        val query = normalizeQuery(term)
        require(query.isNotBlank()) { "Enter an artist, track or album name." }

        val directoryPages = linkedSetOf<String>()
        val candidates = linkedMapOf<String, AudioResult>()
        val failures = mutableListOf<String>()
        var successfulSearches = 0

        DorkQueryBuilder.build(query).forEachIndexed { index, dork ->
            try {
                val page = fetchGoogleResults(dork, query)
                successfulSearches++
                page.directAudio.forEach { result -> candidates.putIfBetter(query, result) }
                page.directoryPages.forEach { directoryPages.add(it) }
            } catch (error: Exception) {
                failures += (error.message ?: "Google search failed")
            }

            // A small pause between queries is deliberate: this is a phone-side
            // HTML search client, not a high-throughput crawler.
            if (index < DorkQueryBuilder.build(query).lastIndex) {
                try {
                    Thread.sleep(QUERY_DELAY_MS)
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    throw IllegalStateException("Search was cancelled.")
                }
            }
        }

        if (successfulSearches == 0) {
            throw IllegalStateException(
                failures.firstOrNull()
                    ?: "Google could not return search results. Check your connection and try again."
            )
        }

        directoryPages.take(MAX_DIRECTORY_PAGES).forEach { pageUrl ->
            try {
                GoogleHtmlParser.parseDirectoryListing(
                    html = fetchHtml(pageUrl, MAX_DIRECTORY_HTML_BYTES),
                    pageUrl = pageUrl
                ).forEach { result -> candidates.putIfBetter(query, result) }
            } catch (_: Exception) {
                // A dead, blocked or non-directory page must not fail the
                // complete search. Other discovered pages remain usable.
            }
        }

        return candidates.values
            .sortedWith(
                compareByDescending<AudioResult> { relevanceScore(query, it) }
                    .thenBy { it.title.lowercase(Locale.ROOT) }
            )
            .take(MAX_RESULTS)
    }

    private fun fetchGoogleResults(dork: String, query: String): GoogleHtmlParser.SearchPage {
        val url = "https://www.google.com/search?q=${java.net.URLEncoder.encode(dork, StandardCharsets.UTF_8.name())}&num=20&hl=en&gbv=1&filter=0"
        val html = fetchHtml(url, MAX_SEARCH_HTML_BYTES)
        val parsed = GoogleHtmlParser.parseGoogleResults(html, url, query)

        val text = org.jsoup.Jsoup.parse(html).text()
        if (text.contains("detected unusual traffic", true) ||
            text.contains("Our systems have detected", true) ||
            text.contains("unusual traffic from your computer network", true)
        ) {
            throw IllegalStateException("Google temporarily requires a verification check. Try again later.")
        }
        if (text.contains("Before you continue to Google", true)) {
            throw IllegalStateException("Google returned a consent page instead of search results.")
        }
        if (parsed.directoryPages.isEmpty() && parsed.directAudio.isEmpty() &&
            text.contains("sorry", true) && text.contains("automated", true)
        ) {
            throw IllegalStateException("Google returned an automated-traffic verification page.")
        }
        return parsed
    }

    private fun fetchHtml(url: String, maxBytes: Int): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Accept", "text/html,application/xhtml+xml")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Request returned HTTP ${response.code}.")
            }
            val finalUrl = response.request.url
            if (finalUrl.scheme != "https") {
                throw IllegalStateException("The result redirected to an insecure HTTP page.")
            }

            val contentType = response.header("Content-Type").orEmpty()
            if (contentType.isNotBlank() &&
                !contentType.contains("text/html", true) &&
                !contentType.contains("application/xhtml", true)
            ) {
                throw IllegalStateException("The indexed result is not an HTML page.")
            }

            val body = response.body ?: throw IllegalStateException("The server returned an empty response.")
            return body.byteStream().use { input -> readBounded(input, maxBytes) }
        }
    }

    private fun readBounded(input: InputStream, maxBytes: Int): String {
        val output = ByteArrayOutputStream(minOf(maxBytes, 32 * 1024))
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (total < maxBytes) {
            val count = input.read(buffer, 0, minOf(buffer.size, maxBytes - total))
            if (count < 0) break
            output.write(buffer, 0, count)
            total += count
        }
        return output.toString(StandardCharsets.UTF_8.name())
    }

    private fun MutableMap<String, AudioResult>.putIfBetter(query: String, result: AudioResult) {
        val key = GoogleHtmlParser.canonicalKey(result.url)
        val existing = this[key]
        if (existing == null || relevanceScore(query, result) > relevanceScore(query, existing)) {
            this[key] = result
        }
    }

    private fun relevanceScore(query: String, result: AudioResult): Int {
        val tokens = query.lowercase(Locale.ROOT)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length > 1 }
            .toSet()
        val filename = result.title.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), " ")
        val matched = tokens.count { token -> filename.split(' ').any { it == token } }
        val coverage = if (tokens.isEmpty()) 0 else matched * 100 / tokens.size
        val phraseBonus = if (filename.contains(query.lowercase(Locale.ROOT))) 25 else 0
        val formatBonus = if (result.format == "MP3" || result.format == "M4A") 5 else 0
        return coverage + phraseBonus + formatBonus
    }

    private fun normalizeQuery(value: String): String =
        value.trim()
            .replace(Regex("[\\r\\n\\t]+"), " ")
            .replace("\"", "")
            .replace(Regex("\\s+"), " ")

    companion object {
        private const val MAX_SEARCH_HTML_BYTES = 1_500_000
        private const val MAX_DIRECTORY_HTML_BYTES = 2_000_000
        private const val MAX_DIRECTORY_PAGES = 20
        private const val MAX_RESULTS = 80
        private const val QUERY_DELAY_MS = 550L
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .followRedirects(true)
            .callTimeout(35, TimeUnit.SECONDS)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}

/** Deterministic query expansion: easy to unit-test and tune independently. */
internal object DorkQueryBuilder {
    fun build(query: String): List<String> {
        val clean = query.trim()
            .replace(Regex("[\\r\\n\\t]+"), " ")
            .replace("\"", "")
            .replace(Regex("\\s+"), " ")
        require(clean.isNotBlank()) { "Search query cannot be empty." }

        return listOf(
            """intitle:"index of" "$clean" (mp3 OR m4a OR flac OR aac)""",
            """intitle:"index of" ("music" OR "mp3" OR "audio") "$clean"""",
            """"$clean" (inurl:mp3 OR inurl:music OR inurl:audio)""",
            """"$clean" ("Index of" OR "directory listing") (mp3 OR m4a)""",
            """"$clean" (filetype:mp3 OR filetype:m4a)""",
            """inurl:"/music/" "$clean" (mp3 OR m4a)""",
            """inurl:"/audio/" "$clean" (mp3 OR m4a)"""
        ).distinct()
    }
}
