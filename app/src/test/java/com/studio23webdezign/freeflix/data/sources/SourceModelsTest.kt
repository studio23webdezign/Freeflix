package com.studio23webdezign.freeflix.data.sources

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceModelsTest {
    @Test fun sourceCannotRunProductionScansBeforeApproval() {
        val source = source()
        assertFalse(source.canRunProductionScans())
        assertFalse(source.copy(reviewStatus = SourceReviewStatus.SUSPENDED).canRunProductionScans())
        assertFalse(source.copy(reviewStatus = SourceReviewStatus.REJECTED).canRunProductionScans())
    }

    @Test fun approvedSourceRequiresTermsUrlAndReviewTimestamp() {
        val source = source().copy(reviewStatus = SourceReviewStatus.APPROVED)
        assertFalse(source.canRunProductionScans())
        assertFalse(source.copy(termsUrl = null).canRunProductionScans())
        assertFalse(source.copy(lastReviewedAtEpochMillis = null).canRunProductionScans())
        assertTrue(source.copy(
            termsUrl = "https://provider.example.org/terms",
            lastReviewedAtEpochMillis = 100
        ).canRunProductionScans())
    }

    @Test fun disabledSourceCannotRunEvenWhenApproved() {
        val source = source().copy(
            enabled = false,
            reviewStatus = SourceReviewStatus.APPROVED,
            termsUrl = "https://provider.example.org/terms",
            lastReviewedAtEpochMillis = 100
        )
        assertFalse(source.canRunProductionScans())
    }

    @Test fun unknownReleaseYearIsHeldForReview() {
        assertFalse(discovered(year = null).isWithinCatalogueWindow())
        assertFalse(discovered(year = 1989).isWithinCatalogueWindow())
        assertTrue(discovered(year = 1990).isWithinCatalogueWindow())
    }

    private fun source() = StreamingSource(
        id = "source-1",
        name = "Test Provider",
        homepage = "https://provider.example.org",
        originCountry = SourceCountry.UNITED_STATES,
        accessMethod = AccessMethod.OFFICIAL_API,
        rightsBasis = RightsBasis.PROVIDER_AUTHORIZATION
    )

    private fun discovered(year: Int?) = DiscoveredTitle(
        providerId = "provider-title-1",
        title = "Test title",
        year = year,
        kind = MediaKind.MOVIE,
        playbackMethod = AccessMethod.OFFICIAL_API
    )
}
