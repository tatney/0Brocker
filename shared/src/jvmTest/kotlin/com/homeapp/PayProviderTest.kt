package com.homeapp

import com.homeapp.data.model.AuthState
import com.homeapp.data.model.ProviderStatus
import com.homeapp.data.model.ServiceProvider
import com.homeapp.data.model.User
import com.homeapp.features.payments.eligibleForPaymentReview
import com.homeapp.features.payments.matchesProviderSearch
import com.homeapp.features.payments.providerPaymentUserId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PayProviderTest {
    private val provider = ServiceProvider(
        id = 42, name = "Lake Repairs", emoji = "", category = "PLUMBING",
        rating = 4.5, reviewsCount = 3, jobsCompleted = 4, experienceYears = 1,
        headline = "", lat = 0.0, lng = 0.0, status = ProviderStatus.AVAILABLE,
        priceFrom = 500, isVerified = true, coverageRadiusKm = 5.0,
        qualificationValidUntil = 1000, technicianIdentity = "technician",
    )

    @Test
    fun searchMatchesNameAndService() {
        assertTrue(provider.matchesProviderSearch(""))
        assertTrue(provider.matchesProviderSearch("  LaKe  "))
        assertTrue(provider.matchesProviderSearch("repairs"))
        assertTrue(provider.matchesProviderSearch("plumbing"))
        assertFalse(provider.matchesProviderSearch("electrical"))
    }

    @Test
    fun reviewRequiresAnotherIdentifiableCurrentlyApprovedProvider() {
        assertTrue(provider.eligibleForPaymentReview("payer", 999))
        assertFalse(provider.eligibleForPaymentReview("technician", 999))
        assertFalse(provider.eligibleForPaymentReview("payer", 1000))
        assertFalse(provider.copy(isVerified = false).eligibleForPaymentReview("payer", 999))
        assertFalse(provider.copy(technicianIdentity = " ").eligibleForPaymentReview("payer", 999))
        assertFalse(provider.copy(name = " ").eligibleForPaymentReview("payer", 999))
        assertFalse(provider.copy(id = 0).eligibleForPaymentReview("payer", 999))
    }

    @Test
    fun liveReviewNeedsAnOnboardedAccountAndActiveIdentity() {
        val account = AuthState.SignedIn(User(7, "Payer", "", null, "", false), isOnboarded = true)
        assertNull(providerPaymentUserId(null, "payer", preview = false))
        assertNull(providerPaymentUserId(AuthState.SignedOut, "payer", preview = false))
        assertNull(providerPaymentUserId(account.copy(isOnboarded = false), "payer", preview = false))
        assertNull(providerPaymentUserId(account, null, preview = false))
        assertEquals(7L, providerPaymentUserId(account, "payer", preview = false))
        assertEquals(7L, providerPaymentUserId(account, null, preview = true))
    }
}
