package com.homeapp

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.view.WindowManager
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.homeapp.features.payments.security.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

/** Device-only screen lock. No payment credentials or plaintext PINs are persisted. */
class AndroidPaymentSecurity(private val activity: FragmentActivity): DevicePaymentSecurity {
    private val prefs=activity.getSharedPreferences("payment-lock-v1",Context.MODE_PRIVATE)
    private val mutex=Mutex()
    private val random=SecureRandom()
    private var prompt: BiometricPrompt?=null
    private var secureWindows=0
    private val keys get()=KeyStore.getInstance("AndroidKeyStore").apply {load(null)}
    private fun id(owner: String)=MessageDigest.getInstance("SHA-256").digest(owner.toByteArray()).joinToString(""){"%02x".format(it)}
    private fun alias(owner: String,biometric: Boolean=false)="hive.payments."+id(owner)+if(biometric)".biometric" else ".record"
    private fun encode(bytes: ByteArray)=Base64.encodeToString(bytes,Base64.NO_WRAP)
    private fun decode(value: String)=Base64.decode(value,Base64.NO_WRAP)
    private fun createKey(owner: String,biometric: Boolean): SecretKey {
        val builder=KeyGenParameterSpec.Builder(alias(owner,biometric),KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256)
        if(biometric) {
            builder.setUserAuthenticationRequired(true).setInvalidatedByBiometricEnrollment(true)
            if(Build.VERSION.SDK_INT>=30)builder.setUserAuthenticationParameters(0,KeyProperties.AUTH_BIOMETRIC_STRONG)
            else @Suppress("DEPRECATION") builder.setUserAuthenticationValidityDurationSeconds(-1)
        }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply {init(builder.build())}.generateKey()
    }
    private fun key(owner: String,biometric: Boolean=false)=keys.getKey(alias(owner,biometric),null) as? SecretKey
    private fun load(owner: String): JSONObject? {
        val value=prefs.getString(id(owner),null)
        if(value==null) {
            check(!keys.containsAlias(alias(owner))) {"Payment lock needs recovery. Verify your account password to reset it."}
            return null
        }
        try {
            val parts=value.split(".");check(parts.size==2)
            val cipher=Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE,key(owner)?:error("Missing lock key"),GCMParameterSpec(128,decode(parts[0])))
            val plain=cipher.doFinal(decode(parts[1]))
            return try {JSONObject(String(plain,Charsets.UTF_8))}finally {plain.fill(0)}
        }catch(e: Exception) {throw IllegalStateException("Payment lock needs recovery. Verify your account password to reset it.")}
    }
    private fun save(owner: String,record: JSONObject) {
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,key(owner)?:createKey(owner,false))
        val plain=record.toString().toByteArray(Charsets.UTF_8)
        val value=try {encode(cipher.iv)+"."+encode(cipher.doFinal(plain))}finally {plain.fill(0)}
        check(prefs.edit().putString(id(owner),value).commit()) {"Could not save the payment lock. Try again."}
    }
    private fun available()=activity.packageManager.hasSystemFeature("android.hardware.fingerprint")&&
        BiometricManager.from(activity).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)==BiometricManager.BIOMETRIC_SUCCESS
    override suspend fun status(owner: String)=withContext(Dispatchers.IO) {mutex.withLock {
        try {
            val record=load(owner)
            val length=record?.optInt("pinLength",6)?:4
            check(length==4||length==6)
            PaymentLockStatus(record!=null,available(),record?.has("biometricData")==true,pinLength=length)
        }catch(_: Exception){PaymentLockStatus(true,available(),false,recoveryRequired=true)}
    }}
    private fun derive(pin: String,salt: ByteArray,algorithm: String,iterations: Int): ByteArray {
        require(validPaymentPin(pin)||validPaymentPin(pin,6)) {"Enter your payment PIN"}
        require((algorithm=="PBKDF2WithHmacSHA256"&&iterations==600000)||(algorithm=="PBKDF2WithHmacSHA1"&&iterations==1300000))
        val chars=pin.toCharArray();val spec=PBEKeySpec(chars,salt,iterations,256)
        return try {SecretKeyFactory.getInstance(algorithm).generateSecret(spec).encoded}finally {chars.fill('\u0000');spec.clearPassword()}
    }
    private fun newRecord(pin: String): JSONObject {
        require(validPaymentPin(pin)) {"Choose a four-digit PIN"}
        val salt=ByteArray(32).also(random::nextBytes)
        val algorithm=if(Build.VERSION.SDK_INT>=26)"PBKDF2WithHmacSHA256" else "PBKDF2WithHmacSHA1"
        val iterations=if(Build.VERSION.SDK_INT>=26)600000 else 1300000
        val hash=derive(pin,salt,algorithm,iterations)
        return try {JSONObject().put("pinLength",4).put("salt",encode(salt)).put("hash",encode(hash)).put("algorithm",algorithm).put("iterations",iterations).put("failures",0)}
        finally {salt.fill(0);hash.fill(0)}
    }
    private fun bootCount()=Settings.Global.getInt(activity.contentResolver,Settings.Global.BOOT_COUNT,-1)
    private fun remaining(record: JSONObject): Long {
        val ms=if(record.optInt("boot",-2)==bootCount()&&bootCount()>=0)
            record.optLong("elapsedUntil")-SystemClock.elapsedRealtime()
        else record.optLong("wallUntil")-System.currentTimeMillis()
        return ((ms+999)/1000).coerceAtLeast(0)
    }
    private fun checkPin(owner: String,pin: String): JSONObject {
        val record=load(owner)?:error("Set your payment PIN first")
        require(validPaymentPin(pin,record.optInt("pinLength",6))) {"Enter your current payment PIN"}
        val wait=remaining(record)
        check(wait==0L) {"Too many attempts. Try again in "+wait+" seconds."}
        val failures=(record.optInt("failures")+1).coerceAtMost(1000)
        val delay=paymentPinDelaySeconds(failures)*1000
        record.put("failures",failures).put("boot",bootCount()).put("wallUntil",System.currentTimeMillis()+delay).put("elapsedUntil",SystemClock.elapsedRealtime()+delay)
        // Persist before checking so interrupting or restarting cannot erase a failed attempt.
        save(owner,record)
        val hash=derive(pin,decode(record.getString("salt")),record.getString("algorithm"),record.getInt("iterations"))
        val expected=decode(record.getString("hash"))
        val matches=try{MessageDigest.isEqual(hash,expected)}finally{hash.fill(0);expected.fill(0)}
        check(matches) {if(delay>0)"Incorrect PIN. Try again in "+delay/1000+" seconds." else "Incorrect PIN. Try again."}
        record.put("failures",0).put("wallUntil",0).put("elapsedUntil",0);save(owner,record)
        return record
    }
    override suspend fun createPin(owner: String,pin: String)=withContext(Dispatchers.IO) {mutex.withLock {
        check(load(owner)==null) {"A PIN is already set. Unlock Payments to change it."}
        save(owner,newRecord(pin))
    }}
    override suspend fun verifyPin(owner: String,pin: String)=withContext(Dispatchers.IO) {mutex.withLock {checkPin(owner,pin);Unit}}
    override suspend fun changePin(owner: String,oldPin: String,newPin: String)=withContext(Dispatchers.IO) {mutex.withLock {
        require(validPaymentPin(newPin)) {"Choose a four-digit PIN"}
        val before=PaymentSecurity.access.state.value
        check(before.owner==owner&&before.foreground) {"Open payment security first"}
        val previous=load(owner)?:error("Set your payment PIN first")
        // Existing six-digit records can be migrated at the locked gate, but only with the old PIN.
        check(previous.optInt("pinLength",6)==6||PaymentSecurity.access.unlocked(owner)) {"Unlock Payments first"}
        checkPin(owner,oldPin)
        val record=newRecord(newPin)
        val after=PaymentSecurity.access.state.value
        check(after.owner==owner&&after.foreground&&after.generation==before.generation) {"Payments locked. Unlock and try again."}
        listOf("biometricData","biometricIv","biometricProof").forEach {field->if(previous.has(field))record.put(field,previous.getString(field))}
        save(owner,record)
    }}
    private suspend fun authenticate(cipher: Cipher,enrolling: Boolean): Cipher=withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            check(prompt==null) {"Finish the current fingerprint prompt first"}
            val created=BiometricPrompt(activity,ContextCompat.getMainExecutor(activity),object: BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationError(code: Int,message: CharSequence) {
                    prompt=null
                    if(continuation.isActive)continuation.resumeWith(Result.failure(IllegalStateException(
                        if(code==BiometricPrompt.ERROR_NEGATIVE_BUTTON||code==BiometricPrompt.ERROR_USER_CANCELED||code==BiometricPrompt.ERROR_CANCELED)
                            "Fingerprint cancelled. You can use your PIN."
                        else "Fingerprint is unavailable. Use your PIN and check Android biometric settings."
                    )))
                }
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    prompt=null
                    if(continuation.isActive)continuation.resumeWith(result.cryptoObject?.cipher?.let {Result.success(it)}
                        ?:Result.failure(IllegalStateException("Fingerprint verification failed. Use your PIN.")))
                }
            })
            prompt=created
            continuation.invokeOnCancellation { activity.runOnUiThread {if(prompt===created){prompt=null;created.cancelAuthentication()}} }
            try {
                created.authenticate(BiometricPrompt.PromptInfo.Builder().setTitle(if(enrolling)"Enable fingerprint for Payments" else "Unlock Hive Payments")
                    .setSubtitle("Use an enrolled fingerprint or a supported strong biometric")
                    .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                    .setNegativeButtonText("Use PIN").build(),BiometricPrompt.CryptoObject(cipher))
            }catch(e: Exception){prompt=null;if(continuation.isActive)continuation.resumeWith(Result.failure(IllegalStateException("Fingerprint is unavailable. Use your PIN.")))}
        }
    }
    override suspend fun enableBiometric(owner: String) {
        check(PaymentSecurity.access.unlocked(owner)) {"Unlock Payments first"}
        check(available()) {"Set up a fingerprint in Android settings first"}
        val ticket=PaymentSecurity.access.ticket(owner)
        val cipher=withContext(Dispatchers.IO) {mutex.withLock {
            check(load(owner)!=null);keys.deleteEntry(alias(owner,true))
            Cipher.getInstance("AES/GCM/NoPadding").apply{init(Cipher.ENCRYPT_MODE,createKey(owner,true))}
        }}
        val authenticated=authenticate(cipher,true)
        withContext(Dispatchers.IO) {mutex.withLock {
            check(PaymentSecurity.access.unlocked(owner)&&PaymentSecurity.access.state.value.generation==ticket.generation) {"Payments locked. Unlock and try again."}
            val challenge=ByteArray(32).also(random::nextBytes)
            try {
                val record=load(owner)?:error("Set your PIN first")
                record.put("biometricData",encode(authenticated.doFinal(challenge))).put("biometricIv",encode(authenticated.iv)).put("biometricProof",encode(challenge))
                save(owner,record)
            }finally {challenge.fill(0)}
        }}
    }
    override suspend fun verifyBiometric(owner: String) {
        check(available()) {"Fingerprint is unavailable. Use your PIN."}
        val record=withContext(Dispatchers.IO){mutex.withLock{load(owner)?:error("Set your payment PIN first")}}
        check(record.has("biometricData")) {"Enable fingerprint after unlocking with your PIN"}
        val cipher=try {Cipher.getInstance("AES/GCM/NoPadding").apply {init(Cipher.DECRYPT_MODE,key(owner,true)?:error("Missing biometric key"),GCMParameterSpec(128,decode(record.getString("biometricIv"))))}}
            catch(_: Exception){throw IllegalStateException("Fingerprint settings changed. Unlock with your PIN, then enable fingerprint again.")}
        val authenticated=authenticate(cipher,false)
        val plain=authenticated.doFinal(decode(record.getString("biometricData")))
        val expected=decode(record.getString("biometricProof"))
        try {check(MessageDigest.isEqual(plain,expected)) {"Fingerprint verification failed. Use your PIN."}}
        finally {plain.fill(0);expected.fill(0)}
    }
    override suspend fun disableBiometric(owner: String)=withContext(Dispatchers.IO) {mutex.withLock {
        check(PaymentSecurity.access.unlocked(owner)) {"Unlock Payments first"}
        val record=load(owner)?:error("Set your PIN first")
        record.remove("biometricData");record.remove("biometricIv");record.remove("biometricProof")
        save(owner,record);keys.deleteEntry(alias(owner,true))
    }}
    override suspend fun resetAfterAccountVerification(owner: String)=withContext(Dispatchers.IO) {mutex.withLock {
        check(prefs.edit().remove(id(owner)).commit()) {"Could not reset the payment lock"}
        keys.deleteEntry(alias(owner));keys.deleteEntry(alias(owner,true))
        PaymentSecurity.access.lock()
    }}
    override fun secureWindow(enabled: Boolean) {
        secureWindows=(secureWindows+if(enabled)1 else -1).coerceAtLeast(0)
        if(secureWindows>0)activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
    override fun cancelPrompt() {prompt?.cancelAuthentication();prompt=null}
}
