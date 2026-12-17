package com.homeapp.features.auth

import kotlinx.datetime.toLocalDateTime
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.homeapp.core.theme.HiveBrand
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.homeapp.core.icons.*
import com.homeapp.core.widgets.HiveMark
import com.homeapp.data.cloud.CloudRuntime

internal val AuthAccent get()=if(com.homeapp.features.settings.AppSettings.dark) Color(0xFFE5CEE9) else HiveBrand.Plum
internal val AuthMuted get()=com.homeapp.core.theme.AccountPalette.Muted
internal val AuthCanvas get()=com.homeapp.core.theme.AccountPalette.Page

@Composable
private fun AuthHero(signUp:Boolean) {
 Surface(shape=RoundedCornerShape(26.dp),color=HiveBrand.Plum,modifier=Modifier.fillMaxWidth()) {
  Column(Modifier.padding(22.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
   Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
    HiveMark(Modifier.size(40.dp))
    Column {Text("Hive",style=MaterialTheme.typography.titleLarge,color=Color.White,fontWeight=FontWeight.Bold);Text("HOME STARTS HERE",style=MaterialTheme.typography.labelSmall,color=HiveBrand.Cream,fontWeight=FontWeight.SemiBold)}
   }
   Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
    Text(if(signUp)"Your next chapter starts here." else "Welcome back.",style=MaterialTheme.typography.headlineSmall,color=Color.White,fontWeight=FontWeight.Bold)
    Text(if(signUp)"Find a home, book a service, and make your places easier to find." else "Your saved homes, services and places, all together.",style=MaterialTheme.typography.bodyMedium,color=HiveBrand.OnPlum)
   }
  }
 }
}

@Composable
private fun AuthFormCard(content:@Composable ColumnScope.()->Unit) {
 Surface(shape=RoundedCornerShape(24.dp),color=com.homeapp.core.theme.AccountPalette.Surface,border=BorderStroke(1.dp,com.homeapp.core.theme.AccountPalette.Border)) {
  Column(Modifier.fillMaxWidth().padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp),content=content)
 }
}

@Composable
private fun AuthFeedback(state:AuthUiState,viewModel:AuthViewModel) {
 state.notice?.let {Text(it,color=AuthAccent,style=MaterialTheme.typography.bodySmall,modifier=Modifier.semantics {liveRegion=LiveRegionMode.Polite})}
 state.error?.let {message->
  Surface(color=MaterialTheme.colorScheme.errorContainer,shape=RoundedCornerShape(12.dp),modifier=Modifier.semantics {liveRegion=LiveRegionMode.Polite}) {
   Column(Modifier.fillMaxWidth().padding(12.dp)) {
    Text(message,color=MaterialTheme.colorScheme.onErrorContainer,style=MaterialTheme.typography.bodyMedium)
    TextButton(onClick=viewModel::dismissError,enabled=!state.isBusy,contentPadding=PaddingValues(horizontal=0.dp)){Text("Dismiss",color=MaterialTheme.colorScheme.onErrorContainer)}
   }
  }
 }
}

@Composable
private fun AuthSubmit(text:String,busy:Boolean,enabled:Boolean,onClick:()->Unit) {
 Button(onClick=onClick,enabled=enabled,modifier=Modifier.fillMaxWidth().heightIn(min=54.dp),shape=RoundedCornerShape(15.dp),colors=ButtonDefaults.buttonColors(containerColor=HiveBrand.Gold,contentColor=HiveBrand.Plum,disabledContainerColor=com.homeapp.core.theme.AccountPalette.Row,disabledContentColor=HiveBrand.Muted)) {
  if(busy){CircularProgressIndicator(Modifier.size(18.dp),strokeWidth=2.dp,color=HiveBrand.Plum);Spacer(Modifier.width(10.dp))}
  Text(text,fontWeight=FontWeight.Bold)
  if(!busy){Spacer(Modifier.width(10.dp));Icon(IconArrowForward,null,Modifier.size(18.dp))}
 }
}

