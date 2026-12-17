package com.homeapp
import com.homeapp.features.payments.security.*
import com.homeapp.navigation.Routes
import kotlin.test.*

class PaymentSecurityTest {
    @Test fun lockRevokesInflightPinAndBiometricCallbacks() {
        var time=100L;val gate=PaymentAccessController{time}
        gate.foreground(true);val pending=gate.ticket("alice")
        gate.foreground(false);gate.foreground(true)
        assertFalse(gate.grant(pending));assertFalse(gate.unlocked("alice"))
        val current=gate.ticket("alice");assertTrue(gate.grant(current));assertTrue(gate.unlocked("alice"))
        gate.lock();assertFalse(gate.grant(current))
    }
    @Test fun accountSwitchAndProcessRecreationNeverReuseUnlock() {
        val gate=PaymentAccessController{100}
        gate.foreground(true);val alice=gate.ticket("alice");gate.grant(alice)
        gate.bind("bob");assertFalse(gate.unlocked("alice"));assertFalse(gate.unlocked("bob"));assertFalse(gate.grant(alice))
        gate.bind(null);assertFalse(gate.unlocked(null))
        val restarted=PaymentAccessController{100};restarted.foreground(true);restarted.bind("alice")
        assertFalse(restarted.unlocked("alice"))
    }
    @Test fun sessionExpiresAtFiveMinutesEvenWhileScreenIsOpen() {
        var time=100L;val gate=PaymentAccessController{time}
        gate.foreground(true);gate.grant(gate.ticket("alice"))
        time=399;assertTrue(gate.unlocked("alice"))
        time=400;assertFalse(gate.unlocked("alice"));val old=gate.state.value.generation
        gate.expire();assertTrue(gate.state.value.generation>old)
    }
    @Test fun pinValidationAndEscalatingRetryDelay() {
        assertTrue(validPaymentPin("001234"))
        for(pin in listOf("12345","1234567","12 456","１２３４５６","abcdef",""))assertFalse(validPaymentPin(pin))
        assertEquals(0,paymentPinDelaySeconds(4));assertEquals(30,paymentPinDelaySeconds(5))
        assertEquals(60,paymentPinDelaySeconds(10));assertEquals(1800,paymentPinDelaySeconds(999))
    }
    @Test fun sensitiveRoutesIncludeHistoryAndServicePaymentDeepLinks() {
        for(route in listOf(Routes.PAYMENTS_HUB,Routes.ADD_MONEY,Routes.WITHDRAW,Routes.PAY_PROVIDER,Routes.RENT_PAYMENT,
            Routes.SEND_MONEY,Routes.TRANSACTIONS,Routes.SERVICE_PAYMENT,Routes.PAYMENT_SUCCESS,Routes.servicePayment(17)))
            assertTrue(isPaymentRoute(route),route)
        for(route in listOf(Routes.MAIN,Routes.PROPERTY_MAP,Routes.AUTH,Routes.MY_BOOKINGS))assertFalse(isPaymentRoute(route),route)
    }
}
