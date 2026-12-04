package com.studio23webdezign.freeflix

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YouTubeUrlParserTest {
    @Test fun parsesWatchUrl() {
        assertEquals("dQw4w9WgXcQ", YouTubeUrlParser.parse("https://www.youtube.com/watch?v=dQw4w9WgXcQ")?.videoId)
    }
    @Test fun parsesShortUrl() {
        assertEquals("dQw4w9WgXcQ", YouTubeUrlParser.parse("https://youtu.be/dQw4w9WgXcQ?t=20")?.videoId)
    }
    @Test fun parsesShortsAndEmbedUrls() {
        assertEquals("dQw4w9WgXcQ", YouTubeUrlParser.parse("https://m.youtube.com/shorts/dQw4w9WgXcQ")?.videoId)
        assertEquals("dQw4w9WgXcQ", YouTubeUrlParser.parse("https://www.youtube.com/embed/dQw4w9WgXcQ")?.videoId)
    }
    @Test fun rejectsExternalAndMalformedUrls() {
        assertNull(YouTubeUrlParser.parse("https://example.com/watch?v=dQw4w9WgXcQ"))
        assertNull(YouTubeUrlParser.parse("https://youtube.com/watch?v=bad"))
        assertNull(YouTubeUrlParser.parse(null))
    }
}
