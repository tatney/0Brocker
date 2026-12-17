package com.homeapp.features.payments

import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun SendMoneyScreen(onBack: () -> Unit, onDone: () -> Unit,
    viewModel: SendMoneyViewModel = viewModel(key=com.homeapp.features.payments.security.paymentViewModelKey("SendMoney")) { SendMoneyViewModel() }) {
    val state by viewModel.ui.collectAsState()
    val account by viewModel.account.collectAsState()
    WalletTransferForm(sending = true, account = account, preview = viewModel.previewTransfers,
        amount = state.amountPaise, recipient = state.recipient, busy = state.isBusy, done = state.isDone,
        error = state.error, canSubmit = state.canSubmit, onAmount = viewModel::onAmountChange,
        onRecipient = viewModel::onRecipientChange, onSubmit = viewModel::send, onBack = onBack, onDone = onDone)
}
