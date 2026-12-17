package com.homeapp.features.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.homeapp.core.widgets.AppTopBar
import com.homeapp.data.AppContainer
import com.homeapp.data.model.AuthState
import com.homeapp.features.profile.ProfilePlatform

@Composable
fun SettingsScreen(onBack: ()->Unit,onProfile: ()->Unit,onVerification: ()->Unit,onDeleted: ()->Unit) {
    com.homeapp.core.theme.HiveBrandTheme { SettingsContent(onBack,onProfile,onVerification,onDeleted) }
}

@Composable
private fun SettingsContent(onBack:()->Unit,onProfile:()->Unit,onVerification:()->Unit,onDeleted:()->Unit) {
    var account by rememberSaveable {mutableStateOf(false)}
    var privacy by rememberSaveable {mutableStateOf(false)}
    if(account){AccountSettingsScreen(onBack={account=false},onVerification=onVerification,onDeleted=onDeleted);return}
    if(privacy){com.homeapp.features.privacy.PrivacyCentre {privacy=false};return}
    Column(Modifier.fillMaxSize().background(com.homeapp.core.theme.AccountPalette.Page)) {
        AppTopBar("Settings",onBack=onBack)
        Column(Modifier.weight(1f).widthIn(max=720.dp).fillMaxWidth().align(Alignment.CenterHorizontally).verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
            Surface(color=com.homeapp.core.theme.HiveBrand.Plum,shape=androidx.compose.foundation.shape.RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){Text("Make Hive yours",style=MaterialTheme.typography.headlineSmall,color=androidx.compose.ui.graphics.Color.White);Text("Your profile, preferences and privacy",style=MaterialTheme.typography.bodyMedium,color=com.homeapp.core.theme.HiveBrand.OnPlum)}
            }
            SettingsCard("Account") {
                SettingsButton("Profile","Photo, username and personal details",onProfile)
                SettingsButton("Account & verification","National ID, email confirmation and account deletion",{account=true})
                SettingsButton("Privacy & permissions","Data requests and device permissions",{privacy=true})
            }
            SettingsCard("Appearance") {
                Text("Theme",style=MaterialTheme.typography.titleSmall)
                ThemeChoice.entries.forEach { choice ->
                    Row(Modifier.fillMaxWidth().heightIn(min=52.dp).selectable(selected=AppSettings.theme==choice,onClick={AppSettings.updateTheme(choice)},role=Role.RadioButton).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically) {
                        RadioButton(selected=AppSettings.theme==choice,onClick=null)
                        Spacer(Modifier.width(12.dp))
                        Text(when(choice){ThemeChoice.SYSTEM->"Use device setting";ThemeChoice.LIGHT->"Light";ThemeChoice.DARK->"Dark"})
                    }
                }
            }
            SettingsCard("Accessibility") {
                Text("Text size",style=MaterialTheme.typography.titleSmall)
                Text("Uses your device's text size, with an optional extra increase.",style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                listOf(1f to "Device default",1.15f to "Larger",1.3f to "Extra large",1.5f to "Largest").forEach { (scale,label) ->
                    Row(Modifier.fillMaxWidth().heightIn(min=52.dp).selectable(selected=AppSettings.textScale==scale,onClick={AppSettings.updateTextScale(scale)},role=Role.RadioButton).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically) {
                        RadioButton(selected=AppSettings.textScale==scale,onClick=null);Spacer(Modifier.width(12.dp));Text(label)
                    }
                }
                SettingsSwitch("Reduce motion","Stop automatic carousel movement",AppSettings.reduceMotion,AppSettings::updateReduceMotion)
                SettingsSwitch("Higher text contrast","Strengthen secondary text and borders",AppSettings.highContrast,AppSettings::updateHighContrast)
                SettingsButton("Device accessibility settings","TalkBack, magnification and other device controls",ProfilePlatform.openAccessibility)
            }
            SettingsCard("About Hive") {
                Text("Version "+com.homeapp.features.settings.BuildInformation.version,style=MaterialTheme.typography.bodyMedium)
                Text(if(com.homeapp.data.cloud.CloudRuntime.preview) "Offline Preview ? test accounts and sample data" else "Live account workspace",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

object BuildInformation { var version="Development" }

@Composable
internal fun SettingsCard(title: String,content: @Composable ColumnScope.()->Unit) {
    OutlinedCard(Modifier.fillMaxWidth(),shape=androidx.compose.foundation.shape.RoundedCornerShape(20.dp),border=androidx.compose.foundation.BorderStroke(1.dp,com.homeapp.core.theme.AccountPalette.Border),colors=CardDefaults.outlinedCardColors(containerColor=com.homeapp.core.theme.AccountPalette.Surface)) {
        Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text(title,style=MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
internal fun SettingsButton(title: String,description: String,onClick: ()->Unit) {
    FilledTonalButton(onClick=onClick,colors=ButtonDefaults.filledTonalButtonColors(containerColor=com.homeapp.core.theme.AccountPalette.Row,contentColor=MaterialTheme.colorScheme.onSurface),modifier=Modifier.fillMaxWidth().heightIn(min=64.dp),shape=androidx.compose.foundation.shape.RoundedCornerShape(14.dp),contentPadding=PaddingValues(14.dp)) {
        Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Text(title,style=MaterialTheme.typography.labelLarge)
            Text(description,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsSwitch(title: String,description: String,checked: Boolean,onChange: (Boolean)->Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min=64.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)){Text(title,style=MaterialTheme.typography.titleSmall);Text(description,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
        Switch(checked=checked,onCheckedChange=onChange,modifier=Modifier.semanticsLabel(title))
    }
}

private fun Modifier.semanticsLabel(label:String) = this.then(Modifier.semantics { contentDescription=label })
