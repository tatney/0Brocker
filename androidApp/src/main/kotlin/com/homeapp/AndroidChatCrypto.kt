package com.homeapp

import android.content.Context
import com.google.crypto.tink.*
import com.homeapp.features.chat.TinkDeviceCrypto
import java.io.ByteArrayOutputStream
import java.util.Base64

fun androidChatCrypto(context: Context): TinkDeviceCrypto {
    val prefs = context.getSharedPreferences("chat-device-trust-v1", Context.MODE_PRIVATE)
    return TinkDeviceCrypto(load = { user, kind, template -> synchronized(prefs) {
        val store = SecureCloudSession(context,"chat-key-$user-$kind","homeapp-chat-$user-$kind-v1")
        val present = context.getSharedPreferences("chat-key-$user-$kind", Context.MODE_PRIVATE).contains("data")
        val saved = store.load()
        check(!present || saved != null) { "Device key cannot be unlocked. Do not reset it; use the original device or revoke this device from another signed-in device." }
        if (saved != null) CleartextKeysetHandle.read(BinaryKeysetReader.withBytes(Base64.getDecoder().decode(saved)))
        else {
            val handle = KeysetHandle.generateNew(KeyTemplates.get(template))
            val out = ByteArrayOutputStream()
            CleartextKeysetHandle.write(handle,BinaryKeysetWriter.withOutputStream(out))
            store.save(Base64.getEncoder().encodeToString(out.toByteArray()))
            handle
        }
    } }, readTrust = { prefs.getString(it,null) }, writeTrust = { key, value ->
        check(prefs.edit().putString(key,value).commit()) { "Could not save device verification" }
    })
}
