package com.studio23webdezign.freeflix

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AudioSearchQueryTest {
    @Test
    fun buildsTheSelectedSingleGoogleDorkExactly() {
        assertEquals(
            """intitle:"index of" "Mariah Carey" (mp3 OR m4a)""",
            buildAudioSearchDork("  Mariah Carey  ")
        )
    }

    @Test
    fun collapsesLineBreaksAndRemovesEmbeddedQuotes() {
        assertEquals(
            """intitle:"index of" "Mariah Carey" (mp3 OR m4a)""",
            buildAudioSearchDork("Mariah\n\"Carey\"")
        )
    }

    @Test
    fun rejectsBlankSearches() {
        assertThrows(IllegalArgumentException::class.java) {
            buildAudioSearchDork("  \n ")
        }
    }
}
