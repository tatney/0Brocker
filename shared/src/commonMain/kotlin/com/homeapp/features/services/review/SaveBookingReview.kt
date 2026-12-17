package com.homeapp.features.services.review

import com.homeapp.data.model.BookingStatus
import com.homeapp.data.model.Review
import com.homeapp.data.repository.MarketplaceRepository

/** Cloud review submission is a participant RPC; its generic status setter is prohibited. */
internal suspend fun saveBookingReview(repository: MarketplaceRepository, review: Review, status: BookingStatus, cloud: Boolean) {
    repository.insertReview(review)
    if (!cloud && status in listOf(BookingStatus.COMPLETED, BookingStatus.PAYMENT)) {
        repository.updateBookingStatus(review.bookingId, BookingStatus.REVIEWED)
    }
}
