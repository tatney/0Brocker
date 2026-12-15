package com.homeapp.features.services.map

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Platform locations are optional and never replaced by a fictitious user dot. */
enum class LocationAcquisition { IDLE, CONSENT, LOCATING, READY, FAILED }

object UserLocation {
    private val acquisition=MutableStateFlow(LocationAcquisition.IDLE)
    val acquisitionState=acquisition.asStateFlow()
    fun awaitingConsent(){acquisition.value=LocationAcquisition.CONSENT}
    fun acquiring(){acquisition.value=LocationAcquisition.LOCATING}
    suspend fun currentAreaPoint(timeoutMillis:Long=60000):GeoPoint {
        request()
        acquisitionState.first{it!=LocationAcquisition.CONSENT}
        return kotlinx.coroutines.withTimeout(timeoutMillis) {
            val phase=acquisitionState.first{it==LocationAcquisition.READY || it==LocationAcquisition.FAILED}
            check(phase!=LocationAcquisition.FAILED){status.value}
            val fix=point.value
            check(fix!=null && com.homeapp.core.time.currentTimeEpochSeconds()-fixEpoch.value in 0..300){"No recent device location is available. Try again or enter your area manually."}
            fix
        }
    }
    private val mutable = MutableStateFlow<GeoPoint?>(null)
    private val notice = MutableStateFlow("Share your location for distances and arrival estimates.")
    private val captured=MutableStateFlow(0L)
    val fixEpoch=captured.asStateFlow()
    val point = mutable.asStateFlow()
    val status = notice.asStateFlow()
    var request: () -> Unit = { explain("Location is unavailable on this platform.") }
    var stop: () -> Unit = {clear("Location sharing stopped.")}
    fun explain(message: String) { notice.value = message }
    fun clear(message: String) { mutable.value = null; captured.value=0L; explain(message);acquisition.value=LocationAcquisition.FAILED }
    fun update(lat: Double, lng: Double, capturedAt: Long = com.homeapp.core.time.currentTimeEpochSeconds()) {
        if (lat in -90.0..90.0 && lng in -180.0..180.0) {
            mutable.value = GeoPoint(lat,lng)
            captured.value=capturedAt
            acquisition.value=LocationAcquisition.READY
            explain("Using device location. Provider pins are approximate; estimates exclude traffic.")
        }
    }
}
