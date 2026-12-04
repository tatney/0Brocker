package com.homeapp.features.services

import com.homeapp.features.services.booking2.*
import com.homeapp.navigation.Routes
import kotlin.test.*

class RequestDraftTest {
    @Test fun savedOrUploadingRequestCannotChangeTheSnapshotUsedByRetries() {
        for (state in listOf(RequestUiState(description = "Saved issue", requestSaved = true), RequestUiState(description = "Uploading issue", isBusy = true))) {
            val changed = state.editDraft { copy(description = "Different issue", locationText = "Other address", photos = emptyList(), urgency = "Schedule") }
            assertEquals(state, changed)
            assertFalse(state.canEditDraft)
        }
        assertEquals("Edited", RequestUiState().editDraft { copy(description = "Edited") }.description)
    }

    @Test fun profileSchedulingCarriesItsIntentIntoTheRequestRoute() {
        assertEquals("home-services/request/12?scheduled=true", Routes.requestService(12, scheduled = true))
        assertEquals("home-services/request/12", Routes.requestService(12))
        assertEquals("Schedule", initialRequestState(scheduled = true).urgency)
        assertEquals("NOW", initialRequestState(scheduled = false).urgency)
        assertFails { bookingSchedule("Schedule", "", "", 100) }
    }
}
