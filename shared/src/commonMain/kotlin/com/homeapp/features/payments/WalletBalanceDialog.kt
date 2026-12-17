package com.homeapp.features.payments

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homeapp.data.AppContainer
import com.homeapp.data.cloud.*
import com.homeapp.data.model.AuthState
import com.homeapp.data.model.formatUgx
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/** Header shortcut intentionally exposes the balance only, without transaction history or actions. */
@Composable
fun WalletBalanceDialog(onDismiss: ()->Unit) {
    val auth by remember {AppContainer.authRepository.observeSession()}.collectAsState(AuthState.SignedOut)
    val identity by SupabaseGateway.identity.collectAsState()
    val owner=(auth as? AuthState.SignedIn)?.user?.id
    var refresh by remember {mutableStateOf(0)}
    var amount by remember(owner,identity) {mutableStateOf<String?>(null)}
    var loading by remember(owner,identity) {mutableStateOf(true)}
    var error by remember(owner,identity) {mutableStateOf<String?>(null)}
    LaunchedEffect(owner,identity,refresh) {
        loading=true;amount=null;error=null
        if(owner==null) {loading=false;return@LaunchedEffect}
        try {
            amount=if(CloudRuntime.enabled)SupabaseGateway.paymentBalance()?.let{formatUgx(it.long("balance_minor")/100.0)}
                else AppContainer.walletRepository.observePrimaryAccount().first()?.formatBalance()
        }catch(e:CancellationException){throw e}
        catch(_:Exception){error="Balance unavailable. Check your connection and retry."}
        finally{loading=false}
    }
    AlertDialog(onDismissRequest=onDismiss,title={Text("Wallet balance")},
        text={Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
            when {
                owner==null->Text("Sign in to view your balance.")
                loading->CircularProgressIndicator()
                error!=null->Text(error!!,color=MaterialTheme.colorScheme.error)
                amount!=null->Text(amount!!,style=MaterialTheme.typography.headlineLarge,fontWeight=FontWeight.Bold)
                else->Text("No wallet balance is available yet.")
            }
            if(CloudRuntime.preview)Text("Preview balance. No real money.",style=MaterialTheme.typography.bodySmall)
        }},
        confirmButton={TextButton(onClick=onDismiss){Text("Close")}},
        dismissButton={if(owner!=null)TextButton(enabled=!loading,onClick={refresh++}){Text("Refresh")}},
    )
}
