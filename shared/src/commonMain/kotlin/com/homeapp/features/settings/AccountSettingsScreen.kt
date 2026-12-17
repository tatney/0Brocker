package com.homeapp.features.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.homeapp.core.widgets.AppTopBar
import com.homeapp.data.AppContainer
import com.homeapp.data.model.AuthState
import com.homeapp.data.cloud.CloudRuntime
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun AccountSettingsScreen(onBack: ()->Unit,onVerification: ()->Unit,onDeleted: ()->Unit) {
    androidx.compose.ui.backhandler.BackHandler(onBack=onBack)
    val auth by AppContainer.authRepository.observeSession().collectAsState(AuthState.SignedOut)
    val user=(auth as? AuthState.SignedIn)?.user
    val scope=rememberCoroutineScope()
    var nin by remember(user?.id){mutableStateOf("")}
    var consent by remember(user?.id){mutableStateOf(false)}
    var code by remember{mutableStateOf("")}
    var notice by remember{mutableStateOf<String?>(null)}
    var busy by remember{mutableStateOf(false)}
    var deleting by remember{mutableStateOf(false)}
    var password by remember{mutableStateOf("")}
    var confirmation by remember{mutableStateOf("")}
    fun action(block:suspend ()->Unit) {scope.launch {busy=true;notice=null;try{block()}catch(e:CancellationException){throw e}catch(e:Exception){notice=e.message?:"Unable to complete this action"}finally{busy=false}}}
    Column(Modifier.fillMaxSize()) {
        AppTopBar("Account & verification",onBack=onBack)
        Column(Modifier.weight(1f).widthIn(max=720.dp).fillMaxWidth().align(Alignment.CenterHorizontally).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
            if(user==null) Text("Sign in from your profile to manage an account.") else {
                SettingsCard("National identification") {
                    Text("Uganda National Identification Number (NIN). Your full NIN is private and is never displayed on your profile.",style=MaterialTheme.typography.bodyMedium)
                    Text(if(user.ninLast4.isBlank()) "No NIN submitted" else "NIN ending "+user.ninLast4,style=MaterialTheme.typography.titleSmall)
                    Text(when(user.identityStatus){"VERIFIED"->"Identity verified";"PREVIEW_PENDING"->"Saved on this device ? Preview cannot verify a real identity";"SUBMITTED"->"Submitted ? awaiting independent review";"REJECTED"->"Needs correction ? submit your correct NIN";else->"Identity not submitted"},style=MaterialTheme.typography.bodySmall)
                    OutlinedTextField(nin,{nin=it.uppercase().filter {c->c.isLetterOrDigit()}.take(14)},label={Text("NIN (14 characters)")},modifier=Modifier.fillMaxWidth(),singleLine=true,enabled=!busy,visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(capitalization=KeyboardCapitalization.Characters),supportingText={Text("Enter it exactly as it appears on your National ID.")})
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Checkbox(checked=consent,onCheckedChange={consent=it},enabled=!busy,modifier=Modifier.semantics { contentDescription="Agree to use your NIN for identity review" })
                        Text("I agree to use my NIN for account identity review",Modifier.weight(1f),style=MaterialTheme.typography.bodySmall)
                    }
                    Button(enabled=nin.length==14 && consent && !busy,onClick={action{AppContainer.authRepository.submitIdentity(nin).getOrThrow();nin="";consent=false;notice=if(CloudRuntime.preview)"NIN saved securely on this device. No live verification was performed." else "NIN submitted for review."}},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text("Save NIN for review")}
                }
                SettingsCard("Verify your account") {
                    Text("Identity, professional credentials and property ownership require separate checks. Adding a NIN does not automatically verify an account.",style=MaterialTheme.typography.bodyMedium)
                    SettingsButton("Open verification centre","Review credentials, property ownership and applications",onVerification)
                    if(!CloudRuntime.preview && !user.email.isNullOrBlank()) {
                        OutlinedButton(enabled=!busy,onClick={action{AppContainer.authRepository.sendEmailCode(user.email!!,true).getOrThrow();notice="Check your email for a confirmation code."}},modifier=Modifier.fillMaxWidth()){Text("Send email confirmation code")}
                        OutlinedTextField(code,{code=it.trim().take(4096)},label={Text("Email confirmation code")},modifier=Modifier.fillMaxWidth(),enabled=!busy)
                        Button(enabled=code.isNotBlank()&&!busy,onClick={action{AppContainer.authRepository.confirmEmail(user.email!!,code).getOrThrow();code="";notice="Email confirmation accepted."}},modifier=Modifier.fillMaxWidth()){Text("Confirm email")}
                    }
                }
                SettingsCard("Delete account") {
                    Text(if(CloudRuntime.preview)"Permanently remove this local test account and its account-owned data from this device. Live accounts are separate." else "Delete your account and disable sign-in. Account details and private identity data will be removed. Shared service or transaction records may require retention and are handled through Privacy & permissions.",style=MaterialTheme.typography.bodyMedium)
                    OutlinedButton(enabled=!busy,onClick={password="";confirmation="";deleting=true},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp),colors=ButtonDefaults.outlinedButtonColors(contentColor=MaterialTheme.colorScheme.error)){Text("Delete my account")}
                }
            }
            if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
            notice?.let{Text(it,modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite },color=MaterialTheme.colorScheme.primary)}
        }
    }
    if(deleting) AlertDialog(onDismissRequest={if(!busy){deleting=false;password=""}},title={Text("Permanently delete account?")},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Text("This cannot be undone. Enter your current password and type DELETE to confirm.")
        OutlinedTextField(password,{password=it},label={Text("Current password")},singleLine=true,enabled=!busy,visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password))
        OutlinedTextField(confirmation,{confirmation=it.take(6)},label={Text("Type DELETE")},singleLine=true,enabled=!busy)
        notice?.let{Text(it,color=MaterialTheme.colorScheme.error)}
    }},confirmButton={TextButton(enabled=password.isNotBlank()&&confirmation=="DELETE"&&!busy,onClick={action{AppContainer.authRepository.deleteAccount(password).getOrThrow();password="";deleting=false;onDeleted()}}){Text("Delete account",color=MaterialTheme.colorScheme.error)}},dismissButton={TextButton(enabled=!busy,onClick={deleting=false;password="";confirmation=""}){Text("Keep account")}})
}
