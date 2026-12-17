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
                security.createPin(owner,"073821")
                assertTrue(security.status(owner).configured)
                security.verifyPin(owner,"073821")
                val id=MessageDigest.getInstance("SHA-256").digest(owner.toByteArray()).joinToString(""){"%02x".format(it)}
                val stored=context.getSharedPreferences("payment-lock-v1",0).getString(id,null)!!
                assertFalse(stored.contains("073821"));assertFalse(stored.contains("hash"))
                scenario.onActivity { security=AndroidPaymentSecurity(it) }
                security.verifyPin(owner,"073821")
                assertFalse(security.status(other).configured)
                repeat(5) {
                    val failure=runCatching {security.verifyPin(owner,"112233")}.exceptionOrNull()
                    assertNotNull(failure);assertTrue(failure!!.message!!.contains("Incorrect PIN"))
                }
                scenario.onActivity { security=AndroidPaymentSecurity(it) }
                val blocked=runCatching {security.verifyPin(owner,"073821")}.exceptionOrNull()
                assertTrue(blocked!!.message!!.contains("Too many attempts"))
                // Corrupt data must demand recovery rather than allowing a new PIN.
                context.getSharedPreferences("payment-lock-v1",0).edit().putString(id,"corrupt").commit()
                assertTrue(security.status(owner).recoveryRequired)
                assertNotNull(runCatching {security.createPin(owner,"445566")}.exceptionOrNull())
            }}finally{runBlocking{security.resetAfterAccountVerification(owner);security.resetAfterAccountVerification(other)}}
        }
    }
}
