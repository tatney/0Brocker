package com.homeapp.features.payments

import androidx.compose.runtime.Composable

/** Backward-compatible wallet shortcut into Payments, without a separate rewards balance. */
@Composable
@Suppress("UNUSED_PARAMETER")
fun RewardsWalletScreen(onBack: () -> Unit, onAddMoney: () -> Unit, onTransactions: () -> Unit,
    onSendMoney: () -> Unit = {}, onPayments: () -> Unit = {}, onProperty: () -> Unit = {},
    onServices: () -> Unit = {}, onChat: () -> Unit = {}, onProfile: () -> Unit = {}, onSaved: () -> Unit = {}) {
    PaymentsHubScreen(onAddMoney = onAddMoney, onSendMoney = onSendMoney, onViewAll = onTransactions, onBack = onBack)
}
