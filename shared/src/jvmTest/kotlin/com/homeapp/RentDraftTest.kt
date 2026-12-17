package com.homeapp

import com.homeapp.features.payments.RentDraft
import kotlin.test.*

class RentDraftTest {
    @Test fun payingForAnotherRequiresDistinctTenantAndLandlordReferences() {
        val draft = RentDraft(true, " T-003 ", " L-009 ", "125000")
        assertTrue(draft.canReview)
        assertEquals("T-003", draft.tenantId)
        assertEquals("L-009", draft.landlordId)
        assertEquals(12_500_000L, draft.amountMinor)
        for (id in listOf("", "  ", "---", "T 003", "T@003", "A".repeat(65))) {
            assertFalse(RentDraft(true, id, "L-009", "125000").canReview)
            assertFalse(RentDraft(true, "T-003", id, "125000").canReview)
        }
        assertFalse(RentDraft(true, " T-003 ", "t-003", "125000").canReview)
    }

    @Test fun ownRentCannotCarryOverAnotherTenantOrReviewAnInvalidAmount() {
        val draft = RentDraft(false, "T-003", "L-009", "125000")
        assertTrue(draft.canReview)
        assertNull(draft.tenantId)
        for (amount in listOf("", "0", "-250", "100.50", "1000000001")) {
            assertFalse(RentDraft(false, "", "L-009", amount).canReview)
            assertFalse(RentDraft(true, "T-003", "L-009", amount).canReview)
        }
    }
}
