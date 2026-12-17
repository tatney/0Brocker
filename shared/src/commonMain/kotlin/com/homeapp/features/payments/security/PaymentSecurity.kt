package com.homeapp.features.payments.security

import kotlinx.coroutines.flow.MutableStateFlow
import com.homeapp.core.time.currentTimeEpochSeconds

data class PaymentLockStatus(
    val configured: Boolean,
    val biometricAvailable: Boolean = false,
    val biometricEnabled: Boolean = false,
    val recoveryRequired: Boolean = false,
    val pinLength: Int = 4,
)
interface DevicePaymentSecurity {
    suspend fun status(owner: String): PaymentLockStatus
    suspend fun createPin(owner: String, pin: String)
    suspend fun verifyPin(owner: String, pin: String)
    suspend fun changePin(owner: String, oldPin: String, newPin: String)
    suspend fun enableBiometric(owner: String)
    suspend fun verifyBiometric(owner: String)
    suspend fun disableBiometric(owner: String)
    suspend fun resetAfterAccountVerification(owner: String)
    fun secureWindow(enabled: Boolean)
    fun cancelPrompt()
}
data class UnlockTicket(val owner: String, val generation: Long)
data class PaymentAccessState(val owner: String? = null, val generation: Long = 0, val until: Long = 0, val foreground: Boolean = false)

/** In-memory only: process death, account changes, leaving Payments and backgrounding lock access. */
class PaymentAccessController(private val now: () -> Long = ::currentTimeEpochSeconds) {
    val state = MutableStateFlow(PaymentAccessState())
    fun bind(owner: String?) { if(state.value.owner!=owner) state.value=PaymentAccessState(owner,state.value.generation+1,foreground=state.value.foreground) }
    fun ticket(owner: String): UnlockTicket { bind(owner);return UnlockTicket(owner,state.value.generation) }
    fun grant(ticket: UnlockTicket): Boolean {
        val current=state.value
        if(!current.foreground||current.owner!=ticket.owner||current.generation!=ticket.generation)return false
        state.value=current.copy(until=now()+300);return true
    }
    fun unlocked(owner: String?) = owner!=null&&state.value.owner==owner&&state.value.foreground&&state.value.until>now()
    fun lock() { state.value=state.value.copy(until=0,generation=state.value.generation+1) }
    fun foreground(value: Boolean) {
        if(!value) { lock();state.value=state.value.copy(foreground=false) }
        else state.value=state.value.copy(foreground=true)
    }
    fun expire() { if(state.value.until>0&&state.value.until<=now())lock() }
}
object PaymentSecurity {
    var device: DevicePaymentSecurity? = null
    var monotonicSeconds: ()->Long = ::currentTimeEpochSeconds
    val access=PaymentAccessController { monotonicSeconds() }
    val shellPayments=MutableStateFlow(false)
}
fun validPaymentPin(pin: String, length: Int = 4): Boolean = length in setOf(4,6)&&pin.length==length&&pin.all {it in '0'..'9'}

/** One automatic prompt per lock session; cancellation must leave the PIN fallback usable. */
class PaymentBiometricAttempt {
    private var attempted: UnlockTicket? = null
    fun claim(ticket: UnlockTicket, status: PaymentLockStatus, foreground: Boolean, unlocked: Boolean): Boolean {
        if(!foreground||unlocked||!status.configured||status.recoveryRequired||status.pinLength!=4||!status.biometricAvailable||!status.biometricEnabled||attempted==ticket)return false
        attempted=ticket
        return true
    }
    fun usePin(ticket: UnlockTicket) { attempted=ticket }
}
fun paymentViewModelKey(name: String): String = name+":"+PaymentSecurity.access.state.value.owner
fun paymentPinDelaySeconds(failures: Int): Long = if(failures<5)0 else (30L shl ((failures-5)/5).coerceIn(0,6)).coerceAtMost(1800)
fun isPaymentRoute(route: String): Boolean = route=="payments"||route.startsWith("payments/")||route.startsWith("home-services/payment/")||route.startsWith("home-services/payment-success/")
