package com.homeapp.features.shell

import kotlin.test.Test
import kotlin.test.assertEquals

class StorefrontNavigationTest {
    @Test fun primaryDestinationsHaveStableOrder() {
        assertEquals(listOf("HOME", "PROPERTY", "SERVICES", "PAYMENTS"), storefrontDestinations)
    }

    @Test fun sectionToolsKeepTheirParentSelected() {
        for (route in listOf("PLANS", "LISTINGS", "ACTIVITY", "VERIFICATION")) {
            assertEquals("PROPERTY", storefrontSection(route))
        }
        assertEquals("SERVICES", storefrontSection("BOOKINGS"))
        assertEquals("PAYMENTS", storefrontSection("WALLET"))
        for (route in storefrontDestinations) assertEquals(route, storefrontSection(route))
    }
}
