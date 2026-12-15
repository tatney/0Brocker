package com.homeapp.features.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.homeapp.core.widgets.AppTopBar
import com.homeapp.data.AppContainer
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun ProfileScreen(onSignOut: ()->Unit,onBack: ()->Unit={},viewModel: ProfileViewModel=viewModel{ProfileViewModel()},onVerification: ()->Unit={},onWorkspace: ()->Unit={},onSettings: ()->Unit={}) {
    val state by viewModel.uiState.collectAsState()
    val user=state.user
    var identity by rememberSaveable { mutableStateOf(false) }
    if(identity){com.homeapp.features.settings.AccountSettingsScreen(onBack={identity=false},onVerification=onVerification,onDeleted=onSignOut);return}
    var personal by remember(user?.id){mutableStateOf(PersonalDetailsStore.local(user?.id?:0))}
    LaunchedEffect(user?.id){if(user!=null)AppContainer.authRepository.refreshProfile()}
    var baseline by remember(user?.id){mutableStateOf(personal)}
    LaunchedEffect(user?.id){if(user!=null)runCatching{PersonalDetailsStore.load(user.id)}.onSuccess{personal=if(it.firstName.isBlank())it.copy(firstName=user.fullName.substringBefore(" "),lastName=user.fullName.substringAfter(" ",""),emailAddress=user.email.orEmpty()) else it;baseline=personal}}
    var editing by rememberSaveable(user?.id){mutableStateOf(false)}
    var name by rememberSaveable(user?.id){mutableStateOf(user?.fullName.orEmpty())}
    var phone by rememberSaveable(user?.id){mutableStateOf(user?.phone.orEmpty())}
    var busy by remember{mutableStateOf(false)}
    var notice by remember{mutableStateOf<String?>(null)}
    val scope=rememberCoroutineScope()
    fun action(block:suspend ()->Unit) {scope.launch{busy=true;notice=null;try{block()}catch(e:CancellationException){throw e}catch(e:Exception){notice=e.message?:"Unable to save your profile"}finally{busy=false}}}
    LaunchedEffect(user?.fullName,user?.phone,editing){if(!editing){name=user?.fullName.orEmpty();phone=user?.phone.orEmpty()}}
    androidx.compose.ui.backhandler.BackHandler(enabled=editing){if(!busy)editing=false}
    Column(Modifier.fillMaxSize()) {
        AppTopBar(if(editing)"Edit profile" else "Profile",onBack={if(editing)editing=false else onBack()})
        Column(Modifier.weight(1f).widthIn(max=720.dp).fillMaxWidth().align(Alignment.CenterHorizontally).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    if(!user?.photoUrl.isNullOrBlank()) AsyncImage(model=user?.photoUrl,contentDescription="Your profile picture",modifier=Modifier.size(96.dp).clip(CircleShape),contentScale=ContentScale.Crop)
                    else Surface(shape=CircleShape,color=MaterialTheme.colorScheme.secondaryContainer) {
                        Box(Modifier.size(96.dp),contentAlignment=Alignment.Center){Text((user?.fullName?.takeIf{it.isNotBlank()}?:"Guest").split(" ").filter{it.isNotBlank()}.take(2).joinToString(""){it.take(1).uppercase()},style=MaterialTheme.typography.headlineMedium,color=MaterialTheme.colorScheme.onSecondaryContainer)}
                    }
                    Text(user?.fullName?.ifBlank{"Guest"}?:"Guest",style=MaterialTheme.typography.titleLarge)
                    if(user!=null){
                        OutlinedButton(enabled=!busy,onClick={busy=true;notice=null;ProfilePlatform.pickPhoto{photo,error->busy=false;if(error!=null)notice=error else if(photo!=null)action{AppContainer.authRepository.updatePhoto(photo).getOrThrow();notice="Profile picture updated"}}},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text("Upload or change picture")}
                        if(user.photoUrl.isNotBlank())TextButton(enabled=!busy,onClick={action{AppContainer.authRepository.updatePhoto(null).getOrThrow();notice="Profile picture removed"}}){Text("Remove picture")}
                    }
                }
            }
            if(editing){
                OutlinedTextField(personal.firstName,{personal=personal.copy(firstName=it.take(40))},label={Text("First name")},modifier=Modifier.fillMaxWidth(),enabled=!busy)
                OutlinedTextField(personal.lastName,{personal=personal.copy(lastName=it.take(40))},label={Text("Last name")},modifier=Modifier.fillMaxWidth(),enabled=!busy)
                com.homeapp.features.auth.AccountBirthDateField(personal.dateOfBirth,{personal=personal.copy(dateOfBirth=it)},!busy)
                OutlinedTextField(personal.username,{personal=personal.copy(username=it.trim().lowercase().take(24))},label={Text("Username")},supportingText={Text("Shown in your menu. 3-24 letters, numbers or underscores.")},modifier=Modifier.fillMaxWidth(),enabled=!busy,singleLine=true)
                Text("Gender",style=MaterialTheme.typography.titleSmall)
                listOf("Male","Female").forEach{gender->Row(verticalAlignment=Alignment.CenterVertically){RadioButton(selected=personal.gender==gender,onClick={personal=personal.copy(gender=gender)},enabled=!busy);Text(gender)}}
                OutlinedTextField(personal.emailAddress,{personal=personal.copy(emailAddress=it.trim().take(254))},label={Text("Email address")},supportingText={Text("Contact email. Your sign-in email is managed separately.")},modifier=Modifier.fillMaxWidth(),enabled=!busy,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Email))
                SavedPlacesEditor(personal.places,{personal=personal.copy(places=it)})
                OutlinedTextField(phone,{phone=it.take(24)},label={Text("Phone number")},modifier=Modifier.fillMaxWidth(),enabled=!busy,singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Phone))
                Text("Sign-in email: "+user?.email.orEmpty(),style=MaterialTheme.typography.bodyMedium)
                Button(enabled=!busy,onClick={action{PersonalDetailsStore.validate(personal);AppContainer.authRepository.updateProfile((personal.firstName.trim()+" "+personal.lastName.trim()).trim(),phone).getOrThrow();PersonalDetailsStore.save(user!!.id,personal);AppContainer.authRepository.refreshProfile();baseline=personal;editing=false;notice="Profile changes saved"}},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text("Save profile")}
                OutlinedButton(enabled=!busy,onClick={personal=baseline;editing=false},modifier=Modifier.fillMaxWidth()){Text("Cancel")}
            }else{
                com.homeapp.features.settings.SettingsCard("Contact details") {
                    Text("Phone number",style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(user?.phone?.ifBlank{"Not provided"}?:"Not provided",style=MaterialTheme.typography.bodyLarge)
                    HorizontalDivider()
                    Text("Email address",style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(user?.email?.ifBlank{"Not provided"}?:"Not provided",style=MaterialTheme.typography.bodyLarge)
                    Button(enabled=user!=null&&!busy,onClick={editing=true},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text("Edit profile")}
                }
                com.homeapp.features.settings.SettingsCard("Your account") {
                    Text(when(user?.identityStatus){"VERIFIED"->"Identity verified";"SUBMITTED"->"Identity awaiting review";"PREVIEW_PENDING"->"Preview identity saved ? not verified";else->"Identity not verified"},style=MaterialTheme.typography.bodyMedium)
                    com.homeapp.features.settings.SettingsButton("NIN & account verification","Add or update your NIN and review verification",{identity=true})
                    com.homeapp.features.settings.SettingsButton("Saved locations","Edit Home, Work and other service addresses",{editing=true})
                    com.homeapp.features.settings.SettingsButton("Your workspaces","Customer, provider and owner tools",onWorkspace)
                }
                OutlinedButton(enabled=!busy,onClick=onSignOut,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text("Log out")}
            }
            if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
            notice?.let{Text(it,modifier=Modifier.semantics{liveRegion=LiveRegionMode.Polite},color=MaterialTheme.colorScheme.primary)}
        }
    }
}
