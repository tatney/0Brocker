package com.homeapp.data.repository

import com.homeapp.data.model.WalletAccount
import com.homeapp.data.model.WalletTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Synthetic funding sources only. A live payout must use a merchant-confirmed deposit reference. */
enum class PreviewLine(val label: String) {
    LINE_1001("Demo line •• 1001"), LINE_2002("Demo line •• 2002")
}

data class PreviewLineBalance(val accountId: Long, val line: PreviewLine, val remaining: Long)

interface WalletRepository {
    /** Only the offline simulator supports transfers until live collection is connected. */
    val supportsPreviewTransfers: Boolean get() = false
    suspend fun ensurePreviewAccount()
    suspend fun recordPreviewTransfer(accountId: Long,amount: Long,isCredit: Boolean,title: String,meta: String)
    fun observePreviewLines(): Flow<List<PreviewLineBalance>> = flowOf(emptyList())
    suspend fun depositPreview(accountId: Long, amount: Long, line: PreviewLine): Unit =
        error("Demo deposits are unavailable on live accounts.")
    suspend fun withdrawPreview(accountId: Long, amount: Long, line: PreviewLine): Unit =
        error("Demo withdrawals are unavailable on live accounts.")
    fun observePrimaryAccount(): Flow<WalletAccount?>
    suspend fun insertAccount(account: WalletAccount)
    suspend fun updateBalance(accountId: Long, balancePaise: Long)
    fun observeRecentTransactions(limit: Long): Flow<List<WalletTransaction>>
    fun observeAllTransactions(): Flow<List<WalletTransaction>>
    suspend fun insertTransaction(transaction: WalletTransaction)
    suspend fun transactionsCount(): Long
}
