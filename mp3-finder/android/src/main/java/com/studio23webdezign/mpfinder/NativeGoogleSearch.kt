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
 * On-device Google dork search. Search pages and directory pages are fetched
 * directly by the Android device; no remote application backend or paid API.
 */
class NativeGoogleSearch {
    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .callTimeout(45, TimeUnit.SECONDS)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    fun search(term: String): List<AudioResult> {
        val clean = term.trim().replace(Regex("[\\r\\n\\t]+"), " ").replace("\"", "")
        require(clean.isNotBlank()) { "Enter an artist or track name." }

        val dorks = buildList {
            add("""intitle:"index of" "$clean" (mp3 OR m4a OR flac OR aac)""")
            add("""intitle:"index of" ("music" OR "mp3" OR "audio") "$clean"""")
            add("""("$clean") (inurl:mp3 OR inurl:music OR inurl:audio)""")
            add("""("$clean") ("Index of" OR "directory listing") (mp3 OR m4a)""")
            add("""("$clean") filetype:mp3 OR filetype:m4a""")
            add("""inurl:"/music/" "$clean" (mp3 OR m4a)""")
            add("""inurl:"/audio/" "$clean" (mp3 OR m4a)""")
        }.distinct()

        val directoryPages = linkedSetOf<String>()
        val directFiles = linkedMapOf<String, AudioResult>()
        val failures = mutableListOf<String>()
        var successfulSearches = 0

        dorks.forEach { dork ->
            try {
                val page = googleResults(dork)
                successfulSearches++
                page.directFiles.forEach { result ->
                    directFiles.putIfBetter(clean, result)
                }
                page.directoryPages.forEach { directoryPages.add(it) }
            } catch (e: Exception) {
                failures += (e.message ?: "Google search failed")
            }
        }

        if (successfulSearches == 0) {
            throw IllegalStateException(
                failures.firstOrNull()
                    ?: "Google could not return search results. Check your connection and try again."
            )
        }

        val found = directFiles
        directoryPages.take(MAX_DIRECTORY_PAGES).forEach { pageUrl ->
            runCatching { extractAudioLinks(pageUrl) }
                .getOrDefault(emptyList())
                .forEach { result -> found.putIfBetter(clean, result) }
        }

        return found.values
            .sortedWith(compareByDescending<AudioResult> { score(clean, it) }.thenBy { it.title.lowercase(Locale.ROOT) })
            .take(MAX_RESULTS)
    }

    private data class GooglePageResults(
        val directoryPages: List<String>,
        val directFiles: List<AudioResult>
    )

    private fun googleResults(dork: String): GooglePageResults {
        val url = "https://www.google.com/search".toHttpUrl().newBuilder()
            .addQueryParameter("q", dork)
            .addQueryParameter("num", "20")
            .addQueryParameter("hl", "en")
            .addQueryParameter("gbv", "1")
            .addQueryParameter("filter", "0")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Accept", "text/html,application/xhtml+xml")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Google search returned HTTP ${response.code}.")
            }

            val html = response.body?.string().orEmpty()
            if (html.isBlank()) throw IllegalStateException("Google returned an empty search page.")

            val document = Jsoup.parse(html, response.request.url.toString())
            val pageText = document.text()
            if (pageText.contains("detected unusual traffic", true) ||
                pageText.contains("Our systems have detected", true) ||
                pageText.contains("unusual traffic from your computer network", true)
            ) {
                throw IllegalStateException("Google temporarily requires a verification check. Try again later.")
            }
            if (document.selectFirst("form[action*=/sorry]") != null) {
                throw IllegalStateException("Google returned a verification page instead of search results.")
            }
            if (pageText.contains("Before you continue to Google", true) ||
                response.request.url.host.contains("consent.google", true)
            ) {
                throw IllegalStateException("Google returned a consent page instead of search results.")
            }

            val directoryPages = linkedSetOf<String>()
            val directFiles = linkedMapOf<String, AudioResult>()
            val resultAnchors = document.select("a:has(h3)")
            val anchors = if (resultAnchors.isNotEmpty()) resultAnchors else document.select("a[href]")

            anchors.forEach { anchor ->
                val target = unwrapGoogleUrl(anchor.attr("href")) ?: return@forEach
                val parsed = runCatching { target.toHttpUrl() }.getOrNull() ?: return@forEach
                if (isGoogleHost(parsed.host)) return@forEach

                val audioFormat = audioExtension(parsed.encodedPath)
                if (audioFormat != null) {
                    val filename = parsed.pathSegments.lastOrNull().orEmpty().ifBlank { anchor.text().ifBlank { "Audio file" } }
                    directFiles.putIfBetter(
                        dork,
                        AudioResult(filename, target, parsed.host, audioFormat.removePrefix(".").uppercase(Locale.ROOT))
                    )
                    return@forEach
                }

                val contextText = anchor.parent()?.parent()?.text().orEmpty()
                val anchorText = anchor.text()
                val urlLooksLikeDirectory = parsed.encodedPath.contains(Regex("/(music|mp3|audio|files|downloads?)/", RegexOption.IGNORE_CASE))
                val resultLooksLikeDirectory = anchorText.contains("index of", true) ||
                    contextText.contains("index of", true) ||
                    contextText.contains("directory listing", true)

                if (urlLooksLikeDirectory || resultLooksLikeDirectory || resultAnchors.isNotEmpty()) {
                    directoryPages.add(parsed.newBuilder().fragment(null).build().toString())
                }
            }

