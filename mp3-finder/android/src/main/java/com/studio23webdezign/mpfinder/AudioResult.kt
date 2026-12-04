package com.studio23webdezign.mpfinder

/** A candidate audio URL discovered from an indexed web page. */
data class AudioResult(
    val title: String,
    val url: String,
    val source: String,
    val format: String
)
