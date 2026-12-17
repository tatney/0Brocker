package com.homeapp.features.payments

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.homeapp.core.icons.IconChevronRight
import com.homeapp.core.theme.AccountPalette
import com.homeapp.core.theme.HiveBrandTheme
import com.homeapp.core.time.currentTimeEpochSeconds
import com.homeapp.data.AppContainer
import com.homeapp.data.cloud.CloudRuntime
import com.homeapp.data.cloud.SupabaseGateway
import com.homeapp.data.model.AuthState
import com.homeapp.data.model.ServiceCategory
import com.homeapp.data.model.ServiceProvider
import com.homeapp.data.model.toFormattedString
import com.homeapp.features.services.map.serviceQueryMatches
import com.homeapp.features.verification.VerificationPolicy

internal fun providerPaymentUserId(auth: AuthState?, identity: String?, preview: Boolean): Long? =
    (auth as? AuthState.SignedIn)?.takeIf {
        it.isOnboarded && (preview || !identity.isNullOrBlank())
    }?.user?.id

internal fun ServiceProvider.eligibleForPaymentReview(payerIdentity: String?, now: Long): Boolean =
    id > 0 && name.isNotBlank() && isVerified && technicianIdentity != payerIdentity &&
        VerificationPolicy.eligible(this, now)

internal fun ServiceProvider.matchesProviderSearch(query: String): Boolean =
    name.contains(query.trim(), ignoreCase = true) || serviceQueryMatches(this, query)

@Composable
fun PayProviderScreen(onBack: () -> Unit) {
    val auth by remember { AppContainer.authRepository.observeSession() }.collectAsState(null)
    val identity by SupabaseGateway.identity.collectAsState()
    val userId = providerPaymentUserId(auth, identity, CloudRuntime.preview)
    HiveBrandTheme {
        Surface(Modifier.fillMaxSize(), color = AccountPalette.Page, contentColor = MaterialTheme.colorScheme.onSurface) {
            Column(Modifier.fillMaxSize().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
                val width = Modifier.widthIn(max = 680.dp).fillMaxWidth()
                Column(width.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    PaymentPageHeading("Pay Provider", onBack)
                }
                when {
                    auth == null -> LinearProgressIndicator(width)
                    userId == null -> Text("Sign in and complete your profile to choose a provider.", width.padding(20.dp))
                    else -> key(userId, identity) { ProviderPaymentForm(width, identity, onBack) }
                }
            }
        }
    }
}

@Composable
private fun ProviderPaymentForm(modifier: Modifier, identity: String?, onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var providerId by rememberSaveable { mutableStateOf<Long?>(null) }
    var amount by rememberSaveable { mutableStateOf("") }
    var refresh by remember { mutableIntStateOf(0) }
    val focus = LocalFocusManager.current
    val providers by key(refresh) {
        remember { AppContainer.marketplaceRepository.observeAllProviders() }.collectAsState(null)
    }
    val now = currentTimeEpochSeconds()
    val available = providers.orEmpty().filter { it.eligibleForPaymentReview(identity, now) }
    val selected = available.singleOrNull { it.id == providerId }
    var reviewing by remember(selected?.technicianIdentity) { mutableStateOf(false) }
    val minorUnits = walletAmountMinorUnits(amount) ?: 0L
    val valid = minorUnits > 0L
    fun resetSelection() {
        reviewing = false
        providerId = null
        amount = ""
        focus.clearFocus()
    }
    if (reviewing && selected != null && valid) {
        AlertDialog(
            onDismissRequest = { reviewing = false },
            title = { Text("Review payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProviderLabel(selected)
                    Text("UGX ${(minorUnits / 100).toFormattedString()}", style = MaterialTheme.typography.headlineSmall)
                    Text("Direct payments are unavailable. No money has been sent.")
                }
            },
            confirmButton = { TextButton(onClick = onBack) { Text("Back to payments") } },
            dismissButton = { TextButton(onClick = { reviewing = false }) { Text("Edit") } },
        )
    }
    key(providerId) {
        LazyColumn(modifier, contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text("You can review a payment to a Hive service provider. Sending money is unavailable for now.",
                    color = AccountPalette.Muted, style = MaterialTheme.typography.bodyMedium)
            }
            when {
                providers == null -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                selected != null -> item {
                    PaymentPanel {
                        ProviderLabel(selected)
                        TextButton(onClick = ::resetSelection) { Text("Change provider") }
                        OutlinedTextField(
                            value = amount, onValueChange = { amount = it },
                            label = { Text("Amount (UGX)") },
                            singleLine = true, modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = amount.isNotEmpty() && !valid,
                            supportingText = {
                                if (amount.isNotEmpty() && !valid) Text("Enter a whole amount from 1 to 1,000,000,000 UGX.")
                            },
                        )
                        PaymentPrimary("Review payment", enabled = valid) {
                            focus.clearFocus()
                            if (selected.eligibleForPaymentReview(identity, currentTimeEpochSeconds())) reviewing = true
                            else refresh++
                        }
                    }
                }
                providerId != null -> item {
                    PaymentPanel {
                        Text("This provider is no longer available.")
                        TextButton(onClick = ::resetSelection) { Text("Choose another provider") }
                    }
                }
                else -> {
                    val matches = available.filter { it.matchesProviderSearch(query) }
                    item {
                        OutlinedTextField(
                            value = query, onValueChange = { query = it },
                            label = { Text("Provider name or service") },
                            singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                        )
                    }
                    if (available.isEmpty()) item {
                        PaymentPanel {
                            Text("No providers available", fontWeight = FontWeight.Bold)
                            Text("Only verified providers appear here. Check your connection or try again later.", color = AccountPalette.Muted)
                            TextButton(onClick = { refresh++ }) { Text("Try again") }
                        }
                    } else if (matches.isEmpty()) item {
                        PaymentPanel {
                            Text("No providers match your search.")
                            TextButton(onClick = { query = "" }) { Text("Clear search") }
                        }
                    }
                    items(matches, key = { it.id }) { provider ->
                        Surface(
                            onClick = { focus.clearFocus(); providerId = provider.id },
                            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                            color = AccountPalette.Surface, contentColor = MaterialTheme.colorScheme.onSurface,
                        ) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                ProviderLabel(provider, Modifier.weight(1f))
                                Icon(IconChevronRight, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderLabel(provider: ServiceProvider, modifier: Modifier = Modifier) {
    val service = ServiceCategory.entries.firstOrNull { it.name == provider.category }?.label ?: provider.category
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(provider.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("$service · Listing #${provider.id}", color = AccountPalette.Muted, style = MaterialTheme.typography.bodyMedium)
    }
}
