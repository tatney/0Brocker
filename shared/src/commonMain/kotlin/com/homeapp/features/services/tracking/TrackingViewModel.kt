package com.homeapp.features.services.tracking

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.homeapp.data.AppContainer
import com.homeapp.data.cloud.*
import com.homeapp.features.services.map.GeoPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TrackingUiState(
    val providerName: String = "Provider",
    val category: String = "",
    val status: String = "",
    val customerPoint: GeoPoint? = null,
    val providerFix: BookingFix? = null,
)

data class BookingFix(val point: GeoPoint,val capturedAt: Long)

class TrackingViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {

    private val bookingId: Long = savedStateHandle.get<Long>("bookingId") ?: 0L

    private val _uiState = MutableStateFlow(TrackingUiState())
    val uiState: StateFlow<TrackingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            cloudFlow<BookingFix?>(null) {
                SupabaseGateway.rpc("booking_location",json("p_booking" to bookingId)).rows().firstOrNull()?.let {BookingFix(GeoPoint(it.double("lat"),it.double("lng")),it.epoch("updated_at"))}
            }.collect {fix->_uiState.update {it.copy(providerFix=fix)}}
        }
        viewModelScope.launch {
            AppContainer.marketplaceRepository.observeBookingById(bookingId).collect { booking ->
                if (booking != null) {
                    _uiState.update {
                        it.copy(
                            providerName = booking.providerName.ifBlank { "Provider" },
                            category = booking.serviceType,
                            status = booking.status.name,
                            customerPoint = GeoPoint(booking.lat,booking.lng),
                        )
                    }
                }
            }
        }
    }
}