@Composable
internal fun SignInStep(state:AuthUiState,viewModel:AuthViewModel,onDone:()->Unit,onPrivacy:()->Unit) {
 var testAccounts by remember {mutableStateOf(false)}
 val keyboardOpen=WindowInsets.ime.getBottom(LocalDensity.current)>0
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top=12.dp,bottom=24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
  if(!keyboardOpen)AuthHero(false)
  AuthFormCard {
   Text("Sign in",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold,color=AuthAccent)
   AuthField(state.email,viewModel::onEmailChange,"Email address",KeyboardType.Email,enabled=!state.isBusy,imeAction=ImeAction.Next)
   AuthField(state.password,viewModel::onPasswordChange,"Password",KeyboardType.Password,PasswordVisualTransformation(),enabled=!state.isBusy,onSubmit={if(!state.isBusy)viewModel.signIn(onDone)})
   if(CloudRuntime.enabled)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End) {TextButton(onClick={viewModel.openRecovery()},enabled=!state.isBusy){Text("Forgot password?",color=AuthAccent)}}
   AuthFeedback(state,viewModel)
   AuthSubmit(if(state.isBusy)"Signing in..." else "Sign in",state.isBusy,state.email.contains('@') && state.password.length>=6 && !state.isBusy){viewModel.signIn(onDone)}
   if(CloudRuntime.enabled)TextButton(onClick={viewModel.openRecovery(true)},enabled=!state.isBusy,modifier=Modifier.align(Alignment.CenterHorizontally)){Text("Confirm email or resend code",color=AuthAccent)}
  }
  ToggleLink("New to Hive?","Create account",viewModel::toggleMode,!state.isBusy)
  AuthEnvironmentNotice()
  TextButton(onClick=onPrivacy,enabled=!state.isBusy,modifier=Modifier.align(Alignment.CenterHorizontally)){Icon(IconShieldCheck,null,Modifier.size(16.dp),tint=AuthMuted);Spacer(Modifier.width(6.dp));Text("Privacy & your data",color=AuthMuted,style=MaterialTheme.typography.labelMedium)}
  if(CloudRuntime.preview) {
   TextButton(onClick={testAccounts=!testAccounts},enabled=!state.isBusy,modifier=Modifier.align(Alignment.CenterHorizontally)){Text(if(testAccounts)"Hide test accounts" else "Testing this build?",color=AuthAccent)}
   if(testAccounts)AuthFormCard {
    Text("Test accounts",style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.Bold,color=AuthAccent)
    Text("Sample data only. No live approvals or payments.",style=MaterialTheme.typography.bodySmall,color=AuthMuted)
    Text("Email: ${com.homeapp.data.PreviewTestAccount.EMAIL}\nPassword: ${com.homeapp.data.PreviewTestAccount.PASSWORD}",style=MaterialTheme.typography.bodySmall,color=AuthMuted)
    for(role in listOf("Customer","Owner","Provider"))OutlinedButton(onClick={viewModel.testAccount(role,onDone)},enabled=!state.isBusy,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp),shape=RoundedCornerShape(12.dp)){Text("Continue as test ${role.lowercase()}",color=AuthAccent)}
   }
  }
 }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SignUpStep(state:AuthUiState,viewModel:AuthViewModel,onDone:()->Unit,onPrivacy:()->Unit) {
 val keyboardOpen=WindowInsets.ime.getBottom(LocalDensity.current)>0
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top=12.dp,bottom=24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
  if(!keyboardOpen)AuthHero(true)
  AuthFormCard {
   Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
    Text("Create your account",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold,color=AuthAccent)
    Text("Tell us about yourself and choose your account details.",style=MaterialTheme.typography.bodySmall,color=AuthMuted)
   }
   AuthField(state.firstName,viewModel::onFirstNameChange,"First name",KeyboardType.Text,enabled=!state.isBusy,imeAction=ImeAction.Next)
   AuthField(state.lastName,viewModel::onLastNameChange,"Last name",KeyboardType.Text,enabled=!state.isBusy,imeAction=ImeAction.Next)
   AuthField(state.username,viewModel::onUsernameChange,"Username",KeyboardType.Text,enabled=!state.isBusy,imeAction=ImeAction.Next)
   Text("3-24 letters, numbers or underscores. Sign in with your email.",style=MaterialTheme.typography.bodySmall,color=AuthMuted)
   AccountBirthDateField(state.dateOfBirth,viewModel::onBirthChange,!state.isBusy)
   Text("Sex",style=MaterialTheme.typography.labelLarge,color=AuthAccent)
   var sexMenu by remember{mutableStateOf(false)}
   Box {
    OutlinedButton(onClick={sexMenu=true},enabled=!state.isBusy,modifier=Modifier.fillMaxWidth()){Text(state.sex.ifBlank{"Select sex"})}
    DropdownMenu(expanded=sexMenu,onDismissRequest={sexMenu=false}) {
     listOf("Male","Female").forEach{value->DropdownMenuItem(text={Text(value)},onClick={viewModel.onSexChange(value);sexMenu=false})}
    }
   }
   AuthField(state.locationPreferences,viewModel::onLocationsChange,"Preferred towns or areas",KeyboardType.Text,enabled=!state.isBusy,imeAction=ImeAction.Next)
   OutlinedButton(onClick=viewModel::useCurrentLocation,enabled=!state.isBusy && !state.locating,modifier=Modifier.fillMaxWidth()){Text(if(state.locating) "Finding your area..." else "Use current location")}
   Text("Enter up to five areas, separated by commas, e.g. Kampala, Entebbe.",style=MaterialTheme.typography.bodySmall,color=AuthMuted)
   AuthField(state.email,viewModel::onEmailChange,"Email address",KeyboardType.Email,enabled=!state.isBusy,imeAction=ImeAction.Next)
   AuthField(state.password,viewModel::onPasswordChange,"Create a password",KeyboardType.Password,PasswordVisualTransformation(),enabled=!state.isBusy,imeAction=ImeAction.Next)
   AuthField(state.passwordConfirmation,viewModel::onPasswordConfirmationChange,"Confirm password",KeyboardType.Password,PasswordVisualTransformation(),enabled=!state.isBusy,onSubmit={if(!state.isBusy)viewModel.signUp(onDone)})
   Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
    Icon(IconCheck,null,Modifier.size(16.dp),tint=if(state.password.length>=8)AuthAccent else AuthMuted)
    Text("Use at least 8 characters. A longer, unique password is better.",style=MaterialTheme.typography.bodySmall,color=AuthMuted)
   }
   AuthFeedback(state,viewModel)
   AuthSubmit(if(state.isBusy)"Creating account..." else "Create account",state.isBusy,state.email.contains('@') && state.firstName.isNotBlank() && state.lastName.isNotBlank() && state.username.isNotBlank() && state.dateOfBirth.isNotBlank() && state.sex.isNotBlank() && state.locationPreferences.isNotBlank() && state.password.length>=8 && state.password==state.passwordConfirmation && !state.isBusy && !state.locating){viewModel.signUp(onDone)}
   if(CloudRuntime.enabled)Text("We will email you a 6-digit verification code. Enter it in Hive to confirm your address.",style=MaterialTheme.typography.bodySmall,color=AuthMuted)
  }
  ToggleLink("Already part of Hive?","Sign in",viewModel::toggleMode,!state.isBusy)
  AuthEnvironmentNotice()
  TextButton(onClick=onPrivacy,enabled=!state.isBusy,modifier=Modifier.align(Alignment.CenterHorizontally)){Icon(IconShieldCheck,null,Modifier.size(16.dp),tint=AuthMuted);Spacer(Modifier.width(6.dp));Text("Privacy & your data",color=AuthMuted,style=MaterialTheme.typography.labelMedium)}
 }
}

