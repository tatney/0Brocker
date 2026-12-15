package com.homeapp.features.payments

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.homeapp.features.property.StorefrontHeader

/** The storefront and legacy wallet entry points share one Payments hub. */
@Composable
@Suppress("UNUSED_PARAMETER")
fun PaymentsStorefrontScreen(
    modifier: Modifier = Modifier, walletMode: Boolean = false,
    onCash: () -> Unit = {}, onPaymentsPage: () -> Unit = {},
    onAddMoney: () -> Unit = {}, onSendMoney: () -> Unit = {}, onViewAll: () -> Unit = {},
    onHome: () -> Unit = {}, onProperty: () -> Unit = {}, onServices: () -> Unit = {},
    onChat: () -> Unit = {}, onProfile: () -> Unit = {}, onSaved: () -> Unit = {},
    viewModel: PaymentsViewModel = viewModel { PaymentsViewModel() },
) {
    Column(modifier.fillMaxSize()) {
        StorefrontHeader(onChat, onProfile, onSaved)
        PaymentsHubScreen(Modifier.weight(1f), onAddMoney, onSendMoney, onViewAll, viewModel)
    }
}
