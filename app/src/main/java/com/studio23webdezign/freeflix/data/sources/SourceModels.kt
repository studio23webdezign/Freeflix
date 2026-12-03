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
    val territories: Set<String> = emptySet(),
    val reviewStatus: SourceReviewStatus = SourceReviewStatus.RESEARCH_REQUIRED,
    val termsUrl: String? = null,
    val lastReviewedAtEpochMillis: Long? = null,
    val metadataReuseAllowed: Boolean = false,
    val artworkReuseAllowed: Boolean = false,
    val inAppPlaybackAllowed: Boolean = false,
    val commercialUseAllowed: Boolean = false
) {
    /** A source cannot be enabled for production ingestion until its review is approved. */
    fun canRunProductionScans(): Boolean =
        enabled && reviewStatus == SourceReviewStatus.APPROVED &&
            !termsUrl.isNullOrBlank() && lastReviewedAtEpochMillis != null
}

enum class SourceCountry { UNITED_STATES, UNITED_KINGDOM }
enum class AccessMethod { OFFICIAL_API, OFFICIAL_FEED, OFFICIAL_EMBED, DIRECT_STREAM }
enum class RightsBasis { PUBLIC_DOMAIN, OPEN_LICENSE, PROVIDER_AUTHORIZATION, OFFICIAL_EMBED_PERMISSION }
enum class SourceReviewStatus {
    DISCOVERED, RESEARCH_REQUIRED, APPROVED, INTEGRATED, SUSPENDED, REJECTED
}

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
    /** Unknown dates are held for review, never silently admitted to the 1990+ catalogue. */
    fun isWithinCatalogueWindow(): Boolean = kind != MediaKind.LIVE_CHANNEL && year != null && year >= 1990
}
