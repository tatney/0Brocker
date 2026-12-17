package com.homeapp.features.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.homeapp.data.cloud.CloudRuntime
import com.homeapp.data.cloud.SupabaseGateway
import com.homeapp.data.model.ChatConversation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

@Composable
fun VoiceCallHistory(conversations: List<ChatConversation>, onOpen: (Long)->Unit, modifier: Modifier = Modifier) {
    if(!VoiceCalls.available && !CloudRuntime.preview) {
        Column(modifier.padding(16.dp)) {Text("Voice calls",style=MaterialTheme.typography.titleLarge);Text("Voice calling is not available in this release.")}
        return
    }
    var calls by remember {mutableStateOf<List<VoiceCall>>(emptyList())}
    var error by remember {mutableStateOf<String?>(null)}
    LaunchedEffect(Unit) {
        if(CloudRuntime.preview)return@LaunchedEffect
        while(true) {
            try {calls=VoiceCalls.refresh();error=null} catch(e: CancellationException){throw e} catch(_: Exception) {error="Call history is unavailable. Calling may still need server setup."}
            delay(5000)
        }
    }
    LazyColumn(modifier.fillMaxWidth(),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item {Text("Voice calls",style=MaterialTheme.typography.titleLarge)}
        item {Text(if(CloudRuntime.preview) "Calls require a live conversation between two signed-in users. Offline sample chat does not make calls." else "Open a conversation to verify devices and place a voice call. Keep the app open to receive calls.")}
        error?.let {item {Text(it,color=MaterialTheme.colorScheme.error)}}
        if(calls.isEmpty()) item {Text("No recent calls")}
        items(calls,key={it.id}) { call ->
            val title=conversations.firstOrNull{it.id==call.conversation}?.name ?: "Conversation ${call.conversation}"
            val expired=call.expires<=com.homeapp.core.time.currentTimeEpochSeconds()
            val status=if(expired && call.status=="RINGING") "Missed" else if(expired && call.status=="ACCEPTED") "Ended" else call.status.lowercase().replaceFirstChar{it.uppercase()}
            OutlinedButton(onClick={onOpen(call.conversation)},modifier=Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(4.dp)) {Text(title);Text((if(call.caller==SupabaseGateway.identity.value)"Outgoing" else "Incoming")+" · "+status)}
            }
        }
    }
}
