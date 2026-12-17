package com.homeapp.features.payments

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.homeapp.core.theme.*
import com.homeapp.core.time.formatRelativeAge
import com.homeapp.data.AppContainer
import com.homeapp.data.model.WalletTransaction

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionsScreen(onBack: () -> Unit,
    viewModel: TransactionsViewModel = viewModel(key=com.homeapp.features.payments.security.paymentViewModelKey("Transactions")) { TransactionsViewModel() }) {
    val all by viewModel.transactions.collectAsState()
    val selected by viewModel.selectedFilter.collectAsState()
    val transactions = remember(selected, all) { viewModel.applyFilter(all) }
    HiveBrandTheme {
        Surface(Modifier.fillMaxSize(), color = AccountPalette.Page, contentColor = MaterialTheme.colorScheme.onSurface) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(Modifier.widthIn(max = 680.dp).fillMaxWidth(), contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    item { PaymentPageHeading("Payment history", onBack) }
                    item {
                        Text("Your recorded wallet activity", color = AccountPalette.Muted)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TransactionFilter.entries.forEach { filter ->
                                FilterChip(selected = selected == filter, onClick = { viewModel.selectFilter(filter) }, label = { Text(filter.label) })
                            }
                        }
                    }
                    item { PaymentNotice(AppContainer.walletRepository.supportsPreviewTransfers) }
                    if (transactions.isEmpty()) item {
                        PaymentPanel {
                            Text(if (all.isEmpty()) "No payment activity yet" else "No matching activity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(if (all.isEmpty()) "Your recorded payments will appear here."
                                else "Try All to see your other transactions.", color = AccountPalette.Muted)
                            if (all.isNotEmpty()) TextButton(onClick = { viewModel.selectFilter(TransactionFilter.ALL) }) { Text("Show all") }
                            TextButton(onClick = onBack) { Text("Back to payments") }
                        }
                    } else items(transactions, key = { it.id }) { tx -> PaymentPanel { PaymentTransactionRow(tx) } }
                }
            }
        }
    }
}

@Composable
internal fun PaymentTransactionRow(tx: WalletTransaction) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(tx.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge)
        if (tx.meta.isNotBlank()) Text(tx.meta, style = MaterialTheme.typography.bodySmall, color = AccountPalette.Muted)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (tx.isCredit) "Incoming" else "Outgoing", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = AccountPalette.Muted)
            Text(tx.formatAmount(), fontWeight = FontWeight.Bold)
        }
        Text(formatRelativeAge(tx.createdAtEpoch), color = AccountPalette.Muted, style = MaterialTheme.typography.labelSmall)
    }
}
