package com.homeapp.features.payments

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.homeapp.core.theme.*
import com.homeapp.data.model.WalletAccount
import com.homeapp.data.model.formatUgx
import com.homeapp.data.repository.PreviewLine

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WalletTransferForm(
    sending: Boolean, account: WalletAccount?, preview: Boolean,
    amount: Long, recipient: String = "", busy: Boolean, done: Boolean, error: String?, canSubmit: Boolean,
    onAmount: (String) -> Unit, onRecipient: (String) -> Unit = {},
    onSubmit: () -> Unit, onBack: () -> Unit, onDone: () -> Unit,
    depositLine: PreviewLine? = null, onDepositLine: (PreviewLine) -> Unit = {},
) {
    val title = if (sending) "Send money" else "Add money"
    HiveBrandTheme {
        Surface(Modifier.fillMaxSize(), color = AccountPalette.Page, contentColor = MaterialTheme.colorScheme.onSurface) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 680.dp).fillMaxWidth().imePadding()
                    .verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    PaymentPageHeading(title, onBack)
                    if (done) {
                        PaymentPanel {
                            Text("Demo transaction recorded", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text(if (sending) "Your test balance has been reduced. No recipient received real money."
                                else "Your test balance has been updated. No money was charged.", color = AccountPalette.Muted)
                            PaymentPrimary("Back to payments", onClick = onDone)
                        }
                    } else {
                        PaymentPanel {
                            Text(if (preview) "Demo balance" else "Your wallet", color = AccountPalette.Muted)
                            Text(account?.formatBalance() ?: if (preview) "Wallet unavailable" else "Not active yet",
                                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        }
                        PaymentNotice(preview)
                        if (!sending) {
                            PaymentPanel {
                                Text("Deposit line", fontWeight = FontWeight.Bold)
                                if (preview) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PreviewLine.entries.forEach { line ->
                                            FilterChip(selected = line == depositLine, onClick = { onDepositLine(line) },
                                                enabled = !busy, label = { Text(line.label) })
                                        }
                                    }
                                }
                                Text("You can only withdraw the unspent amount to the mobile money line you deposited from.",
                                    color = AccountPalette.Muted, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        PaymentPanel {
                            Text(if (sending) "Transfer details" else "Choose an amount", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (sending) {
                                OutlinedTextField(value = recipient, onValueChange = onRecipient,
                                    label = { Text(if (preview) "Demo recipient" else "Recipient") },
                                    placeholder = { Text(if (preview) "Enter a test name" else "Recipient lookup coming soon") },
                                    enabled = preview && !busy, singleLine = true, modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp), supportingText = {
                                        Text(if (preview) "This records a local simulation only." else "Verified Hive ID lookup will be available when transfers launch.", color = AccountPalette.Muted) })
                            }
                            OutlinedTextField(value = if (amount > 0) (amount / 100).toString() else "",
                                onValueChange = onAmount, modifier = Modifier.fillMaxWidth(), singleLine = true,
                                enabled = !busy, label = { Text("Amount (UGX)") }, placeholder = { Text("0") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                quickAmountsPaise.forEach { value ->
                                    FilterChip(selected = amount == value, onClick = { onAmount((value / 100).toString()) },
                                        enabled = !busy, label = { Text(formatUgx(value / 100.0)) })
                                }
                            }
                        }
                        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                        if (preview) {
                            PaymentPrimary(if (busy) "Recording..." else if (sending) "Send demo balance" else "Add demo balance",
                                enabled = canSubmit && account != null && !busy, onClick = onSubmit)
                        } else {
                            Text(if (sending) "Sending will be enabled after payment setup is complete." else "Top-ups will be enabled after payment setup is complete.",
                                color = AccountPalette.Muted, style = MaterialTheme.typography.bodyMedium)
                            PaymentPrimary("Back to payments", onClick = onBack)
                        }
                    }
                }
            }
        }
    }
}
