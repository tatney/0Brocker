package com.homeapp.features.services.tracking

import androidx.compose.runtime.*
import androidx.compose.material3.*
import com.homeapp.core.time.currentTimeEpochSeconds
import com.homeapp.data.cloud.*
import com.homeapp.features.services.map.UserLocation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** Explicit, foreground-only opt-in; leaving the job view revokes its current fix. */
@Composable
fun BookingLocationSharing(bookingId: Long) {
    var sharing by remember(bookingId) {mutableStateOf(false)}
    var notice by remember(bookingId) {mutableStateOf("")}
    val locationStatus by UserLocation.status.collectAsState()
    LaunchedEffect(sharing,bookingId) {
        if(!sharing) return@LaunchedEffect
        try {
            UserLocation.request()
            UserLocation.fixEpoch.collect {capturedAt->
                val point=UserLocation.point.value
                if(point!=null && currentTimeEpochSeconds()-capturedAt in 0..90) {
                    try {SupabaseGateway.rpc("share_booking_location",json("p_booking" to bookingId,"p_lat" to point.lat,"p_lng" to point.lng));notice="Current location shared with this booking's customer."}
                    catch(e:CancellationException){throw e}
                    catch(e:Exception){notice=e.message?:"Location could not be shared"}
                }
            }
        } finally {
            withContext(NonCancellable) { runCatching {SupabaseGateway.rpc("stop_booking_location",json("p_booking" to bookingId))} }
        }
    }
    Text("Share approximate device location with this customer while travelling. Sharing stops when you leave this view or the app goes to the background; old fixes expire after two minutes.",style=MaterialTheme.typography.bodySmall)
    OutlinedButton(onClick={sharing=!sharing}) {Text(if(sharing) "Stop sharing location" else "Share location for this job")}
    if(sharing) {
        Text(locationStatus,style=MaterialTheme.typography.bodySmall)
        TextButton(onClick={UserLocation.request()}){Text("Refresh device location")}
    }
    if(notice.isNotBlank()) Text(notice,style=MaterialTheme.typography.bodySmall)
}