@Composable
private fun ToggleLink(prompt:String,action:String,onClick:()->Unit,enabled:Boolean) {
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
  Text(prompt,style=MaterialTheme.typography.bodySmall,color=AuthMuted)
  TextButton(onClick=onClick,enabled=enabled){Text(action,fontWeight=FontWeight.Bold,color=AuthAccent)}
 }
}

@Composable
private fun AuthEnvironmentNotice() {
 Surface(shape=RoundedCornerShape(14.dp),color=com.homeapp.core.theme.AccountPalette.Row,modifier=Modifier.fillMaxWidth()) {
  Row(Modifier.padding(13.dp),horizontalArrangement=Arrangement.spacedBy(9.dp)) {
   Icon(IconShieldCheck,null,Modifier.size(18.dp),tint=AuthMuted)
   Text(when {CloudRuntime.preview->"Offline test build. Accounts stay on this device; live account logins are separate.";CloudRuntime.enabled->"Use your Hive account. If you just registered, confirm your email before signing in.";else->"Offline workspace. Accounts are saved on this device."},style=MaterialTheme.typography.bodySmall,color=AuthMuted)
  }
 }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountBirthDateField(value:String,onChange:(String)->Unit,enabled:Boolean=true) {
   var birthPicker by remember {mutableStateOf(false)}
   OutlinedButton(onClick={birthPicker=true},enabled=enabled,modifier=Modifier.fillMaxWidth()) {Text(if(value.isBlank()) "Select date of birth" else "Date of birth: "+value)}
   if(birthPicker) {
    val today=kotlinx.datetime.Instant.fromEpochSeconds(com.homeapp.core.time.currentTimeEpochSeconds()).toLocalDateTime(kotlinx.datetime.TimeZone.UTC).date
    val picker=rememberDatePickerState(initialSelectedDateMillis=runCatching{kotlinx.datetime.LocalDate.parse(value).toEpochDays().toLong()*86400000L}.getOrNull(),yearRange=1900..today.year,selectableDates=object:SelectableDates {
     override fun isSelectableDate(utcTimeMillis:Long)=utcTimeMillis<=com.homeapp.core.time.currentTimeEpochSeconds()*1000L
    })
    DatePickerDialog(onDismissRequest={birthPicker=false},confirmButton={TextButton(enabled=picker.selectedDateMillis!=null,onClick={picker.selectedDateMillis?.let{onChange(kotlinx.datetime.Instant.fromEpochMilliseconds(it).toLocalDateTime(kotlinx.datetime.TimeZone.UTC).date.toString())};birthPicker=false}){Text("Use date")}},dismissButton={TextButton(onClick={birthPicker=false}){Text("Cancel")}}){DatePicker(state=picker)}
   }

}
