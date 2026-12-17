package com.homeapp

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.security.MessageDigest
import java.util.UUID
import android.util.Base64
import com.homeapp.features.payments.security.PaymentSecurity
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import org.json.JSONObject

@RunWith(AndroidJUnit4::class)
class PaymentSecurityDeviceTest {
    @Test fun encryptedPinPersistsAndLockoutSurvivesRecreation() {
        val owner="payment-security-test-"+UUID.randomUUID()
        val other="payment-security-test-"+UUID.randomUUID()
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var security: AndroidPaymentSecurity
            scenario.onActivity { security=AndroidPaymentSecurity(it) }
            try {runBlocking {
                assertFalse(security.status(owner).configured)
                security.createPin(owner,"0738")
                assertTrue(security.status(owner).configured)
                security.verifyPin(owner,"0738")
                val id=MessageDigest.getInstance("SHA-256").digest(owner.toByteArray()).joinToString(""){"%02x".format(it)}
                val stored=context.getSharedPreferences("payment-lock-v1",0).getString(id,null)!!
                assertFalse(stored.contains("0738"));assertFalse(stored.contains("hash"))
                scenario.onActivity { security=AndroidPaymentSecurity(it) }
                security.verifyPin(owner,"0738")
                assertFalse(security.status(other).configured)
                repeat(5) {
                    val failure=runCatching {security.verifyPin(owner,"1122")}.exceptionOrNull()
                    assertNotNull(failure);assertTrue(failure!!.message!!.contains("Incorrect PIN"))
                }
                scenario.onActivity { security=AndroidPaymentSecurity(it) }
                val blocked=runCatching {security.verifyPin(owner,"0738")}.exceptionOrNull()
                assertTrue(blocked!!.message!!.contains("Too many attempts"))
                // Corrupt data must demand recovery rather than allowing a new PIN.
                context.getSharedPreferences("payment-lock-v1",0).edit().putString(id,"corrupt").commit()
                assertTrue(security.status(owner).recoveryRequired)
                assertNotNull(runCatching {security.createPin(owner,"4455")}.exceptionOrNull())
            }}finally{runBlocking{security.resetAfterAccountVerification(owner);security.resetAfterAccountVerification(other)}}
        }
    }
    @Test fun oldPinRequiredForLegacyMigrationAndSubsequentChange() {
        val owner="payment-security-test-"+UUID.randomUUID()
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var security: AndroidPaymentSecurity
            scenario.onActivity {security=AndroidPaymentSecurity(it)}
            try {runBlocking {
                security.createPin(owner,"0738")
                // Reproduce the encrypted build-48 record, which had no pinLength field.
                val id=MessageDigest.getInstance("SHA-256").digest(owner.toByteArray()).joinToString(""){"%02x".format(it)}
                val prefs=context.getSharedPreferences("payment-lock-v1",0)
                val key=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}.getKey("hive.payments.$id.record",null) as SecretKey
                val parts=prefs.getString(id,null)!!.split(".")
                val decrypt=Cipher.getInstance("AES/GCM/NoPadding").apply{init(Cipher.DECRYPT_MODE,key,GCMParameterSpec(128,Base64.decode(parts[0],Base64.NO_WRAP)))}
                val record=JSONObject(String(decrypt.doFinal(Base64.decode(parts[1],Base64.NO_WRAP))))
                val hash=SecretKeyFactory.getInstance(record.getString("algorithm")).generateSecret(PBEKeySpec("073821".toCharArray(),Base64.decode(record.getString("salt"),Base64.NO_WRAP),record.getInt("iterations"),256)).encoded
                record.put("hash",Base64.encodeToString(hash,Base64.NO_WRAP));record.remove("pinLength")
                val encrypt=Cipher.getInstance("AES/GCM/NoPadding").apply{init(Cipher.ENCRYPT_MODE,key)}
                prefs.edit().putString(id,Base64.encodeToString(encrypt.iv,Base64.NO_WRAP)+"."+Base64.encodeToString(encrypt.doFinal(record.toString().toByteArray()),Base64.NO_WRAP)).commit()
                assertEquals(6,security.status(owner).pinLength)
                PaymentSecurity.access.foreground(true);PaymentSecurity.access.bind(owner)
                assertNotNull(runCatching {security.changePin(owner,"112233","2468")}.exceptionOrNull())
                assertEquals(6,security.status(owner).pinLength)
                security.changePin(owner,"073821","2468")
                assertEquals(4,security.status(owner).pinLength)
                security.verifyPin(owner,"2468")
                assertNotNull(runCatching {security.verifyPin(owner,"073821")}.exceptionOrNull())
                PaymentSecurity.access.grant(PaymentSecurity.access.ticket(owner))
                assertNotNull(runCatching {security.changePin(owner,"1111","8642")}.exceptionOrNull())
                security.verifyPin(owner,"2468")
                security.changePin(owner,"2468","8642")
                assertNotNull(runCatching {security.verifyPin(owner,"2468")}.exceptionOrNull())
                security.verifyPin(owner,"8642")
            }}finally{runBlocking{security.resetAfterAccountVerification(owner)}}
        }
    }
}
