package com.studio23webdezign.mpfinder

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import java.util.Locale

/**
 * Pure HTML parsing for Google result pages and indexed directory listings.
 * Keeping this separate from networking makes the extraction rules testable.
 */
internal object GoogleHtmlParser {
    data class SearchPage(
        val directoryPages: List<String>,
        val directAudio: List<AudioResult>
    )

    fun parseGoogleResults(html: String, pageUrl: String, query: String): SearchPage {
        val document = Jsoup.parse(html, pageUrl)
        val directoryPages = linkedSetOf<String>()
        val directAudio = linkedMapOf<String, AudioResult>()

        // Google has several organic-result layouts. Modern desktop markup
        // often wraps an h3 in the result link; compact/basic markup can expose
        // a result link directly inside .g or .MjjYud without an h3. Restrict
        // fallback candidates to those known result containers so navigation,
        // footer and consent links are never treated as search results.
        val resultLinks = document.select("a:has(h3), div.MjjYud a[href], div.g a[href], div.ZINbbc a[href], div.Gx5Zad a[href]")
            .distinctBy { it.attr("href") }
        resultLinks.forEach { anchor ->
            val target = unwrapGoogleUrl(anchor.attr("href")) ?: return@forEach
            val parsed = runCatching { target.toHttpUrl() }.getOrNull() ?: return@forEach
            if (isGoogleHost(parsed.host)) return@forEach

            val title = anchor.selectFirst("h3")?.text().orEmpty()
                .ifBlank { anchor.text().ifBlank { anchor.attr("aria-label") } }
            val snippet = resultContainer(anchor)?.text().orEmpty()
            val extension = audioExtension(parsed.encodedPath)
            if (extension != null) {
                val filename = parsed.pathSegments.lastOrNull().orEmpty().ifBlank { title }
                val result = AudioResult(
                    title = filename,
                    url = parsed.toString(),
                    source = parsed.host,
                    format = extension.removePrefix(".").uppercase(Locale.ROOT)
                )
                directAudio.putIfAbsent(canonicalKey(result.url), result)
                return@forEach
            }

            val directoryMarker = DIRECTORY_MARKER.containsMatchIn("$title $snippet")
            if (directoryMarker) {
                directoryPages.add(parsed.newBuilder().fragment(null).build().toString())
            }
        }

        return SearchPage(directoryPages.toList(), directAudio.values.toList())
    }

    fun parseDirectoryListing(html: String, pageUrl: String): List<AudioResult> {
        val document = Jsoup.parse(html, pageUrl)
        return document.select("a[href]")
            .mapNotNull { anchor ->
                val target = anchor.absUrl("href")
                val parsed = runCatching { target.toHttpUrl() }.getOrNull() ?: return@mapNotNull null
                if (parsed.scheme != "https") return@mapNotNull null

                val extension = audioExtension(parsed.encodedPath) ?: return@mapNotNull null
                val filename = parsed.pathSegments.lastOrNull().orEmpty()
                    .ifBlank { anchor.text().ifBlank { "Audio file" } }

                AudioResult(
                    title = filename,
                    url = parsed.toString(),
                    source = parsed.host,
                    format = extension.removePrefix(".").uppercase(Locale.ROOT)
                )
            }
            .distinctBy { canonicalKey(it.url) }
    }

    fun unwrapGoogleUrl(href: String): String? {
        val resolved = runCatching {
            "https://www.google.com".toHttpUrl().resolve(href)
        }.getOrNull() ?: return null

        if (!isGoogleHost(resolved.host)) {
            return resolved.toString().takeIf { it.startsWith("https://") }
        }

        if (resolved.encodedPath == "/url") {
            // HttpUrl.queryParameter already percent-decodes exactly once.
            val target = resolved.queryParameter("q")
                ?: resolved.queryParameter("url")
                ?: resolved.queryParameter("adurl")
                ?: return null
            val parsed = runCatching { target.toHttpUrl() }.getOrNull() ?: return null
            return parsed.toString().takeIf { parsed.scheme == "https" }
        }
        return null
    }

    fun canonicalKey(url: String): String = runCatching {
        val parsed = url.toHttpUrl()
        "${parsed.host}${parsed.encodedPath}".lowercase(Locale.ROOT)
    }.getOrDefault(url.substringBefore("?").lowercase(Locale.ROOT))

    fun audioExtension(path: String): String? =
        AUDIO_EXTENSIONS.firstOrNull { path.lowercase(Locale.ROOT).endsWith(it) }

    private fun resultContainer(anchor: Element): Element? {
        var current: Element? = anchor
        repeat(6) {
            current = current?.parent()
            if (current == null) return null
            if (current!!.hasClass("MjjYud") || current!!.hasClass("g") ||
                current!!.hasClass("ZINbbc") || current!!.hasClass("Gx5Zad")) return current
        }
        return anchor.parent()
    }

    private fun isGoogleHost(host: String): Boolean =
        host.equals("google.com", true) ||
            host.endsWith(".google.com", true) ||
            host.equals("googleusercontent.com", true) ||
            host.endsWith(".googleusercontent.com", true)

    private val DIRECTORY_MARKER =
        Regex("(?i)\\b(index of|directory listing|parent directory)\\b")

    private val AUDIO_EXTENSIONS =
        listOf(".mp3", ".m4a", ".aac", ".flac", ".ogg", ".opus", ".wav", ".wma")
}
