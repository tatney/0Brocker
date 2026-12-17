package com.homeapp

import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import com.homeapp.core.theme.HiveBrandTheme
import com.homeapp.core.widgets.StitchText
import androidx.compose.runtime.DisposableEffect
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.homeapp.data.AppContainer
import com.homeapp.features.payments.security.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

@RunWith(AndroidJUnit4::class)
class PaymentGateDeviceTest {
    private val instrumentation get()=InstrumentationRegistry.getInstrumentation()
    private fun waitFor(message: String, condition: ()->Boolean) {
        val deadline=System.currentTimeMillis()+10000
        while(System.currentTimeMillis()<deadline) {if(condition())return;Thread.sleep(100)}
        assertTrue(message,condition())
    }
    private fun find(node: AccessibilityNodeInfo?, predicate: (AccessibilityNodeInfo)->Boolean): AccessibilityNodeInfo? {
        if(node==null)return null
        if(predicate(node))return node
        for(i in 0 until node.childCount)find(node.getChild(i),predicate)?.let{return it}
        return null
    }
    @Test fun automaticFingerprintCancellationKeepsBalanceHiddenAndAllowsPin() {
        // Fake biometric transport tests the UI contract; real Keystore storage has separate tests.
        check(instrumentation.targetContext.packageName.endsWith(".preview"))
        val attempts=AtomicInteger();val visible=AtomicBoolean()
        ActivityScenario.launch(MainActivity::class.java).use {scenario ->
            runBlocking {AppContainer.authRepository.signIn("arjun@homeapp.in","password123").getOrThrow()}
            val original=requireNotNull(PaymentSecurity.device)
            val fake=object: DevicePaymentSecurity by original {
                override suspend fun status(owner: String)=PaymentLockStatus(true,true,true)
                override suspend fun verifyBiometric(owner: String) {attempts.incrementAndGet();error("Use PIN")}
                override suspend fun verifyPin(owner: String,pin: String) {check(pin=="2468") {"Incorrect PIN"}}
            }
            try {
                scenario.onActivity {activity ->
                    PaymentSecurity.device=fake;PaymentSecurity.access.lock()
                    activity.setContent {HiveBrandTheme {
                        PaymentAccessGate(onCancel={},destination="wallet") {
                            DisposableEffect(Unit){visible.set(true);onDispose{visible.set(false)}}
                            StitchText("Protected balance content")
                        }
                    }}
                }
                waitFor("Fingerprint must open automatically"){attempts.get()==1}
                Thread.sleep(500)
                assertEquals(1,attempts.get());assertFalse(visible.get())
                var field: AccessibilityNodeInfo?=null
                waitFor("Use PIN must expose the PIN input after cancellation") {
                    field=find(instrumentation.uiAutomation.rootInActiveWindow){it.className=="android.widget.EditText"};field!=null
                }
                assertTrue(field!!.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,Bundle().apply {
                    putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,"2468")
                }))
                var button: AccessibilityNodeInfo?=null
                waitFor("PIN unlock must become available") {
                    button=find(instrumentation.uiAutomation.rootInActiveWindow){it.text?.toString()=="Unlock wallet"&&it.parent?.isClickable==true}
                    button?.parent?.isEnabled==true
                }
                assertTrue(button!!.parent.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                waitFor("Correct PIN should reveal protected content"){visible.get()}
                scenario.onActivity {PaymentSecurity.access.foreground(false)}
                waitFor("Backgrounding must hide the balance again"){!visible.get()}
                scenario.onActivity {PaymentSecurity.access.foreground(true)}
                waitFor("Returning must automatically prompt again"){attempts.get()==2}
                assertFalse(visible.get())
            }finally {
                scenario.onActivity {PaymentSecurity.device=original;PaymentSecurity.access.lock()}
            }
        }
    }
}
