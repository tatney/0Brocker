package com.homeapp.features.chat

import com.google.crypto.tink.*
import com.google.crypto.tink.hybrid.HybridConfig
import com.google.crypto.tink.signature.SignatureConfig
import kotlinx.serialization.json.*
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID

/** Tink HPKE provides confidentiality; Tink signatures authenticate the entire recipient bundle. */
class TinkDeviceCrypto(
    private val load: (String, String, String) -> KeysetHandle,
    private val readTrust: (String) -> String?,
    private val writeTrust: (String, String) -> Unit,
) : DeviceCrypto {
    init { HybridConfig.register(); SignatureConfig.register() }
    private fun encryption(user: String) = load(user,"encryption","DHKEM_X25519_HKDF_SHA256_HKDF_SHA256_AES_256_GCM")
    private fun signing(user: String) = load(user,"signing","ED25519")
    private fun b64(bytes: ByteArray) = Base64.getEncoder().encodeToString(bytes)
    private fun un64(value: String) = Base64.getDecoder().decode(value)
    private fun hash(value: String) = MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }
    private fun publicBytes(handle: KeysetHandle): String {
        val out = ByteArrayOutputStream()
        handle.publicKeysetHandle.writeNoSecret(BinaryKeysetWriter.withOutputStream(out))
        return b64(out.toByteArray())
    }
    private fun publicHandle(device: ChatDevice, kind: String): KeysetHandle {
        require(hash(device.publicKey) == device.id) { "Device fingerprint mismatch" }
        val encoded = Json.parseToJsonElement(device.publicKey).jsonObject.getValue(kind).jsonPrimitive.content
        return KeysetHandle.readNoSecret(BinaryKeysetReader.withBytes(un64(encoded)))
    }
    override fun device(user: String): LocalChatDevice {
        val key = buildJsonObject { put("encryption",publicBytes(encryption(user))); put("signing",publicBytes(signing(user))) }.toString()
        return LocalChatDevice(hash(key),key)
    }
    private fun trustKey(user: String, conversation: Long) = "$user:$conversation"
    private fun digest(devices: List<ChatDevice>) = hash(devices.sortedWith(compareBy<ChatDevice>{it.userId}.thenBy{it.id})
        .joinToString("\n") { "${it.userId}:${it.id}:${it.active}:${hash(it.publicKey)}" })
    override fun trust(user: String, conversation: Long, devices: List<ChatDevice>) {
        require(devices.isNotEmpty())
        devices.forEach { publicHandle(it,"encryption"); publicHandle(it,"signing") }
        writeTrust(trustKey(user,conversation),digest(devices))
    }
    override fun isTrusted(user: String, conversation: Long, devices: List<ChatDevice>) =
        devices.isNotEmpty() && readTrust(trustKey(user,conversation)) == digest(devices)
    private fun context(conversation: Long, purpose: String, sender: String, nonce: String) =
        "0brocker:e2ee:v1:$conversation:$purpose:$sender:$nonce".toByteArray()

    override fun seal(user: String, conversation: Long, purpose: String, text: String, devices: List<ChatDevice>): String {
        require(text.toByteArray().size <= 12000 && devices.size in 2..10)
        val local = device(user)
        require(devices.any {it.userId==user && it.id==local.id})
        val nonce = UUID.randomUUID().toString()
        val ctx = context(conversation,purpose,user,nonce)
        val packets = buildJsonObject { devices.forEach { d ->
            put(d.id,b64(publicHandle(d,"encryption").getPrimitive(HybridEncrypt::class.java).encrypt(text.toByteArray(),ctx)))
        } }
        val payload = buildJsonObject {
            put("v",1);put("conversation",conversation);put("purpose",purpose);put("sender",user)
            put("device",local.id);put("nonce",nonce);put("packets",packets)
        }.toString()
        val signature = signing(user).getPrimitive(PublicKeySign::class.java).sign(payload.toByteArray())
        return buildJsonObject {put("payload",payload);put("signature",b64(signature))}.toString()
    }
    override fun open(user: String, conversation: Long, purpose: String, envelope: String, devices: List<ChatDevice>): String {
        require(envelope.length <= 200000)
        val outer = Json.parseToJsonElement(envelope).jsonObject
        val raw = outer.getValue("payload").jsonPrimitive.content
        val payload = Json.parseToJsonElement(raw).jsonObject
        require(payload.getValue("v").jsonPrimitive.int==1 && payload.getValue("conversation").jsonPrimitive.long==conversation && payload.getValue("purpose").jsonPrimitive.content==purpose)
        val sender = payload.getValue("sender").jsonPrimitive.content
        val senderDevice = devices.single {it.userId==sender && it.id==payload.getValue("device").jsonPrimitive.content}
        publicHandle(senderDevice,"signing").getPrimitive(PublicKeyVerify::class.java)
            .verify(un64(outer.getValue("signature").jsonPrimitive.content),raw.toByteArray())
        val ciphertext = payload.getValue("packets").jsonObject.getValue(device(user).id).jsonPrimitive.content
        return encryption(user).getPrimitive(HybridDecrypt::class.java).decrypt(un64(ciphertext),
            context(conversation,purpose,sender,payload.getValue("nonce").jsonPrimitive.content)).toString(Charsets.UTF_8)
    }
    override fun randomKey(): String = b64(ByteArray(32).also { SecureRandom().nextBytes(it) })
}
