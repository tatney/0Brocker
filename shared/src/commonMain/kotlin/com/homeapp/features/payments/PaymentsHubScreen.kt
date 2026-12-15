package com.homeapp.features.payments

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.homeapp.core.theme.*

@Composable
fun PaymentsHubScreen(
    modifier: Modifier = Modifier,
    onAddMoney: () -> Unit = {},
    onSendMoney: () -> Unit = {},
    onViewAll: () -> Unit = {},
    viewModel: PaymentsViewModel = viewModel { PaymentsViewModel() },
    onBack: (() -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsState()
    var showRent by rememberSaveable { mutableStateOf(false) }
    HiveBrandTheme {
        if (showRent) AlertDialog(onDismissRequest = { showRent = false },
            title = { Text("Rent payments") },
            text = { Text("Rent collection is not available yet. It needs a linked tenancy and a connected landlord payment account. Paying for another tenant will use their tenancy reference and record you as the payer.") },
            confirmButton = { TextButton(onClick = { showRent = false }) { Text("Got it") } })
        Surface(modifier.fillMaxSize(), color = AccountPalette.Page) {
            Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.TopCenter) {
                LazyColumn(Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                    contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    item { PaymentHeading("Payments", onBack) }
                    item {
                        Text("Wallet, transfers and your payment activity", color = AccountPalette.Muted,
                            style = MaterialTheme.typography.bodyMedium)
                    }
                    item {
                        Surface(color = HiveBrand.Plum, shape = RoundedCornerShape(24.dp)) {
                            Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Your wallet", color = Color.White, style = MaterialTheme.typography.titleMedium)
                                Text(state.account?.formatBalance() ?: if (viewModel.previewTransfers) "UGX 0" else "Not active yet",
                                    color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                                Text(if (viewModel.previewTransfers) "Demo balance" else "A home for your balance once payments are enabled",
                                    color = HiveBrand.OnPlum, style = MaterialTheme.typography.bodyMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Button(onClick = onAddMoney, modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = HiveBrand.Gold, contentColor = HiveBrand.Plum)) { Text("Add money") }
                                    OutlinedButton(onClick = onSendMoney, modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, HiveBrand.OnPlum),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)) { Text("Send money") }
                                }
                            }
                        }
                    }
                    item { PaymentNotice(viewModel.previewTransfers) }
                    item {
                        PaymentPanel {
                            Text("Manage payments", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            PaymentMenuRow("Payment history", "View incoming and outgoing activity", onViewAll)
                            HorizontalDivider(color = AccountPalette.Border)
                            PaymentMenuRow("Pay rent", "Coming soon", { showRent = true })
                        }
                    }
                    item {
                        PaymentPanel {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Recent activity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                TextButton(onClick = onViewAll) { Text("View all") }
                            }
                            if (state.transactions.isEmpty()) {
                                Text("No payment activity yet", fontWeight = FontWeight.Medium)
                                Text("Completed wallet activity will appear here.", color = AccountPalette.Muted)
                            } else state.transactions.take(3).forEach { PaymentTransactionRow(it) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentMenuRow(title: String, subtitle: String, onClick: () -> Unit) {
    Surface(onClick = onClick, color = AccountPalette.Surface, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp)) {
        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = AccountPalette.Muted)
            }
            Text("\u203a", Modifier.padding(12.dp), style = MaterialTheme.typography.titleLarge)
        }
    }
}
