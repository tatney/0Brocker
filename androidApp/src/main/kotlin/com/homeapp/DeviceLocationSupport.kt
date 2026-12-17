package com.homeapp

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.gms.location.*
import com.homeapp.features.services.map.UserLocation

/** Foreground only. Falls back to Android providers when Play services cannot supply a fix. */
class DeviceLocationSupport(
    private val activity: ComponentActivity,
    private val explain: (Boolean, () -> Unit, () -> Unit) -> Unit,
) {
    private val manager get() = activity.getSystemService(android.content.Context.LOCATION_SERVICE) as LocationManager
    private val fused by lazy { LocationServices.getFusedLocationProviderClient(activity) }
    private val handler = Handler(Looper.getMainLooper())
    private var callback: LocationCallback? = null
    private var listener: LocationListener? = null
    private var generation = 0
    private var exact = false
    private var timeout: Runnable? = null
    private var expiry: Runnable? = null
    private var active = false
    private val permission = activity.registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (active) {
            if (allowed(Manifest.permission.ACCESS_COARSE_LOCATION)) acquire()
            else fail("Location permission is off. Enable it in Hive’s app permissions or enter your area manually.")
        }
    }
    private fun allowed(name: String) = activity.checkSelfPermission(name) == PackageManager.PERMISSION_GRANTED

    fun request(precise: Boolean) {
        stop()
        active = true
        exact = precise
        val session = generation
        UserLocation.awaitingConsent()
        explain(precise, {
            if (active && session == generation) {
                if (allowed(Manifest.permission.ACCESS_COARSE_LOCATION) &&
                    (!exact || allowed(Manifest.permission.ACCESS_FINE_LOCATION))) acquire()
                else permission.launch(if (exact) arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                    else arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION))
            }
        }, { if (session == generation) fail("Location was not shared. Enter your area or address manually.") })
    }

    @Suppress("MissingPermission")
    private fun acquire() {
        if (!androidx.core.location.LocationManagerCompat.isLocationEnabled(manager)) {
            fail("Turn on device location and try again.")
            return
        }
        UserLocation.acquiring()
        val session = generation
        val fine = exact && allowed(Manifest.permission.ACCESS_FINE_LOCATION)
        UserLocation.explain(if (exact && !fine)
            "Only approximate access is enabled. Enable Precise location in Hive’s app permissions for an address pin."
            else if (exact) "Finding a precise location. Move outdoors if the signal is weak."
            else "Finding your current area...")
        val receive: (Location) -> Unit = { location ->
            val age = (SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos) / 1_000_000
            if (active && session == generation && age in 0..30_000 && location.hasAccuracy()) {
                UserLocation.update(location.latitude, location.longitude,
                    com.homeapp.core.time.currentTimeEpochSeconds() - age / 1000,
                    location.accuracy, fine)
                if (exact && UserLocation.precisePoint() == null) UserLocation.explain(
                    if (!fine) "Approximate access only. Enable Precise location in Hive’s app permissions, then retry."
                    else "Waiting for accuracy within 25 m. Current estimate ±${kotlin.math.ceil(location.accuracy).toInt()} m.")
            }
        }
        val cb = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) { result.locations.forEach(receive) }
        }
        callback = cb
        try {
            val request = LocationRequest.Builder(if (fine) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY, 5000)
                .setMinUpdateIntervalMillis(2000).setMaxUpdateAgeMillis(30000)
                .setGranularity(if (fine) Granularity.GRANULARITY_FINE else Granularity.GRANULARITY_COARSE)
                .build()
            fused.requestLocationUpdates(request, cb, Looper.getMainLooper()).addOnSuccessListener {
                if (!active || session != generation) fused.removeLocationUpdates(cb)
            }.addOnFailureListener {
                if (active && session == generation) fallback(receive, fine)
            }
        } catch (_: Exception) { fallback(receive, fine) }
        timeout = Runnable {
            if (active && session == generation && (if (exact) UserLocation.precisePoint() == null else UserLocation.point.value == null))
                fail(if (exact) "A precise location was unavailable. Enable Precise location, move outdoors and retry, or choose a saved address."
                    else "Location was unavailable. Check device location and retry, or enter your area manually.")
        }.also { handler.postDelayed(it, 45000) }
        // Start fallback when Play services accepts the request but has not delivered a usable fix.
        handler.postDelayed({
            if (active && session == generation && (if (exact) UserLocation.precisePoint() == null else UserLocation.point.value == null))
                fallback(receive, fine)
        }, 10000)
        expiry = object : Runnable {
            override fun run() {
                if (!active || session != generation) return
                val fix = UserLocation.currentFix.value
                if (fix != null && !fix.usable(com.homeapp.core.time.currentTimeEpochSeconds(), exact))
                    UserLocation.clear("Location is out of date or insufficiently accurate. Waiting for a fresh reading.")
                handler.postDelayed(this, 5000)
            }
        }.also { handler.postDelayed(it, 5000) }
    }

    @Suppress("MissingPermission")
    private fun fallback(receive: (Location) -> Unit, fine: Boolean) {
        if (listener != null) return
        val next = LocationListener { receive(it) }
        listener = next
        val providers = if (fine) listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            else listOf(LocationManager.NETWORK_PROVIDER)
        for (provider in providers) runCatching {
            if (manager.isProviderEnabled(provider)) {
                manager.requestLocationUpdates(provider, 5000, 0f, next, Looper.getMainLooper())
                manager.getLastKnownLocation(provider)?.let(receive)
            }
        }
    }
    private fun fail(message: String) { stop(); UserLocation.clear(message) }
    fun stop() {
        active = false
        generation++
        callback?.let { runCatching { fused.removeLocationUpdates(it) } }
        callback = null
        listener?.let { runCatching { manager.removeUpdates(it) } }
        listener = null
        handler.removeCallbacksAndMessages(null)
        UserLocation.clear("Location sharing paused. Share location again to resume.")
    }
}
