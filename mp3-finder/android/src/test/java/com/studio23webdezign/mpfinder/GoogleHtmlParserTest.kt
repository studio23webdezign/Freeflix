package com.studio23webdezign.mpfinder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleHtmlParserTest {
    @Test
    fun dorkBuilderCreatesDistinctSearchStrategies() {
        val queries = DorkQueryBuilder.build("Mariah Carey")

        assertEquals(7, queries.size)
        assertTrue(queries.any { it.contains("intitle:\"index of\"") })
        assertTrue(queries.any { it.contains("filetype:mp3") })
        assertTrue(queries.all { it.contains("Mariah Carey") })
    }

    @Test
    fun dorkBuilderRejectsBlankInputAndNormalizesWhitespace() {
        val queries = DorkQueryBuilder.build("  Mariah\n   Carey  ")

        assertTrue(queries.all { it.contains("Mariah Carey") })
        assertFalse(queries.any { it.contains("\n") })
    }

    @Test(expected = IllegalArgumentException::class)
    fun dorkBuilderRejectsBlankQuery() {
        DorkQueryBuilder.build("   ")
    }

    @Test
    fun googleParserOnlyReturnsDirectoryListingsAndDirectAudio() {
        val html = """
            <html><body>
              <div class="MjjYud">
                <a href="/url?q=https%3A%2F%2Ffiles.example%2Fmusic%2F">
                  <h3>Index of /music/</h3>
                </a>
                <span>Index of /music/ - directory listing</span>
              </div>
              <div class="MjjYud">
                <a href="https://cdn.example/Mariah-Carey-Hero.mp3">
                  <h3>Mariah Carey - Hero MP3</h3>
                </a>
                <span>Audio file</span>
              </div>
              <div class="MjjYud">
                <a href="https://news.example/mariah-profile">
                  <h3>Mariah Carey profile and latest news</h3>
                </a>
                <span>Biography and news</span>
              </div>
            </body></html>
        """.trimIndent()

        val result = GoogleHtmlParser.parseGoogleResults(
            html = html,
            pageUrl = "https://www.google.com/search?q=mariah",
            query = "Mariah Carey"
        )

        assertEquals(listOf("https://files.example/music/"), result.directoryPages)
        assertEquals(1, result.directAudio.size)
        assertEquals("Mariah-Carey-Hero.mp3", result.directAudio.single().title)
        assertEquals("MP3", result.directAudio.single().format)
    }

    @Test
    fun googleParserDoesNotCrawlUnrelatedOrganicResults() {
        val html = """
            <div class="MjjYud">
              <a href="https://example.org/article"><h3>Artist interview</h3></a>
              <span>Interview and biography</span>
            </div>
        """.trimIndent()

        val result = GoogleHtmlParser.parseGoogleResults(
            html,
            "https://www.google.com/search?q=artist",
            "artist"
        )

        assertTrue(result.directoryPages.isEmpty())
        assertTrue(result.directAudio.isEmpty())
    }

    @Test
    fun googleParserSupportsCompactResultLinksWithoutH3Headings() {
        val html = """
            <div class="MjjYud">
              <a href="https://cdn.example/audio/track.mp3">Artist - Track MP3</a>
              <div class="VwiC3b">Direct audio file result</div>
            </div>
            <div class="MjjYud">
              <a href="https://files.example/public-audio/">Index of public-audio</a>
              <div>Parent directory · directory listing</div>
            </div>
            <a href="https://example.org/privacy">Privacy</a>
        """.trimIndent()

        val result = GoogleHtmlParser.parseGoogleResults(
            html,
            "https://www.google.com/search?q=artist+track",
            "Artist Track"
        )

        assertEquals(1, result.directAudio.size)
        assertEquals("track.mp3", result.directAudio.single().title)
        assertEquals(listOf("https://files.example/public-audio/"), result.directoryPages)
    }

    @Test
    fun directoryParserResolvesRelativeAudioLinksAndIgnoresHtmlPages() {
        val html = """
            <html><body>
              <a href="../audio/track.mp3">track.mp3</a>
              <a href="album.m4a">album.m4a</a>
              <a href="details.html">details</a>
              <a href="javascript:alert(1)">bad link</a>
            </body></html>
        """.trimIndent()

        val results = GoogleHtmlParser.parseDirectoryListing(
            html,
            "https://files.example/music/artist/"
        )

        assertEquals(2, results.size)
        assertTrue(results.any { it.url == "https://files.example/music/audio/track.mp3" })
        assertTrue(results.any { it.url == "https://files.example/music/artist/album.m4a" })
    }

    @Test
    fun googleRedirectIsDecodedOnlyOnce() {
        val result = GoogleHtmlParser.unwrapGoogleUrl(
            "/url?q=https%3A%2F%2Fcdn.example%2Ftrack%2520name.mp3"
        )

        assertEquals("https://cdn.example/track%20name.mp3", result)
    }
}
