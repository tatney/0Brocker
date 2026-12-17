package com.homeapp.features.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.homeapp.data.cloud.*
import kotlinx.coroutines.*

/** Foreground incoming and outgoing call UI. No claim of background push delivery. */
@Composable
fun VoiceCallHost() {
    com.homeapp.core.theme.ServicesBrandTheme { VoiceCallContent() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VoiceCallContent() {
    val identity by SupabaseGateway.identity.collectAsState()
    val auth by com.homeapp.data.AppContainer.authRepository.observeSession().collectAsState(com.homeapp.data.model.AuthState.SignedOut)
    val onboarded=(auth as? com.homeapp.data.model.AuthState.SignedIn)?.isOnboarded==true
    val foreground by VoiceCalls.foreground.collectAsState()
    val current by VoiceCalls.current.collectAsState()
    val media=VoiceCalls.media
    val mediaState = media?.state?.collectAsState()?.value ?: CallMediaState()
    var incoming by remember(identity) {mutableStateOf<VoiceCall?>(null)}
    var error by remember {mutableStateOf<String?>(null)}
    var busy by remember {mutableStateOf(false)}
    val scope=rememberCoroutineScope()
    var joined by remember {mutableStateOf<String?>(null)}
    LaunchedEffect(identity,foreground,onboarded) {
        if(identity==null || !VoiceCalls.available || !onboarded || !foreground) {
            joined=null
            media?.disconnect();VoiceCalls.ringing(false)
            incoming=null
            if(identity==null || !onboarded || !VoiceCalls.available) VoiceCalls.current.value=null
            return@LaunchedEffect
        }
        while(isActive) {
            try {
                val calls=VoiceCalls.refresh()
                incoming=calls.firstOrNull {it.caller!=identity && it.status=="RINGING" && it.expires>com.homeapp.core.time.currentTimeEpochSeconds()}
                VoiceCalls.ringing(incoming!=null)
                val active=VoiceCalls.current.value
                if(active!=null) {
                    val updated=calls.firstOrNull {it.id==active.id}
                    if(updated==null || updated.status !in listOf("RINGING","ACCEPTED") || updated.expires<=com.homeapp.core.time.currentTimeEpochSeconds()) {
                        media?.disconnect();VoiceCalls.current.value=null;joined=null
                    } else {
                        VoiceCalls.current.value=updated
                        if(updated.status=="ACCEPTED" && updated.caller==identity && joined!=updated.id) {
                            joined=updated.id
                            try {VoiceCalls.join(updated)} catch(e: CancellationException) {throw e} catch(e: Exception) {error=e.message}
                        }
                    }
                }
            } catch(e: CancellationException) {throw e} catch (_: Exception) { /* Recheck; never create unencrypted media. */ }
            // Cached deadlines still apply when the database cannot be reached.
            val now=com.homeapp.core.time.currentTimeEpochSeconds()
            if(incoming?.expires?.let {it<=now}==true) {incoming=null;VoiceCalls.ringing(false)}
            if(VoiceCalls.current.value?.expires?.let {it<=now}==true) {media?.disconnect();VoiceCalls.current.value=null;joined=null}
            delay(3000)
        }
    }
    val shown=current?:incoming
    if(shown==null && error!=null) Row {
        Text(error!!,modifier=Modifier.weight(1f),color=MaterialTheme.colorScheme.error)
        TextButton(onClick={error=null}) {Text("Dismiss")}
    }
    if(shown!=null) AlertDialog(onDismissRequest={},title={Text(if(current==null) "Incoming voice call" else "Voice call")},
        text={Column(Modifier.heightIn(max=440.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text(if(shown.status=="RINGING") "Ringing · app must stay open" else mediaState.status)
            Text("Call audio uses end-to-end encryption. Verify device fingerprints in the conversation.")
            ChatSecurityControls(shown.conversation,showCallButton=false)
            error?.let {Text(it,color=MaterialTheme.colorScheme.error)}
            if(shown.status=="ACCEPTED") FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                if(mediaState.status=="Disconnected") TextButton(enabled=!busy,onClick={scope.launch {
                    busy=true;error=null
                    try {VoiceCalls.join(shown)} catch(e: Exception){error=e.message} finally {busy=false}
                }}) {Text("Reconnect")}
                TextButton(onClick={scope.launch {try {media?.mute()} catch(e: Exception){error=e.message}}}) {Text(if(mediaState.muted)"Unmute" else "Mute")}
                TextButton(onClick={media?.speaker()}) {Text(if(mediaState.speaker)"Earpiece" else "Speaker")}
            }
        }},
        confirmButton={if(current==null) TextButton(enabled=!busy,onClick={scope.launch {
            busy=true;error=null;VoiceCalls.ringing(false)
            try {VoiceCalls.accept(shown);incoming=null} catch(e: Exception) {error=e.message} finally {busy=false}
        }}) {Text("Accept")}},
        dismissButton={TextButton(enabled=!busy,onClick={scope.launch {
            busy=true;error=null;VoiceCalls.ringing(false)
            try {if(current==null) VoiceCalls.decline(shown) else VoiceCalls.end(shown);incoming=null} catch(e: Exception) {error=e.message} finally {busy=false}
        }}) {Text(if(current==null)"Decline" else "Hang up")}},
    )
}
