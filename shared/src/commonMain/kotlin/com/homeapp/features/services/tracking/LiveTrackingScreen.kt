package com.homeapp.features.services.tracking
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.homeapp.features.services.map.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

/** Booking status is authoritative; no timer or animation fabricates GPS arrival. */
@Composable
fun LiveTrackingScreen(onBack: ()->Unit,onServiceStarted: ()->Unit,onChat: ()->Unit = {},viewModel: TrackingViewModel=viewModel()) {
    val state by viewModel.uiState.collectAsState()
    Column(Modifier.fillMaxSize().padding(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        TextButton(onClick=onBack){Text("Back")}
        com.homeapp.core.widgets.BookingSteps(2)
        com.homeapp.core.widgets.DesignHero("Service progress", "Your booking status", "Updates from your service request, all in one place.")
        Text(state.providerName);Text(state.category);Text(state.status.replace('_',' '))
        val fix=state.providerFix
        if(fix!=null) {
            DiscoveryMapCanvas(listOf(DiscoveryPin(1,fix.point,"Technician")),1,{},Color(0xFF009C78),Modifier.fillMaxWidth().height(280.dp),center=fix.point,userPoint=state.customerPoint)
            Text("Approximate technician location. Updated ${com.homeapp.core.time.currentTimeEpochSeconds()-fix.capturedAt} seconds ago; expires after two minutes.")
        } else Text("No current technician location is shared. Sharing is optional and available only while travelling.")
        Text("A location pin does not confirm arrival. Confirm only after you see the technician.")
        Button(onClick=onServiceStarted){Text("Open booking confirmations")}
    }
}
