package com.studio23webdezign.freeflix.data.sources

/**
 * Implementations must use provider-approved APIs, feeds, embeds or stream
 * endpoints. They must not bypass DRM, paywalls, access controls or provider terms.
 */
interface SourceConnector {
    val source: StreamingSource

    suspend fun scan(): Result<List<DiscoveredTitle>>

    suspend fun verifyPlayback(title: DiscoveredTitle): PlaybackCheck
}

data class PlaybackCheck(
    val available: Boolean,
    val checkedAtEpochMillis: Long,
    val reason: String? = null
)

interface SourceRegistry {
    fun enabledSources(): List<StreamingSource>
    fun connectorFor(sourceId: String): SourceConnector?
}
