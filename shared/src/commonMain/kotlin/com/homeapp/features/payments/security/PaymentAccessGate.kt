package com.homeapp.features.payments.security

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.homeapp.data.AppContainer
import com.homeapp.data.cloud.CloudRuntime
import com.homeapp.data.cloud.SupabaseGateway
import com.homeapp.data.model.AuthState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

fun paymentOwner(auth: AuthState, cloudId: String?): String? =
    (auth as? AuthState.SignedIn)?.let { if(CloudRuntime.enabled)cloudId?.let{"live:$it"} else "preview:${it.user.id}" }

@Composable
private fun PinField(label: String,value: String,onValueChange: (String)->Unit,enabled: Boolean=true) {
    OutlinedTextField(value=value,onValueChange={if(it.length<=6&&it.all {c->c in '0'..'9'})onValueChange(it)},
        label={Text(label)},singleLine=true,enabled=enabled,modifier=Modifier.fillMaxWidth(),
        visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.NumberPassword))
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PaymentAccessGate(onCancel: ()->Unit, content: @Composable ()->Unit) {
    val auth by remember {AppContainer.authRepository.observeSession()}.collectAsState(AuthState.SignedOut)
    val cloudId by SupabaseGateway.identity.collectAsState()
    val owner=paymentOwner(auth,cloudId)
    val access by PaymentSecurity.access.state.collectAsState()
    val device=PaymentSecurity.device
    var status by remember(owner,device) {mutableStateOf<PaymentLockStatus?>(null)}
    var error by remember(owner) {mutableStateOf<String?>(null)}
    var pin by remember(owner) {mutableStateOf("")}
    var confirmation by remember(owner) {mutableStateOf("")}
    var password by remember(owner) {mutableStateOf("")}
    var recovering by remember(owner) {mutableStateOf(false)}
    var busy by remember(owner) {mutableStateOf(false)}
    var reload by remember {mutableStateOf(0)}
    var biometricOffer by remember(owner) {mutableStateOf(false)}
    val scope=rememberCoroutineScope()
    val unlocked=PaymentSecurity.access.unlocked(owner)
    DisposableEffect(device) {
        device?.secureWindow(true)
        onDispose {device?.cancelPrompt();device?.secureWindow(false)}
    }
    LaunchedEffect(owner,device,reload,access.generation) {
        pin="";confirmation="";password=""
        if(owner!=null&&device!=null) {
            PaymentSecurity.access.bind(owner)
            try {status=device.status(owner)}
            catch(e: CancellationException){throw e}
            catch(_: Exception){error="Payment security is unavailable. Close and try again."}
        }
    }
    LaunchedEffect(access.until) {
        while(access.until>0) {delay(1000);PaymentSecurity.access.expire()}
    }
    BackHandler(enabled=!unlocked,onBack=onCancel)
    fun runUnlock(biometric: Boolean=false) {
        val account=owner?:return;val security=device?:return;val ticket=PaymentSecurity.access.ticket(account)
        val entered=pin
        if(!biometric&&status?.configured!=true&&entered!=confirmation){error="The PINs do not match.";return}
        scope.launch {
            busy=true;error=null;pin="";confirmation=""
            try {
                val creating=status?.configured==false
                if(biometric)security.verifyBiometric(account)
                else if(creating)security.createPin(account,entered)
                else security.verifyPin(account,entered)
                if(PaymentSecurity.access.grant(ticket)&&creating)biometricOffer=status?.biometricAvailable==true
                reload++
            }catch(e: CancellationException){throw e}
            catch(e: Exception){error=e.message?:"Unable to unlock Payments."}
            finally{busy=false}
        }
    }
    if(unlocked) {
        key(owner) { content() }
        if(biometricOffer) AlertDialog(
            onDismissRequest={if(!busy)biometricOffer=false},
            title={Text("Use fingerprint next time?")},
            text={Column {Text("Your PIN is ready. You can also use an enrolled fingerprint or a supported strong biometric on this device.");error?.let{Text(it)}}},
            confirmButton={TextButton(enabled=!busy,onClick={
                scope.launch {busy=true;error=null;try {device?.enableBiometric(requireNotNull(owner));biometricOffer=false}
                    catch(e: CancellationException){throw e}
                    catch(e: Exception){error=e.message}
                    finally{busy=false}}
            }){Text("Enable fingerprint")}},
            dismissButton={TextButton(enabled=!busy,onClick={biometricOffer=false}){Text("Use PIN only")}},
        )
    } else Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(14.dp)) {
        TextButton(onClick=onCancel,modifier=Modifier.align(Alignment.Start)){Text("Back")}
        Spacer(Modifier.height(24.dp))
        Text(if(recovering)"Reset payment PIN" else if(status?.configured==false)"Protect your Payments" else "Unlock Payments",
            style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
        when {
            owner==null->Text("Sign in to access Payments.")
            device==null->Text("Payment security is available in the Android app.")
            status==null->{CircularProgressIndicator();Text("Checking payment security…")}
            recovering->{
                Text("Verify your Hive account password to set a new payment PIN on this device.")
                OutlinedTextField(password,{password=it},label={Text("Account password")},singleLine=true,enabled=!busy,
                    visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password),modifier=Modifier.fillMaxWidth())
                Button(enabled=!busy&&password.isNotBlank(),onClick={
                    val secret=password;password=""
                    val ticket=PaymentSecurity.access.ticket(owner)
                    scope.launch {
                        busy=true;error=null
                        try {
                            SupabaseGateway.verifyPaymentRecoveryPassword(requireNotNull(cloudId),secret)
                            check(PaymentSecurity.access.state.value.generation==ticket.generation&&PaymentSecurity.access.state.value.owner==owner&&PaymentSecurity.access.state.value.foreground) {"Payments locked. Please try again."}
                            device.resetAfterAccountVerification(owner);recovering=false;status=null;reload++
                        }catch(e: CancellationException){throw e}
                        catch(_: Exception){error="Could not verify your account. Check your password and connection, then try again."}
                        finally{busy=false}
                    }
                },modifier=Modifier.fillMaxWidth()){Text(if(busy)"Verifying…" else "Verify & reset PIN")}
                TextButton(enabled=!busy,onClick={recovering=false;password="";error=null}){Text("Return to PIN")}
            }
            status?.recoveryRequired==true->Text("Your payment lock needs recovery. Verify your account password below to reset it.")
            else->{
                Text(if(status?.configured==false)"Choose a six-digit PIN for Payments on this device. You can add fingerprint unlock after setup."
                    else if(status?.biometricEnabled==true&&status?.biometricAvailable==true) "Enter your payment PIN or use fingerprint to continue."
                    else "Enter your six-digit payment PIN to continue.")
                PinField(if(status?.configured==false)"New payment PIN" else "Payment PIN",pin,{pin=it;error=null},!busy)
                if(status?.configured==false)PinField("Confirm payment PIN",confirmation,{confirmation=it;error=null},!busy)
                Button(enabled=!busy&&validPaymentPin(pin)&&(status?.configured==true||validPaymentPin(confirmation)),
                    onClick={runUnlock()},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)) {
                    Text(if(busy)"Please wait…" else if(status?.configured==false)"Set PIN & open Payments" else "Unlock Payments")
                }
                if(status?.biometricEnabled==true&&status?.biometricAvailable==true)
                    OutlinedButton(enabled=!busy,onClick={runUnlock(true)},modifier=Modifier.fillMaxWidth()){Text("Unlock with fingerprint")}
            }
        }
        error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
        if(owner!=null&&status?.configured==true&&!recovering&&CloudRuntime.enabled)
            TextButton(enabled=!busy,onClick={pin="";confirmation="";error=null;recovering=true}){Text("Forgot payment PIN?")}
        Text("Payments locks when you leave this section, put Hive in the background, or after five minutes.",style=MaterialTheme.typography.bodySmall)
    }
}

