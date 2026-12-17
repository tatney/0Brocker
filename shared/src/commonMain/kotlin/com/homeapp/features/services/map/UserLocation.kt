package com.homeapp.features.services.map

import com.homeapp.core.time.currentTimeEpochSeconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class LocationAcquisition { IDLE, CONSENT, LOCATING, READY, FAILED }

data class DeviceLocationFix(
    val point: GeoPoint, val capturedAt: Long, val accuracyMetres: Float, val precisePermission: Boolean,
) {
    fun usable(now: Long, exact: Boolean = false): Boolean =
        point.lat.isFinite() && point.lng.isFinite() && point.lat in -90.0..90.0 && point.lng in -180.0..180.0 &&
            accuracyMetres.isFinite() && accuracyMetres > 0 &&
            now - capturedAt in 0..(if (exact) 30L else 60L) &&
            accuracyMetres <= (if (exact) 25f else 5000f) && (!exact || precisePermission)
}

/** Device accuracy is an estimate. Users still need to confirm the correct entrance. */
object UserLocation {
    private val acquisition = MutableStateFlow(LocationAcquisition.IDLE)
    val acquisitionState = acquisition.asStateFlow()
    private val fix = MutableStateFlow<DeviceLocationFix?>(null)
    val currentFix = fix.asStateFlow()
    private val mutable = MutableStateFlow<GeoPoint?>(null)
    val point = mutable.asStateFlow()
    private val captured = MutableStateFlow(0L)
    val fixEpoch = captured.asStateFlow()
    private val notice = MutableStateFlow("Share your location for distances and arrival estimates.")
    val status = notice.asStateFlow()
    var request: () -> Unit = { clear("Location is unavailable on this platform.") }
    var requestPrecise: () -> Unit = { clear("Precise location is unavailable on this platform.") }
    var stop: () -> Unit = { clear("Location sharing stopped.") }

    fun awaitingConsent() { reset(); acquisition.value = LocationAcquisition.CONSENT }
    fun acquiring() { reset(); acquisition.value = LocationAcquisition.LOCATING }
    private fun reset() { fix.value = null; mutable.value = null; captured.value = 0 }
    fun explain(message: String) { notice.value = message }
    fun clear(message: String) { reset(); explain(message); acquisition.value = LocationAcquisition.FAILED }
    fun precisePoint(now: Long = currentTimeEpochSeconds()): GeoPoint? =
        fix.value?.takeIf { it.usable(now, exact = true) }?.point

    suspend fun currentAreaPoint(timeoutMillis: Long = 60000): GeoPoint {
        request()
        acquisitionState.first { it != LocationAcquisition.CONSENT }
        return kotlinx.coroutines.withTimeout(timeoutMillis) {
            val phase = acquisitionState.first { it == LocationAcquisition.READY || it == LocationAcquisition.FAILED }
            check(phase != LocationAcquisition.FAILED) { status.value }
            checkNotNull(fix.value?.takeIf { it.usable(currentTimeEpochSeconds()) }?.point) {
                "No recent device location is available. Try again or enter your area manually."
            }
        }
    }

    fun update(lat: Double, lng: Double, capturedAt: Long = currentTimeEpochSeconds(),
        accuracyMetres: Float = Float.NaN, precisePermission: Boolean = false): Boolean {
        val next = DeviceLocationFix(GeoPoint(lat,lng), capturedAt, accuracyMetres, precisePermission)
        val now = currentTimeEpochSeconds()
        if (!next.usable(now)) return false
        val previous = fix.value
        // Avoid replacing a fresh GPS fix with a less accurate network result.
        if (previous != null && previous.usable(now) && previous.capturedAt > capturedAt) return false
        if (previous != null && now - previous.capturedAt <= 10 && previous.accuracyMetres < accuracyMetres) return false
        fix.value = next
        mutable.value = next.point
        captured.value = capturedAt
        acquisition.value = LocationAcquisition.READY
        explain(if (next.usable(now, exact = true))
            "Estimated accuracy ±${kotlin.math.ceil(accuracyMetres).toInt()} m. Confirm your address and entrance."
            else "Approximate location · estimated accuracy ±${kotlin.math.ceil(accuracyMetres).toInt()} m. Suitable for area searches.")
        return true
    }
}
