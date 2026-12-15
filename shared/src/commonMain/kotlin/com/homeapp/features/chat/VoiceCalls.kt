package com.homeapp.features.chat

import com.homeapp.data.cloud.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.json.*

data class VoiceCall(val id: String, val conversation: Long, val caller: String, val status: String, val envelope: String, val expires: Long)
data class CallMediaState(val status: String = "Disconnected", val muted: Boolean = false, val speaker: Boolean = false)
interface VoiceMedia {
    val state: MutableStateFlow<CallMediaState>
    suspend fun connect(url: String, token: String, key: String)
    suspend fun mute()
    fun speaker()
    fun disconnect()
}

object VoiceCalls {
    val foreground = MutableStateFlow(false)
    var ringing: (Boolean) -> Unit = {}
    var media: VoiceMedia? = null
    val current = MutableStateFlow<VoiceCall?>(null)
    var requestMicrophone: suspend () -> Boolean = { false }
    private fun parse(r: JsonObject) = VoiceCall(r.string("id"),r.long("conversation_id"),r.string("caller_id"),r.string("status"),r.string("key_envelope"),r.epoch("expires_at"))
    val available get() = CloudRuntime.enabled && CloudRuntime.voiceCallsEnabled
    suspend fun refresh(): List<VoiceCall> {
        if(!available)return emptyList()
        return SupabaseGateway.rpc("my_voice_calls",reportError=false).rows().map(::parse)
    }
    suspend fun start(conversation: Long) {
        check(available){"Voice calling is not available in this release."}
        require(media != null) { "Voice calling requires Android." }
        require(current.value == null) { "End the current call first." }
        SupabaseGateway.function("voice-token",json("check" to true))
        val id = kotlin.uuid.Uuid.random().toString()
        val key = SecureMessaging.crypto?.randomKey() ?: error("Secure key storage unavailable")
        val envelope = SecureMessaging.seal(conversation, "call:$id", key)
        val row = SupabaseGateway.rpc("start_voice_call",json("p_id" to id,"p_conversation" to conversation,"p_envelope" to envelope)).jsonObject
        current.value = parse(row)
    }
    suspend fun accept(call: VoiceCall) {
        require(requestMicrophone()) { "Microphone permission is required to accept a voice call." }
        // Verify/decrypt before accepting: the server and LiveKit never receive the media key.
        val key = SecureMessaging.open(call.conversation,"call:${call.id}",call.envelope,SecureMessaging.devices(call.conversation),call.caller)
        val updated = SupabaseGateway.rpc("answer_voice_call",json("p_id" to call.id,"p_accept" to true)).jsonObject
        current.value = parse(updated)
        join(current.value!!, key, permissionConfirmed=true)
    }
    suspend fun decline(call: VoiceCall) {
        SupabaseGateway.rpc("answer_voice_call",json("p_id" to call.id,"p_accept" to false))
        ringing(false)
    }
    suspend fun join(call: VoiceCall, knownKey: String? = null, permissionConfirmed: Boolean = false) {
        val account = SupabaseGateway.identity.value ?: error("Sign in required")
        require(permissionConfirmed || requestMicrophone()) { "Microphone permission is required for voice calls." }
        val key = knownKey ?: SecureMessaging.open(call.conversation,"call:${call.id}",call.envelope,SecureMessaging.devices(call.conversation),call.caller)
        val credentials = SupabaseGateway.function("voice-token",json("callId" to call.id)).jsonObject
        require(SupabaseGateway.identity.value==account && foreground.value) { "Account changed or app left the foreground. Reopen the call." }
        media?.connect(credentials.string("url"),credentials.string("token"),key) ?: error("Voice calling requires Android")
    }
    suspend fun end(call: VoiceCall) {
        media?.disconnect()
        SupabaseGateway.rpc("end_voice_call",json("p_id" to call.id))
        current.value = null
        // Closing the room revokes other participants as well as this local connection.
        SupabaseGateway.function("voice-token",json("callId" to call.id,"end" to true))
    }
}
