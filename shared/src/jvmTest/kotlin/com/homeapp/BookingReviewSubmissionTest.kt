package com.homeapp

import com.homeapp.data.model.*
import com.homeapp.data.repository.MarketplaceRepository
import com.homeapp.features.services.review.saveBookingReview
import java.lang.reflect.Proxy
import kotlinx.coroutines.runBlocking
import kotlin.test.*

class BookingReviewSubmissionTest {
    private val review = Review(1, 2, 3, 4, 5, 5, 5, 5, 5, 5)

    @Test fun successfulCloudReviewDoesNotCallProhibitedStatusMutation() = runBlocking {
        val calls = mutableListOf<String>()
        val repository = repository { method ->
            calls += method
            if (method == "updateBookingStatus") error("Use the participant booking actions")
        }
        saveBookingReview(repository, review, BookingStatus.COMPLETED, cloud = true)
        assertEquals(listOf("insertReview"), calls)
    }

    @Test fun localReviewStillUpdatesLocalBookingAndSaveFailureDoesNotAdvanceIt() = runBlocking {
        val calls = mutableListOf<String>()
        saveBookingReview(repository { calls += it }, review, BookingStatus.COMPLETED, cloud = false)
        assertEquals(listOf("insertReview", "updateBookingStatus"), calls)
        calls.clear()
        assertFailsWith<IllegalStateException> {
            saveBookingReview(repository { calls += it; error("Review rejected") }, review, BookingStatus.COMPLETED, cloud = false)
        }
        assertEquals(listOf("insertReview"), calls)
    }

    private fun repository(onCall: (String) -> Unit): MarketplaceRepository = Proxy.newProxyInstance(
        MarketplaceRepository::class.java.classLoader, arrayOf(MarketplaceRepository::class.java)
    ) { _, method, _ -> onCall(method.name); Unit } as MarketplaceRepository
}
