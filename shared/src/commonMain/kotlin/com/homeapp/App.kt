package com.homeapp

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.homeapp.core.theme.HomeAppTheme
import com.homeapp.navigation.AppNavHost

@Composable
fun App() {
    com.homeapp.features.settings.AppSettings.load()
    val systemDark=androidx.compose.foundation.isSystemInDarkTheme()
    val dark=when(com.homeapp.features.settings.AppSettings.theme) {
        com.homeapp.features.settings.ThemeChoice.SYSTEM -> systemDark
        com.homeapp.features.settings.ThemeChoice.DARK -> true
        else -> false
    }
    com.homeapp.features.settings.AppSettings.dark=dark
    val density=androidx.compose.ui.platform.LocalDensity.current
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density.density,density.fontScale*com.homeapp.features.settings.AppSettings.textScale)) {
    HomeAppTheme(darkTheme=dark) {
        val auth by com.homeapp.data.AppContainer.authRepository.observeSession().collectAsState(com.homeapp.data.model.AuthState.SignedOut)
        val onboarded=(auth as? com.homeapp.data.model.AuthState.SignedIn)?.isOnboarded==true
        LaunchedEffect(auth){com.homeapp.data.cloud.SupabaseGateway.error.value=null}
        val cloudError by com.homeapp.data.cloud.SupabaseGateway.error.collectAsState()
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).windowInsetsPadding(WindowInsets.statusBars)) {
            if(com.homeapp.data.cloud.CloudRuntime.preview) Text("OFFLINE TEST WORKSPACE - sample data",modifier=Modifier.fillMaxWidth().padding(8.dp),style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onBackground)
            if(onboarded && cloudError!=null) Row(Modifier.fillMaxWidth().padding(8.dp)) {
                Text("Could not refresh live data. Please try again.",modifier=Modifier.weight(1f),color=MaterialTheme.colorScheme.error)
                TextButton(onClick={com.homeapp.data.cloud.SupabaseGateway.error.value=null}){Text("Dismiss")}
            }
            Box(Modifier.weight(1f)) {AppNavHost()}
            com.homeapp.features.chat.VoiceCallHost()
        }
    }
    }
}
