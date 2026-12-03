package com.studio23webdezign.freeflix.data.catalogue

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogueModelsTest {
    @Test fun acceptsUkOrUsProductionFrom1990Inclusive() {
        assertTrue(title(1990, setOf("GB")).isInScope())
        assertTrue(title(2024, setOf("US")).isInScope())
        assertTrue(title(2000, setOf("CA", " us ")).isInScope())
    }

    @Test fun rejectsUnknownOldOrNonUkUsProduction() {
        assertFalse(title(null, setOf("US")).isInScope())
        assertFalse(title(1989, setOf("GB")).isInScope())
        assertFalse(title(2020, setOf("ZA")).isInScope())
        assertFalse(title(2020, setOf("USA")).isInScope())
    }

    @Test fun liveChannelsUseSeparateQualificationFromProducedTitles() {
        val channel = title(2020, setOf("GB"), kind = CatalogueKind.LIVE_CHANNEL)
        assertFalse(channel.isInScope())
    }

    @Test fun episodicStructureRequiresValidParentReferencesAndNumbers() {
        assertTrue(CatalogueSeason("s1", "series1", 1).isValid())
        assertFalse(CatalogueSeason("s1", "series1", -1).isValid())
        assertTrue(CatalogueEpisode("e1", "series1", "s1", 1, "Pilot", 2020, runtimeSeconds = 1800).isValid())
        assertFalse(CatalogueEpisode("e2", "series1", "s1", 0, "Pilot", 2020).isValid())
        assertFalse(CatalogueEpisode("e3", "series1", "s1", 1, "Pilot", 1989).isValid())
    }

    @Test fun artworkNeedsApprovedRightsAndAttributionToBeReusable() {
        val artwork = CatalogueArtwork(
            "art1", "title-1", "https://cdn.example.org/poster.jpg", "POSTER",
            RightsStatus.APPROVED, licenceName = "CC BY 4.0",
            attributionText = "Provider", sourceUrl = "https://example.org/source"
        )
        assertTrue(artwork.isReusable())
        assertFalse(artwork.copy(rightsStatus = RightsStatus.PENDING_REVIEW).isReusable())
        assertFalse(artwork.copy(licenceName = null, attributionText = null).isReusable())
    }

    @Test fun freeAvailabilityIsTerritoryAndRightsSpecific() {
        val offer = offer()
        assertTrue(offer.isVerifiedFreeIn("ZA", 400))
        assertFalse(offer.isVerifiedFreeIn("US", 400))
        assertFalse(offer.isVerifiedFreeIn("ZA", 501))
        assertFalse(offer.isVerifiedFreeIn("ZA", 50))
    }

    @Test fun libraryMembershipIsNotMislabelledAsFree() {
        assertFalse(offer().copy(libraryMembershipRequired = true).isVerifiedFreeIn("ZA", 400))
    }

    @Test fun unapprovedRightsNeverPermitInAppPlayback() {
        assertFalse(offer(rights = RightsStatus.PENDING_REVIEW).canUseInAppPlayer("ZA", 400))
    }

    @Test fun officialEmbedCanBeFreeButIsNotAPlayableDirectStream() {
        val embed = offer().copy(playbackMethod = PlaybackMethod.OFFICIAL_EMBED)
        assertTrue(embed.isVerifiedFreeIn("ZA", 400))
        assertFalse(embed.canUseInAppPlayer("ZA", 400))
    }

    private fun title(
        year: Int?,
        countries: Set<String>,
        kind: CatalogueKind = CatalogueKind.MOVIE
    ) = CatalogueTitle(
        id = "title-1", displayTitle = "Test title", kind = kind,
        originalReleaseYear = year, productionCountries = countries,
        metadataSourceId = "metadata-provider", metadataUpdatedAtEpochMillis = 100
    )

    private fun offer(rights: RightsStatus = RightsStatus.APPROVED) = StreamOffer(
        id = "offer-1", titleId = "title-1", sourceId = "provider-1",
        officialWatchUrl = "https://example.org/watch", offerType = OfferType.FREE_WITH_ADS,
        availabilityStatus = AvailabilityStatus.AVAILABLE_FREE_WITH_ADS,
        playbackMethod = PlaybackMethod.MEDIA3_AUTHORIZED_STREAM, territories = setOf("ZA"),
        rightsStatus = rights, lastCheckedAtEpochMillis = 100, verificationExpiresAtEpochMillis = 500
    )
}
