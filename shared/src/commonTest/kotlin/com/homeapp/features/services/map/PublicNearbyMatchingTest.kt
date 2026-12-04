package com.homeapp.features.services.map

import com.homeapp.data.model.*
import kotlin.test.*

class PublicNearbyMatchingTest {
    private val publicProvider = ServiceProvider(1, "Technician", "", "PLUMBING", 4.5, 5, 10, 2, "Repair", 0.0, 0.001,
        ProviderStatus.AVAILABLE, 500, true, 10.0, qualificationValidUntil = 1000)

    @Test fun guestCanSeePublishedProviderWithoutReceivingPrivateIdentity() {
        val result = nearbyMatches(listOf(publicProvider), GeoPoint(0.0, 0.0), ServiceCategory.ALL, "", SortOption.NEAREST, 100, publicCatalogue = true)
        assertEquals(listOf(1L), result.map { it.id })
        assertEquals("", result.single().technicianIdentity)
        assertTrue(nearbyMatches(result, GeoPoint(0.0, 0.0), ServiceCategory.ALL, "", SortOption.NEAREST, 100).isEmpty())
    }

    @Test fun publicBrowseStillExcludesExpiredUnverifiedAndUnavailableProviders() {
        val rows = listOf(publicProvider.copy(id = 2, qualificationValidUntil = 100), publicProvider.copy(id = 3, isVerified = false),
            publicProvider.copy(id = 4, status = ProviderStatus.OFFLINE))
        assertTrue(nearbyMatches(rows, GeoPoint(0.0, 0.0), ServiceCategory.ALL, "", SortOption.NEAREST, 100, publicCatalogue = true).isEmpty())
    }
}
