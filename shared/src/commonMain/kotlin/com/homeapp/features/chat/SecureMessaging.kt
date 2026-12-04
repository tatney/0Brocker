package com.homeapp.features.chat

import com.homeapp.data.cloud.*
import kotlinx.serialization.json.*

data class ChatDevice(val userId: String, val id: String, val publicKey: String, val active: Boolean)
data class LocalChatDevice(val id: String, val publicKey: String)

/** Platforms without a secure implementation fail closed; they never send plaintext. */
interface DeviceCrypto {
    fun device(user: String): LocalChatDevice
    fun seal(user: String, conversation: Long, purpose: String, text: String, devices: List<ChatDevice>): String
    fun open(user: String, conversation: Long, purpose: String, envelope: String, devices: List<ChatDevice>): String
    fun trust(user: String, conversation: Long, devices: List<ChatDevice>)
    fun isTrusted(user: String, conversation: Long, devices: List<ChatDevice>): Boolean
    fun randomKey(): String
}

object SecureMessaging {
    var crypto: DeviceCrypto? = null
    private fun engine() = crypto ?: error("Encrypted chat requires the updated Android app.")
    private fun user() = SupabaseGateway.identity.value ?: error("Sign in required")

    suspend fun devices(conversation: Long): List<ChatDevice> {
        val account = user()
        val local = engine().device(account)
        SupabaseGateway.rpc("register_chat_device", json("p_device" to local.id, "p_public_key" to local.publicKey))
        require(user()==account) { "Account changed. Reopen the conversation." }
        val directory = SupabaseGateway.rpc("conversation_devices", json("p_conversation" to conversation)).rows().map {
            ChatDevice(it.string("user_id"), it.string("device_id"), it.string("public_key"), it.bool("active"))
        }
        require(user()==account) { "Account changed. Reopen the conversation." }
        return directory
    }

    suspend fun trust(conversation: Long, shownDevices: List<ChatDevice>) {
        val latest = devices(conversation)
        require(latest.toSet() == shownDevices.toSet()) { "Devices changed. Review the new fingerprints." }
        engine().trust(user(), conversation, latest)
    }

    suspend fun seal(conversation: Long, purpose: String, text: String): String {
        val directory = devices(conversation)
        require(directory.filter { it.active }.map { it.userId }.distinct().size == 2) { "Both people must open this chat on an updated Android device first." }
        require(engine().isTrusted(user(), conversation, directory)) { "Review and verify device fingerprints in Chat security first." }
        return engine().seal(user(), conversation, purpose, text, directory.filter { it.active })
    }

    fun open(conversation: Long, purpose: String, envelope: String, directory: List<ChatDevice>, expectedSender: String? = null): String {
        if(expectedSender!=null) require(Json.parseToJsonElement(Json.parseToJsonElement(envelope).jsonObject.getValue("payload").jsonPrimitive.content)
            .jsonObject.getValue("sender").jsonPrimitive.content==expectedSender) { "Message sender mismatch" }
        require(engine().isTrusted(user(), conversation, directory)) { "Verify device fingerprints to read encrypted messages." }
        return engine().open(user(), conversation, purpose, envelope, directory)
    }

    suspend fun send(conversation: Long, text: String) {
        require(text.trim().length in 1..2000) { "Messages must contain 1–2,000 characters." }
        val envelope = seal(conversation, "message", text.trim())
        SupabaseGateway.rpc("send_encrypted_message", json("p_conversation" to conversation, "p_envelope" to envelope))
    }
}
