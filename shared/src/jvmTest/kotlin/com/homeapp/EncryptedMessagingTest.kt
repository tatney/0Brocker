package com.homeapp

import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.KeysetHandle
import com.homeapp.features.chat.*
import kotlinx.serialization.json.*
import kotlin.test.*

class EncryptedMessagingTest {
    private fun engine(): TinkDeviceCrypto {
        val keys=mutableMapOf<String,KeysetHandle>();val trust=mutableMapOf<String,String>()
        return TinkDeviceCrypto({user,kind,template->keys.getOrPut("$user:$kind") {KeysetHandle.generateNew(KeyTemplates.get(template))}},trust::get) {k,v->trust[k]=v}
    }
    private fun device(engine: DeviceCrypto,user: String) = engine.device(user).let {ChatDevice(user,it.id,it.publicKey,true)}

    @Test fun recipientsCanDecryptButServerAndOtherDevicesCannot() {
        val a=engine();val b=engine();val outsider=engine()
        val devices=listOf(device(a,"alice"),device(b,"bob"))
        val message=a.seal("alice",42,"message","Private words never stored on server",devices)
        assertFalse(message.contains("Private words"))
        assertEquals("Private words never stored on server",b.open("bob",42,"message",message,devices))
        assertEquals("Private words never stored on server",a.open("alice",42,"message",message,devices))
        assertFails {outsider.open("bob",42,"message",message,devices)}
    }
    @Test fun signaturesBindRecipientBundleAndPreventSenderImpersonation() {
        val a=engine();val b=engine();val devices=listOf(device(a,"alice"),device(b,"bob"))
        val message=a.seal("alice",42,"message","secret",devices)
        val outer=Json.parseToJsonElement(message).jsonObject
        val payload=Json.parseToJsonElement(outer.getValue("payload").jsonPrimitive.content).jsonObject
        val tampered=JsonObject(outer+("payload" to JsonPrimitive(JsonObject(payload+("nonce" to JsonPrimitive("modified"))).toString()))).toString()
        assertFails {b.open("bob",42,"message",tampered,devices)}
        assertFails {b.open("bob",43,"message",message,devices)}
        assertFails {b.open("bob",42,"call:other",message,devices)}
        assertFails {b.open("bob",42,"message",message,devices.map {if(it.userId=="alice")device(engine(),"alice") else it})}
    }
    @Test fun mediaKeysAreDeliveredOnlyAsAuthenticatedCiphertext() {
        val a=engine();val b=engine();val devices=listOf(device(a,"alice"),device(b,"bob"))
        val key=a.randomKey()
        assertNotEquals(key,a.randomKey())
        val envelope=a.seal("alice",42,"call:123",key,devices)
        assertFalse(envelope.contains(key))
        assertEquals(key,b.open("bob",42,"call:123",envelope,devices))
        assertFails {b.open("bob",42,"message",envelope,devices)}
    }
    @Test fun enrollmentRevocationOrReplacementRequiresVerificationAgain() {
        val a=engine();val b=engine();val devices=listOf(device(a,"alice"),device(b,"bob"))
        assertFalse(a.isTrusted("alice",42,devices))
        a.trust("alice",42,devices)
        assertTrue(a.isTrusted("alice",42,devices.reversed()))
        assertFalse(a.isTrusted("alice",43,devices))
        assertFalse(a.isTrusted("other",42,devices))
        assertFalse(a.isTrusted("alice",42,devices+device(engine(),"bob")))
        assertFalse(a.isTrusted("alice",42,devices.map {if(it.userId=="bob")it.copy(active=false) else it}))
        assertFails {a.trust("alice",42,devices.map {it.copy(id="fake")})}
    }
}
