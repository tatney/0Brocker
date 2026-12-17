package com.homeapp.features.payments

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.homeapp.core.icons.IconMobilePayment
import com.homeapp.core.theme.AccountPalette
import com.homeapp.core.theme.HiveBrandTheme
import com.homeapp.data.AppContainer
import com.homeapp.data.model.formatUgx
import com.homeapp.data.repository.PreviewLineBalance
import com.homeapp.data.repository.WalletRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun WithdrawMoneyScreen(onBack: () -> Unit, onAddMoney: () -> Unit) {
    val wallet = AppContainer.walletRepository
    HiveBrandTheme {
        Surface(Modifier.fillMaxSize(), color = AccountPalette.Page, contentColor = MaterialTheme.colorScheme.onSurface) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier.widthIn(max = 680.dp).fillMaxWidth().imePadding()
                        .verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    PaymentPageHeading("Withdraw", onBack)
                    PaymentPanel {
                        Icon(IconMobilePayment, null, tint = MaterialTheme.colorScheme.primary)
                        Text("Return to your deposit line", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("You can only withdraw to the mobile money line you used to add money. Each line has its own unspent amount.",
                            color = AccountPalette.Muted)
                    }
                    if (wallet.supportsPreviewTransfers) {
                        PreviewWithdrawal(wallet, onBack, onAddMoney)
                    } else {
                        PaymentPanel {
                            Text("Withdrawals are not active yet", fontWeight = FontWeight.Bold)
                            Text("Once mobile money is connected, your line will appear here after a confirmed deposit. You won’t need to enter a phone number.",
                                color = AccountPalette.Muted)
                        }
                        PaymentPrimary("Back to payments", onClick = onBack)
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewWithdrawal(wallet: WalletRepository, onBack: () -> Unit, onAddMoney: () -> Unit) {
    val lines by remember(wallet) { wallet.observePreviewLines() }.collectAsState(null)
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var result by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    if (result != null) {
        PaymentPanel {
            Text("Demo withdrawal recorded", fontWeight = FontWeight.Bold)
            Text(result.orEmpty())
            Text("No real money was sent.", color = AccountPalette.Muted)
            PaymentPrimary("Back to payments", onClick = onBack)
        }
        return
    }
    PaymentNotice(preview = true)
    val sources = lines
    if (sources == null) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
        return
    }
    if (sources.isEmpty()) {
        PaymentPanel {
            Text("No eligible deposits", fontWeight = FontWeight.Bold)
            Text("Add a demo balance from a test line to try a withdrawal.", color = AccountPalette.Muted)
            PaymentPrimary("Add money", onClick = onAddMoney)
        }
        return
    }
    key(sources.first().accountId) {
        var selected by rememberSaveable { mutableStateOf(sources.first().line.name) }
        var amount by rememberSaveable(selected) { mutableStateOf("") }
        val source = sources.find { it.line.name == selected }
        val minor = walletAmountMinorUnits(amount)
        val invalid = when {
            amount.isEmpty() -> null
            minor == null || minor <= 0 -> "Enter a whole amount from 1 to 1,000,000,000 UGX."
            source != null && minor > source.remaining -> "This exceeds the amount available on this line."
            else -> null
        }
        PaymentPanel {
            Text("Deposit line", fontWeight = FontWeight.Bold)
            Column(Modifier.selectableGroup()) {
                sources.forEach { entry ->
                    DepositOption(entry, entry == source, !busy) {
                        selected = entry.line.name
                        error = null
                    }
                }
            }
            OutlinedTextField(value = amount, onValueChange = { amount = it; error = null },
                label = { Text("Amount (UGX)") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                enabled = source != null && !busy, isError = invalid != null, shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            (invalid ?: error)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        PaymentPrimary("Withdraw demo balance", enabled = source != null && minor != null && minor > 0 && invalid == null && !busy) {
            if (source == null || minor == null || busy || result != null) return@PaymentPrimary
            focus.clearFocus()
            busy = true
            scope.launch {
                try {
                    wallet.withdrawPreview(source.accountId, minor, source.line)
                    result = "${formatUgx(minor / 100.0)} to ${source.line.label}"
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    error = "Withdrawal failed. Check the amount available on your deposit line."
                } finally {
                    busy = false
                }
            }
        }
    }
}

@Composable
private fun DepositOption(entry: PreviewLineBalance, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp)
        .selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RadioButton(selected, onClick = null, enabled = enabled)
        Column {
            Text(entry.line.label, fontWeight = FontWeight.SemiBold)
            Text("${formatUgx(entry.remaining / 100.0)} available", color = AccountPalette.Muted)
        }
    }
}
