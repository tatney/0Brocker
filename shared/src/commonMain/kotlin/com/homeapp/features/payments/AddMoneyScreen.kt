package com.homeapp.features.payments

import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun AddMoneyScreen(onBack: () -> Unit, onDone: () -> Unit,
    viewModel: AddMoneyViewModel = viewModel(key=com.homeapp.features.payments.security.paymentViewModelKey("AddMoney")) { AddMoneyViewModel() }) {
    val state by viewModel.ui.collectAsState()
    val account by viewModel.account.collectAsState()
    WalletTransferForm(sending = false, account = account, preview = viewModel.previewTransfers,
        amount = state.amountPaise, busy = state.isBusy, done = state.isDone, error = state.error,
        canSubmit = state.canSubmit, onAmount = viewModel::onAmountChange,
        depositLine = state.line, onDepositLine = viewModel::selectLine,
        onSubmit = viewModel::addMoney, onBack = onBack, onDone = onDone)
}
