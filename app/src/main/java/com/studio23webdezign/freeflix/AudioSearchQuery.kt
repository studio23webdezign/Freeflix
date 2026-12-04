package com.studio23webdezign.freeflix

/**
 * Builds the single search query used by Audio Search.
 * User input is kept as one quoted phrase and control characters/quotes are removed.
 */
internal fun buildAudioSearchDork(query: String): String {
    val safeTerm = query.trim()
        .replace("\r", " ")
        .replace("\n", " ")
        .replace("\"", " ")
        .replace(Regex("\\s+"), " ")
        .trim()
    require(safeTerm.isNotEmpty()) { "Artist or song query must not be blank." }
    return """intitle:"index of" "$safeTerm" (mp3 OR m4a)"""
}
