package com.studio23webdezign.freeflix.data.sources

/**
 * A registered catalogue provider. Registration does not imply that a provider
 * permits direct playback; that permission is recorded separately.
 */
data class StreamingSource(
    val id: String,
    val name: String,
    val homepage: String,
    val originCountry: SourceCountry,
    val accessMethod: AccessMethod,
    val rightsBasis: RightsBasis,
    val enabled: Boolean = true,
    val territories: Set<String> = emptySet()
)

enum class SourceCountry { UNITED_STATES, UNITED_KINGDOM }
enum class AccessMethod { OFFICIAL_API, OFFICIAL_FEED, OFFICIAL_EMBED, DIRECT_STREAM }
enum class RightsBasis { PUBLIC_DOMAIN, OPEN_LICENSE, PROVIDER_AUTHORIZATION, OFFICIAL_EMBED_PERMISSION }

enum class MediaKind { MOVIE, SERIES, DOCUMENTARY, LIVE_CHANNEL }

data class DiscoveredTitle(
    val providerId: String,
    val title: String,
    val year: Int?,
    val kind: MediaKind,
    val synopsis: String? = null,
    val posterUrl: String? = null,
    val playbackUri: String? = null,
    val playbackMethod: AccessMethod,
    val allowedTerritories: Set<String> = emptySet()
) {
    fun isWithinCatalogueWindow(): Boolean = year == null || year >= 1990
}

data class SourceScanReport(
    val sourceId: String,
    val startedAtEpochMillis: Long,
    val finishedAtEpochMillis: Long,
    val discoveredCount: Int,
    val updatedCount: Int,
    val unavailableCount: Int,
    val warnings: List<String> = emptyList()
)
