package com.homeapp.features.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.homeapp.data.cloud.CloudRuntime
import com.homeapp.data.cloud.SupabaseGateway
import com.homeapp.data.cloud.json
import kotlinx.coroutines.launch

@Composable
fun ChatSecurityControls(conversation: Long, showCallButton: Boolean = true) {
    val scope=rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    var devices by remember { mutableStateOf<List<ChatDevice>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    fun load() { scope.launch {
        loading=true;error=null
        try { devices=SecureMessaging.devices(conversation) }
        catch(e: Exception) { error=e.message }
        finally {loading=false}
    } }
    if(CloudRuntime.preview) {
        Text("Offline sample chat · no encrypted delivery or calls",style=MaterialTheme.typography.labelSmall,modifier=Modifier.padding(8.dp))
        return
    }
    Row {
        TextButton(onClick={open=true;load()}) {Text("Chat security")}
        if(showCallButton && VoiceCalls.available) TextButton(onClick={scope.launch {
            try {VoiceCalls.start(conversation)} catch(e: Exception) {error=e.message;open=true}
        }}) {Text("Voice call")}
    }
    if(open) AlertDialog(onDismissRequest={open=false},title={Text("Verify chat devices")},
        text={Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("Compare your device fingerprint with the other person using another trusted channel. A new or revoked device requires verification again. The server still sees who communicates and when.")
            if(loading) Text("Loading device fingerprints…")
            devices.forEach { d ->
                Text((if(d.userId==SupabaseGateway.identity.value) "Your device" else "Contact device") + if(d.active) "" else " · revoked",modifier=Modifier.padding(top=12.dp))
                Text(d.id.chunked(8).joinToString(" "),style=MaterialTheme.typography.bodySmall)
                if(d.active && d.userId==SupabaseGateway.identity.value) TextButton(onClick={scope.launch {
                    try {
                        val calls=VoiceCalls.refresh().filter {it.status in listOf("RINGING","ACCEPTED")}
                        SupabaseGateway.rpc("revoke_chat_device",json("p_device" to d.id))
                        VoiceCalls.media?.disconnect();VoiceCalls.current.value=null
                        calls.forEach { call -> try {SupabaseGateway.function("voice-token",json("callId" to call.id,"end" to true))} catch(_: Exception) { /* The backend call is already ended; peers stop at their next poll. */ } }
                        load()
                    } catch(e: Exception) {error=e.message}
                }}) {Text("Revoke device and end calls")}
            }
            Text("Messages predating this update are not end-to-end encrypted. New devices cannot read older encrypted messages. Losing every enrolled device loses access to that encrypted history.",modifier=Modifier.padding(top=12.dp))
            error?.let {Text(it,color=MaterialTheme.colorScheme.error)}
        }},
        confirmButton={TextButton(enabled=!loading && devices.any {it.userId!=SupabaseGateway.identity.value && it.active},onClick={scope.launch {
            try {SecureMessaging.trust(conversation,devices);open=false} catch(e: Exception) {error=e.message}
        }}) {Text("Fingerprints verified")}},
        dismissButton={TextButton(onClick={open=false}) {Text("Close")}},
    )
}
