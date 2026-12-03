package com.studio23webdezign.freeflix.data.catalogue

enum class CatalogueKind { MOVIE, SERIES, DOCUMENTARY, LIVE_CHANNEL }
enum class OfferType { FREE, FREE_WITH_ADS, LIBRARY_ACCESS, FREE_TRIAL, PAID }
enum class AvailabilityStatus {
    UNKNOWN, AVAILABLE_FREE, AVAILABLE_FREE_WITH_ADS, LIBRARY_ACCESS_REQUIRED,
    PAID, TRIAL_ONLY, REGION_RESTRICTED, UNAVAILABLE, EXPIRED, RIGHTS_REVIEW, LINK_OUT_ONLY
}
enum class PlaybackMethod { MEDIA3_AUTHORIZED_STREAM, OFFICIAL_EMBED, PROVIDER_SDK, EXTERNAL_HANDOFF }
enum class RightsStatus { PENDING_REVIEW, APPROVED, REJECTED, SUSPENDED }

/** Production origin, metadata provenance, provider origin and viewing territory are separate facts. */
data class CatalogueTitle(
    val id: String,
    val displayTitle: String,
    val originalTitle: String? = null,
    val kind: CatalogueKind,
    val originalReleaseYear: Int?,
    /** ISO 3166-1 alpha-2 production country codes, e.g. GB and US. */
    val productionCountries: Set<String>,
    val originalLanguage: String? = null,
    val synopsis: String? = null,
    val genreIds: Set<String> = emptySet(),
    val externalIds: Map<String, String> = emptyMap(),
    val metadataSourceId: String,
    val metadataUpdatedAtEpochMillis: Long
) {
    /** Live channels are qualified separately; this rule applies to produced catalogue titles. */
    fun isInScope(): Boolean =
        kind != CatalogueKind.LIVE_CHANNEL &&
            originalReleaseYear != null && originalReleaseYear >= 1990 &&
            productionCountries.any { it.trim().uppercase() in setOf("GB", "US") } &&
            id.isNotBlank() && displayTitle.isNotBlank() && metadataSourceId.isNotBlank() &&
            metadataUpdatedAtEpochMillis >= 0

    fun hasValidIdentity(): Boolean =
        id.isNotBlank() && displayTitle.isNotBlank() && metadataSourceId.isNotBlank() &&
            productionCountries.all { it.trim().length == 2 }
}

data class CatalogueSeason(
    val id: String,
    val seriesId: String,
    val seasonNumber: Int,
    val title: String? = null
) {
    fun isValid(): Boolean = id.isNotBlank() && seriesId.isNotBlank() && seasonNumber >= 0
}

data class CatalogueEpisode(
    val id: String,
    val seriesId: String,
    val seasonId: String,
    val episodeNumber: Int,
    val displayTitle: String,
    val originalReleaseYear: Int?,
    val synopsis: String? = null,
    val runtimeSeconds: Int? = null
) {
    fun isValid(): Boolean =
        id.isNotBlank() && seriesId.isNotBlank() && seasonId.isNotBlank() &&
            episodeNumber > 0 && displayTitle.isNotBlank() &&
            (originalReleaseYear == null || originalReleaseYear >= 1990) &&
            (runtimeSeconds == null || runtimeSeconds > 0)
}

data class CatalogueArtwork(
    val id: String,
    val titleId: String,
    val imageUrl: String,
    val artworkType: String,
    val rightsStatus: RightsStatus,
    val licenceName: String? = null,
    val attributionText: String? = null,
    val sourceUrl: String
) {
    fun isReusable(): Boolean =
        id.isNotBlank() && titleId.isNotBlank() && imageUrl.startsWith("https://") &&
            sourceUrl.startsWith("https://") && rightsStatus == RightsStatus.APPROVED &&
            (!licenceName.isNullOrBlank() || !attributionText.isNullOrBlank())
}

data class StreamOffer(
    val id: String,
    val titleId: String,
    val sourceId: String,
    val officialWatchUrl: String,
    val offerType: OfferType,
    val availabilityStatus: AvailabilityStatus,
    val playbackMethod: PlaybackMethod,
    val territories: Set<String>,
    val rightsStatus: RightsStatus,
    val accountRequired: Boolean = false,
    val libraryMembershipRequired: Boolean = false,
    val lastCheckedAtEpochMillis: Long? = null,
    val verificationExpiresAtEpochMillis: Long? = null
) {
    fun isVerifiedFreeIn(territory: String, nowEpochMillis: Long): Boolean {
        val statusMatches = availabilityStatus == AvailabilityStatus.AVAILABLE_FREE ||
            availabilityStatus == AvailabilityStatus.AVAILABLE_FREE_WITH_ADS
        val offerMatches = offerType == OfferType.FREE || offerType == OfferType.FREE_WITH_ADS
        val checkIsFresh = lastCheckedAtEpochMillis != null &&
            verificationExpiresAtEpochMillis != null &&
            lastCheckedAtEpochMillis <= nowEpochMillis &&
            verificationExpiresAtEpochMillis >= nowEpochMillis
        return id.isNotBlank() && titleId.isNotBlank() && sourceId.isNotBlank() &&
            officialWatchUrl.startsWith("https://") && territory.isNotBlank() &&
            statusMatches && offerMatches && !libraryMembershipRequired &&
            territory.uppercase() in territories.map { it.trim().uppercase() } &&
            rightsStatus == RightsStatus.APPROVED && checkIsFresh
    }

    fun canUseInAppPlayer(territory: String, nowEpochMillis: Long): Boolean =
        isVerifiedFreeIn(territory, nowEpochMillis) &&
            playbackMethod == PlaybackMethod.MEDIA3_AUTHORIZED_STREAM
}
