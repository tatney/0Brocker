package com.homeapp

import android.content.Context
import android.media.AudioManager
import com.homeapp.features.chat.*
import io.livekit.android.LiveKit
import io.livekit.android.RoomOptions
import io.livekit.android.e2ee.E2EEOptions
import io.livekit.android.e2ee.BaseKeyProvider
import io.livekit.android.room.Room
import kotlinx.coroutines.flow.MutableStateFlow

class AndroidVoiceMedia(private val context: Context): VoiceMedia {
    override val state = MutableStateFlow(CallMediaState())
    private var room: Room? = null
    override suspend fun connect(url: String, token: String, key: String) {
        require(url.startsWith("wss://") && key.length >= 40) { "Secure call configuration required" }
        require(VoiceCalls.foreground.value) { "Keep the app open during calls." }
        disconnect()
        state.value = CallMediaState("Connecting")
        LiveKit.loggingLevel=io.livekit.android.util.LoggingLevel.OFF
        LiveKit.enableWebRTCLogging=false
        val keys=BaseKeyProvider(enableSharedKey=true,discardFrameWhenCryptorNotReady=true)
        require(keys.setSharedKey(key)) { "Call encryption key setup failed" }
        val next = LiveKit.create(context.applicationContext,options=RoomOptions(e2eeOptions=E2EEOptions(keyProvider=keys)))
        room=next
        try {
            next.connect(url,token)
            require(VoiceCalls.foreground.value) { "Call paused while the app is in the background." }
            next.localParticipant.setMicrophoneEnabled(true)
            state.value=CallMediaState("Connected · end-to-end encrypted")
        } catch (e: Exception) { disconnect(); throw e }
    }
    override suspend fun mute() {
        val next = !state.value.muted
        room?.localParticipant?.setMicrophoneEnabled(!next)
        state.value=state.value.copy(muted=next)
    }
    @Suppress("DEPRECATION")
    override fun speaker() {
        val next = !state.value.speaker
        val audio=context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if(android.os.Build.VERSION.SDK_INT>=31) {
            val type=if(next) android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER else android.media.AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
            audio.availableCommunicationDevices.firstOrNull {it.type==type}?.let { audio.setCommunicationDevice(it) }
        } else audio.isSpeakerphoneOn=next
        state.value=state.value.copy(speaker=next)
    }
    override fun disconnect() {
        room?.disconnect();room?.release();room=null
        state.value=CallMediaState()
    }
}
