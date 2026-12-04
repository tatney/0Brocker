package com.homeapp

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.homeapp.features.chat.ChatDevice
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.security.KeyStore
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DeviceEncryptionTest {
    @Test fun keystoreProtectedKeysSurviveEngineRecreationAndDecryptOnlyForTheirDevice() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val users=listOf("crypto-test-"+UUID.randomUUID(),"crypto-test-"+UUID.randomUUID())
        try {
            val first=androidChatCrypto(context)
            val a=first.device(users[0]);val b=first.device(users[1])
            val devices=listOf(ChatDevice(users[0],a.id,a.publicKey,true),ChatDevice(users[1],b.id,b.publicKey,true))
            val ciphertext=first.seal(users[0],99,"message","Only these devices can read this",devices)
            assertFalse(ciphertext.contains("Only these devices"))
            val recreated=androidChatCrypto(context)
            assertEquals(a,recreated.device(users[0]))
            assertEquals(b,recreated.device(users[1]))
            assertEquals("Only these devices can read this",recreated.open(users[1],99,"message",ciphertext,devices))
            val keyStore=KeyStore.getInstance("AndroidKeyStore").apply {load(null)}
            for(user in users)for(kind in listOf("encryption","signing")) {
                assertTrue(keyStore.containsAlias("homeapp-chat-$user-$kind-v1"))
                assertTrue(context.getSharedPreferences("chat-key-$user-$kind",0).contains("iv"))
            }
        } finally {
            val keyStore=KeyStore.getInstance("AndroidKeyStore").apply {load(null)}
            for(user in users)for(kind in listOf("encryption","signing")) {
                context.getSharedPreferences("chat-key-$user-$kind",0).edit().clear().commit()
                keyStore.deleteEntry("homeapp-chat-$user-$kind-v1")
            }
        }
    }
}