            return GooglePageResults(directoryPages.toList(), directFiles.values.toList())
        }
    }

    private fun unwrapGoogleUrl(href: String): String? {
        val resolved = runCatching {
            "https://www.google.com".toHttpUrl().resolve(href)
        }.getOrNull() ?: return null

        if (!isGoogleHost(resolved.host)) {
            return resolved.toString().takeIf { it.startsWith("http://") || it.startsWith("https://") }
        }

        if (resolved.encodedPath == "/url") {
            val target = resolved.queryParameter("q")
                ?: resolved.queryParameter("url")
                ?: resolved.queryParameter("adurl")
                ?: return null
            return decodeGoogleTarget(target)
        }
        return null
    }

    private fun decodeGoogleTarget(value: String): String? {
        val decoded = runCatching {
            URLDecoder.decode(value, StandardCharsets.UTF_8.name())
        }.getOrDefault(value)
        val parsed = runCatching { decoded.toHttpUrl() }.getOrNull() ?: return null
        return parsed.toString().takeIf { parsed.scheme == "https" || parsed.scheme == "http" }
    }

    private fun extractAudioLinks(pageUrl: String): List<AudioResult> {
        val request = Request.Builder()
            .url(pageUrl)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "text/html,application/xhtml+xml,*/*;q=0.8")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()

            val finalUrl = response.request.url
            val contentType = response.header("Content-Type").orEmpty()
            val html = response.body?.string().orEmpty()
            if (html.isBlank() || (contentType.isNotBlank() &&
                    !contentType.contains("text/html", true) &&
                    !contentType.contains("application/xhtml", true))
            ) return emptyList()

            val document = Jsoup.parse(html.take(MAX_PAGE_CHARS), finalUrl.toString())
            return document.select("a[href]")
                .mapNotNull { anchor ->
                    val absolute = anchor.absUrl("href")
                    val parsed = runCatching { absolute.toHttpUrl() }.getOrNull() ?: return@mapNotNull null
                    if (parsed.scheme != "http" && parsed.scheme != "https") return@mapNotNull null

                    val extension = audioExtension(parsed.encodedPath) ?: return@mapNotNull null
                    val filename = parsed.pathSegments.lastOrNull().orEmpty()
                        .ifBlank { anchor.text().ifBlank { "Audio file" } }

                    AudioResult(
                        title = filename,
                        url = parsed.toString(),
                        source = finalUrl.host,
                        format = extension.removePrefix(".").uppercase(Locale.ROOT)
                    )
                }
                .distinctBy { it.url }
        }
    }

    private fun audioExtension(path: String): String? =
        AUDIO_EXTENSIONS.firstOrNull { path.lowercase(Locale.ROOT).endsWith(it) }

    private fun isGoogleHost(host: String): Boolean =
        host.equals("google.com", true) ||
            host.endsWith(".google.com", true) ||
            host.equals("googleusercontent.com", true) ||
            host.endsWith(".googleusercontent.com", true)

    private fun MutableMap<String, AudioResult>.putIfBetter(query: String, result: AudioResult) {
        val key = runCatching {
            val url = result.url.toHttpUrl()
            "${url.host}${url.encodedPath}".lowercase(Locale.ROOT)
        }.getOrDefault(result.url.substringBefore("?").lowercase(Locale.ROOT))
        val previous = this[key]
        if (previous == null || score(query, result) > score(query, previous)) this[key] = result
    }

    private fun score(query: String, result: AudioResult): Int {
        val terms = query.lowercase(Locale.ROOT)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length > 1 }
            .toSet()
        val filename = result.title.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), " ")
        val matches = terms.count { filename.contains(it) }
        val coverage = if (terms.isEmpty()) 0 else (matches * 100 / terms.size)
        val exactPhrase = if (filename.contains(query.lowercase(Locale.ROOT))) 25 else 0
        val formatBonus = if (result.format == "MP3" || result.format == "M4A") 5 else 0
        return coverage + exactPhrase + formatBonus
    }

    companion object {
        private const val MAX_PAGE_CHARS = 1_500_000
        private const val MAX_DIRECTORY_PAGES = 30
        private const val MAX_RESULTS = 100
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        private val AUDIO_EXTENSIONS =
            listOf(".mp3", ".m4a", ".aac", ".flac", ".ogg", ".opus", ".wav", ".wma")
    }
}
