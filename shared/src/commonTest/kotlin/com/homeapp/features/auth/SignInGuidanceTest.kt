package com.homeapp.features.auth

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class SignInGuidanceTest {
    @Test fun invalidLiveCredentialsExplainSeparateAccounts() {
        assertContains(signInErrorMessage("Invalid login credentials", live = true), "live account")
        assertContains(signInErrorMessage("Invalid email or password", live = true), "Preview")
    }

    @Test fun offlineFailureDoesNotSuggestUsingLiveCredentials() {
        assertContains(signInErrorMessage("Invalid email or password", live = false), "offline workspace")
    }

    @Test fun preservesConfirmationAndNetworkErrors() {
        for (message in listOf("Email not confirmed", "Request timed out", "Too many requests")) {
            assertEquals(message, signInErrorMessage(message, live = true))
        }
    }
}
