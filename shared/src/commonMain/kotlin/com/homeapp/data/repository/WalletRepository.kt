package com.homeapp.data.repository

import com.homeapp.data.model.WalletAccount
import com.homeapp.data.model.WalletTransaction
import kotlinx.coroutines.flow.Flow

interface WalletRepository {
    /** Only the offline simulator supports transfers until live collection is connected. */
    val supportsPreviewTransfers: Boolean get() = false
    suspend fun ensurePreviewAccount()
    suspend fun recordPreviewTransfer(accountId: Long,amount: Long,isCredit: Boolean,title: String,meta: String)
    fun observePrimaryAccount(): Flow<WalletAccount?>
    suspend fun insertAccount(account: WalletAccount)
    suspend fun updateBalance(accountId: Long, balancePaise: Long)
    fun observeRecentTransactions(limit: Long): Flow<List<WalletTransaction>>
    fun observeAllTransactions(): Flow<List<WalletTransaction>>
    suspend fun insertTransaction(transaction: WalletTransaction)
    suspend fun transactionsCount(): Long
}
