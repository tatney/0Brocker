package com.homeapp.features.payments

import com.homeapp.core.time.currentTimeEpochSeconds

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.homeapp.data.AppContainer
import com.homeapp.data.model.WalletAccount
import com.homeapp.data.model.WalletTransaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SendMoneyUiState(
    val recipient: String = "",
    val amountPaise: Long = 0L,
    val isBusy: Boolean = false,
    val error: String? = null,
    val isDone: Boolean = false,
) {
    val canSubmit: Boolean
        get() = recipient.isNotBlank() && amountPaise > 0 && !isBusy
}

class SendMoneyViewModel : ViewModel() {

    private val repo = AppContainer.walletRepository
    val previewTransfers = repo.supportsPreviewTransfers
    init { viewModelScope.launch { repo.ensurePreviewAccount() } }

    val account: StateFlow<WalletAccount?> =
        repo.observePrimaryAccount()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _ui = MutableStateFlow(SendMoneyUiState())
    val ui: StateFlow<SendMoneyUiState> = _ui.asStateFlow()

    fun onRecipientChange(value: String) = _ui.update { it.copy(recipient = value.take(40), error = null) }

    fun onAmountChange(rupeesText: String) {
        val amount = walletAmountMinorUnits(rupeesText)
        _ui.update { it.copy(amountPaise = amount ?: 0L,
            error = if (amount == null) "Enter a whole UGX amount up to 1,000,000,000." else null) }
    }

    fun send() {
        val state = _ui.value
        if(state.isBusy || state.isDone) return
        if (state.recipient.isBlank()) {
            _ui.update { it.copy(error = "Enter the test recipient") }
            return
        }
        if (state.amountPaise <= 0) {
            _ui.update { it.copy(error = "Enter an amount") }
            return
        }
        if (!previewTransfers) {
            _ui.update { it.copy(error = "Sending money is not available yet. No money was moved.") }
            return
        }
        val current = account.value ?: run {
            _ui.update { it.copy(error = "Wallet is unavailable. Go back and reopen Send money.") }
            return
        }
        if (state.amountPaise > current.balancePaise) {
            _ui.update { it.copy(error = "Insufficient balance") }
            return
        }
        _ui.update { it.copy(isBusy = true, error = null) }
        viewModelScope.launch {
            runCatching {repo.recordPreviewTransfer(current.id,state.amountPaise,false,"Sent to ${state.recipient}","Preview transfer")}
              .onFailure {failure -> _ui.update{it.copy(isBusy=false,error=failure.message?:"Transfer failed")};return@launch}
            _ui.update { it.copy(isBusy = false, isDone = true) }
        }
    }

    fun dismissError() = _ui.update { it.copy(error = null) }
}
