package com.studio23webdezign.mpfinder

import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.TimeUnit
import org.jsoup.Jsoup

/**
 * On-device HTML search client.
 *
 * Diagnostics deliberately report response metadata and parser counts, never
 * dump full HTML pages or complete audio URLs into Logcat.
 */
class NativeGoogleSearch(
    private val onDiagnostic: (String) -> Unit = {},
    private val client: OkHttpClient = defaultClient()
) {
    private fun report(message: String) {
        Log.d(TAG, message)
        runCatching { onDiagnostic(message) }
    }

    fun search(term: String): List<AudioResult> {
        val query = normalizeQuery(term)
        require(query.isNotBlank()) { "Enter an artist, track or album name." }

        val dorks = DorkQueryBuilder.build(query)
        val directoryPages = linkedSetOf<String>()
        val candidates = linkedMapOf<String, AudioResult>()
        val failures = mutableListOf<String>()
        var httpSuccessfulSearches = 0

        report("SEARCH_START query=${query.take(100)} dorks=${dorks.size}")
        for ((index, dork) in dorks.withIndex()) {
            try {
                report("DORK_START index=${index + 1}/${dorks.size} query=${dork.take(180)}")
                val page = fetchGoogleResults(dork, query)
                httpSuccessfulSearches++
                page.directAudio.forEach { result -> candidates.putIfBetter(query, result) }
                page.directoryPages.forEach { directoryPages.add(it) }
                report(
                    "DORK_PARSED index=${index + 1} directAudio=${page.directAudio.size} " +
                        "directoryPages=${page.directoryPages.size} totals=${candidates.size}/${directoryPages.size}"
                )
            } catch (error: GoogleRateLimitException) {
                val retry = error.retryAfterSeconds?.let { " retryAfterSeconds=$it" } ?: ""
                val reason = error.message ?: "Google rate-limited this request."
                failures += reason
                report("GOOGLE_RATE_LIMITED index=${index + 1} host=${error.host}$retry; stopping remaining dorks")
                // A 429 applies to the client/network, not just this query. Stop here.
                break
            } catch (error: Exception) {
                val reason = "${error.javaClass.simpleName}: ${error.message ?: "unknown error"}"
                failures += reason
                report("DORK_FAILED index=${index + 1} reason=$reason")
            }

            if (index < dorks.lastIndex) {
                try {
                    Thread.sleep(QUERY_DELAY_MS)
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    report("SEARCH_CANCELLED")
                    throw IllegalStateException("Search was cancelled.")
                }
            }
        }

        if (httpSuccessfulSearches == 0) {
            report("SEARCH_ABORTED no Google search pages were available")
            throw IllegalStateException(
                failures.firstOrNull()
                    ?: "Google could not return search results. Check your connection and try again."
            )
        }

        report("DIRECTORY_SCAN_START pages=${directoryPages.size} limit=$MAX_DIRECTORY_PAGES")
        directoryPages.take(MAX_DIRECTORY_PAGES).forEachIndexed { index, pageUrl ->
            try {
                val html = fetchHtml(pageUrl, MAX_DIRECTORY_HTML_BYTES, "directory ${index + 1}")
                val parsed = GoogleHtmlParser.parseDirectoryListing(html, pageUrl)
                parsed.forEach { result -> candidates.putIfBetter(query, result) }
                report("DIRECTORY_PARSED index=${index + 1} links=${parsed.size} totalCandidates=${candidates.size}")
            } catch (error: Exception) {
                report(
                    "DIRECTORY_FAILED index=${index + 1} host=${safeHost(pageUrl)} " +
                        "reason=${error.javaClass.simpleName}: ${error.message ?: "unknown error"}"
                )
            }
        }

        val sorted = candidates.values
            .sortedWith(
                compareByDescending<AudioResult> { relevanceScore(query, it) }
                    .thenBy { it.title.lowercase(Locale.ROOT) }
            )
            .take(MAX_RESULTS)

        report(
            "SEARCH_COMPLETE query=${query.take(100)} http200Pages=$httpSuccessfulSearches " +
                "directoryPages=${directoryPages.size} candidates=${candidates.size} returned=${sorted.size}"
        )
        if (sorted.isEmpty()) {
            report("NO_RESULTS_HINT Check Google challenge/consent markers, result-container count, and directory fetch errors above.")
        }
        return sorted
    }

    private fun fetchGoogleResults(dork: String, query: String): GoogleHtmlParser.SearchPage {
        val url = "https://www.google.com/search?q=${java.net.URLEncoder.encode(dork, StandardCharsets.UTF_8.name())}&num=20&hl=en&gbv=1&filter=0"
        val html = fetchHtml(url, MAX_SEARCH_HTML_BYTES, "Google search")
        val document = Jsoup.parse(html, url)
        val text = document.text()
        val title = document.title().take(120)
        val knownResultAnchors = document.select(
            "a:has(h3), div.MjjYud a[href], div.g a[href], div.ZINbbc a[href], div.Gx5Zad a[href]"
        ).size
        val parsed = GoogleHtmlParser.parseGoogleResults(html, url, query)

        report(
            "GOOGLE_HTML title=${title.ifBlank { "(empty)" }} chars=${html.length} " +
                "knownResultAnchors=$knownResultAnchors directAudio=${parsed.directAudio.size} " +
                "directoryPages=${parsed.directoryPages.size}"
        )

        if (text.contains("detected unusual traffic", true) ||
            text.contains("Our systems have detected", true) ||
            text.contains("unusual traffic from your computer network", true)
        ) {
            throw IllegalStateException("Google returned an unusual-traffic verification page (HTTP succeeded, search did not).")
        }
        if (text.contains("Before you continue to Google", true) ||
            text.contains("consent.google.com", true)
        ) {
            throw IllegalStateException("Google returned a consent page instead of search results.")
        }
        if (text.contains("To continue, please type the characters", true) ||
            text.contains("automated queries", true)
        ) {
            throw IllegalStateException("Google returned an automated-query challenge.")
        }
        if (knownResultAnchors == 0 && parsed.directoryPages.isEmpty() && parsed.directAudio.isEmpty()) {
            report("GOOGLE_MARKUP_UNRECOGNIZED title=${title.ifBlank { "(empty)" }} bodyText=${text.take(220)}")
        }
        return parsed
    }

    private fun fetchHtml(url: String, maxBytes: Int, label: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Accept", "text/html,application/xhtml+xml")
            .build()

        report("HTTP_START label=$label host=${safeHost(url)}")
        client.newCall(request).execute().use { response ->
            val contentType = response.header("Content-Type").orEmpty()
            report(
                "HTTP_RESPONSE label=$label status=${response.code} success=${response.isSuccessful} " +
                    "host=${response.request.url.host} contentType=${contentType.take(100)} " +
                    "redirects=${response.priorResponse != null}"
            )
            if (response.code == 429) {
                val retryAfter = parseRetryAfterSeconds(response.header("Retry-After"))
                report("HTTP_RATE_LIMIT label=$label retryAfter=${retryAfter ?: "unspecified"}")
                throw GoogleRateLimitException(response.request.url.host, retryAfter)
            }
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code} from ${response.request.url.host}.")
            }
            val finalUrl = response.request.url
            if (finalUrl.scheme != "https") {
                throw IllegalStateException("The result redirected to an insecure HTTP page.")
            }
            if (contentType.isNotBlank() &&
                !contentType.contains("text/html", true) &&
                !contentType.contains("application/xhtml", true)
            ) {
                throw IllegalStateException("Expected HTML but received ${contentType.take(80)}.")
            }

            val body = response.body ?: throw IllegalStateException("The server returned an empty response.")
            val html = body.byteStream().use { input -> readBounded(input, maxBytes) }
            report("HTTP_BODY label=$label chars=${html.length} truncated=${html.length >= maxBytes}")
            return html
        }
    }

    private fun safeHost(url: String): String =
        runCatching { java.net.URI(url).host ?: "invalid-url" }.getOrDefault("invalid-url")

    private fun parseRetryAfterSeconds(value: String?): Long? {
        if (value.isNullOrBlank()) return null
        value.trim().toLongOrNull()?.let { return it.coerceAtLeast(0) }
        return runCatching {
            val retryAt = java.time.ZonedDateTime.parse(value, java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME).toInstant()
            java.time.Duration.between(java.time.Instant.now(), retryAt).seconds.coerceAtLeast(0)
        }.getOrNull()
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
        private const val TAG = "MP3FinderSearch"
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

internal class GoogleRateLimitException(val host: String, val retryAfterSeconds: Long?) :
    IllegalStateException(buildString {
        append("Google rate limit (HTTP 429) from ").append(host).append(". ")
        if (retryAfterSeconds != null) append("Wait approximately ").append(retryAfterSeconds).append(" seconds before trying again.")
        else append("Wait a while before trying again.")
    })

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