/** Rendered only inside an unlocked payment gate; secret fields are never saved in navigation state. */
@Composable
fun PaymentSecurityButton() {
    val auth by remember{AppContainer.authRepository.observeSession()}.collectAsState(AuthState.SignedOut)
    val cloudId by SupabaseGateway.identity.collectAsState()
    val owner=paymentOwner(auth,cloudId)?:return
    val device=PaymentSecurity.device?:return
    var open by remember {mutableStateOf(false)}
    var status by remember {mutableStateOf<PaymentLockStatus?>(null)}
    var changing by remember {mutableStateOf(false)}
    var old by remember {mutableStateOf("")};var new by remember {mutableStateOf("")};var confirm by remember {mutableStateOf("")}
    var busy by remember {mutableStateOf(false)};var error by remember {mutableStateOf<String?>(null)}
    val scope=rememberCoroutineScope()
    TextButton(onClick={open=true;scope.launch {status=device.status(owner)}}){Text("Payment security")}
    if(open)AlertDialog(onDismissRequest={if(!busy){open=false;old="";new="";confirm=""}},
        title={Text(if(changing)"Change payment PIN" else "Payment security")},
        text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("Six-digit PIN is on for this account on this device.")
            if(changing){
                PinField("Current PIN",old,{old=it},!busy);PinField("New PIN",new,{new=it},!busy);PinField("Confirm new PIN",confirm,{confirm=it},!busy)
                Button(enabled=!busy&&validPaymentPin(old)&&validPaymentPin(new)&&new==confirm,onClick={
                    val previous=old;val replacement=new;old="";new="";confirm=""
                    scope.launch {busy=true;error=null;try {device.changePin(owner,previous,replacement);PaymentSecurity.access.lock();open=false}
                    catch(e:CancellationException){throw e}catch(e:Exception){error=e.message}finally{busy=false}}
                }){Text("Save new PIN")}
                Text("Changing your PIN turns off fingerprint unlock until you enable it again.",style=MaterialTheme.typography.bodySmall)
            }else{
                TextButton(onClick={changing=true;error=null}){Text("Change PIN")}
                if(status?.biometricAvailable==true||status?.biometricEnabled==true)OutlinedButton(enabled=!busy,onClick={
                    scope.launch {busy=true;error=null;try {
                        if(status?.biometricEnabled==true)device.disableBiometric(owner) else device.enableBiometric(owner)
                        status=device.status(owner)
                    }catch(e:CancellationException){throw e}catch(e:Exception){error=e.message}finally{busy=false}}
                }){Text(if(status?.biometricEnabled==true)"Turn off fingerprint" else "Enable fingerprint")}
                else Text("Fingerprint is unavailable. If your device supports it, enrol a fingerprint in Android settings, then reopen this panel.",style=MaterialTheme.typography.bodySmall)
                TextButton(onClick={PaymentSecurity.access.lock();open=false}){Text("Lock Payments now")}
            }
            error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
        }},
        confirmButton={TextButton(enabled=!busy,onClick={open=false;changing=false;old="";new="";confirm=""}){Text("Done")}},
    )
}
