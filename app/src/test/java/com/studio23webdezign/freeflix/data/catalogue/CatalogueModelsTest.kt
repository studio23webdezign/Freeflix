package com.studio23webdezign.freeflix.data.catalogue

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogueModelsTest {
    @Test fun acceptsUkOrUsProductionFrom1990Inclusive() {
        assertTrue(title(1990, setOf("GB")).isInScope())
        assertTrue(title(2024, setOf("US")).isInScope())
    }

    @Test fun rejectsUnknownOldOrNonUkUsProduction() {
        assertFalse(title(null, setOf("US")).isInScope())
        assertFalse(title(1989, setOf("GB")).isInScope())
        assertFalse(title(2020, setOf("ZA")).isInScope())
    }

    @Test fun freeAvailabilityIsTerritoryAndRightsSpecific() {
        val offer = offer()
        assertTrue(offer.isVerifiedFreeIn("ZA", 400))
        assertFalse(offer.isVerifiedFreeIn("US", 400))
        assertFalse(offer.isVerifiedFreeIn("ZA", 501))
    }

    @Test fun unapprovedRightsNeverPermitInAppPlayback() {
        assertFalse(offer(rights = RightsStatus.PENDING_REVIEW).canUseInAppPlayer("ZA", 400))
    }

    private fun title(year: Int?, countries: Set<String>) = CatalogueTitle(
        id = "title-1", displayTitle = "Test title", kind = CatalogueKind.MOVIE,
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
