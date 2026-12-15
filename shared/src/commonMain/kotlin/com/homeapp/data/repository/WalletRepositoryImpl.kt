package com.homeapp.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.homeapp.data.model.WalletAccount
import com.homeapp.data.model.WalletTransaction
import com.homeapp.db.HomeAppDatabase
import com.homeapp.db.Wallet_transactions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class WalletRepositoryImpl(
    private val db: HomeAppDatabase,
) : WalletRepository {
    override val supportsPreviewTransfers = true

    private val queries get() = db.homeAppDatabaseQueries

    override suspend fun ensurePreviewAccount() { db.transaction {val user=queries.selectActiveSession().executeAsOneOrNull()?.takeIf{it.is_onboarded==1L}?.user_id ?: return@transaction;if(queries.selectPrimaryAccount().executeAsOneOrNull()==null) queries.insertAccount(user,user,0,"UGX","","","Preview wallet")}}
    override fun observePreviewLines(): Flow<List<PreviewLineBalance>> =
        queries.activePreviewDeposits().asFlow().mapToList(Dispatchers.Default).map { deposits ->
            deposits.groupBy { it.line_key }.map { (key, rows) ->
                PreviewLineBalance(rows.first().account_id, PreviewLine.valueOf(key), rows.sumOf { it.remaining_paise })
            }
        }

    override suspend fun depositPreview(accountId: Long, amount: Long, line: PreviewLine) =
        transfer(accountId, amount, true, "Added to Hive Cash", "From ${line.label}", line)

    override suspend fun withdrawPreview(accountId: Long, amount: Long, line: PreviewLine) =
        transfer(accountId, amount, false, "Withdrawal from Hive Cash", "To ${line.label}", line)

    override suspend fun recordPreviewTransfer(accountId: Long, amount: Long, isCredit: Boolean, title: String, meta: String) =
        transfer(accountId, amount, isCredit, title, meta, null)

    private fun transfer(accountId: Long, amount: Long, isCredit: Boolean, title: String, meta: String, line: PreviewLine?) {
        require(amount in 1..100_000_000_000L && amount % 100L == 0L) { "Enter a valid whole UGX amount." }
        require(title.length in 1..120 && meta.length <= 200)
        db.transaction {
            val user = queries.selectActiveSession().executeAsOneOrNull()?.takeIf { it.is_onboarded == 1L }
                ?.user_id ?: error("Sign in to use the test wallet")
            val account = queries.walletById(accountId).executeAsOneOrNull() ?: error("Wallet unavailable")
            require(account.user_id == user) { "Wallet belongs to another account" }
            require(isCredit || account.balance_paise >= amount) { "Insufficient balance" }
            require(!isCredit || account.balance_paise <= Long.MAX_VALUE - amount) { "Balance limit exceeded" }

            val id = queries.nextWalletTransactionId().executeAsOne()
            if (!isCredit) consumeDeposits(accountId, amount, line)
            queries.updateAccountBalance(account.balance_paise + if (isCredit) amount else -amount, accountId)
            queries.insertTransaction(id, accountId, title, meta, amount, if (isCredit) 1 else 0,
                com.homeapp.core.time.currentTimeEpochSeconds())
            if (isCredit && line != null) queries.insertPreviewDeposit(id, accountId, line.name, amount)
        }
    }

    // Run inside the balance transaction. Ordinary spending consumes the oldest deposits first.
    private fun consumeDeposits(accountId: Long, amount: Long, line: PreviewLine?) {
        var needed = amount
        for (deposit in queries.unspentPreviewDeposits(accountId).executeAsList()) {
            if (line != null && deposit.line_key != line.name) continue
            val used = minOf(needed, deposit.remaining_paise)
            queries.setPreviewDepositRemaining(deposit.remaining_paise - used, deposit.transaction_id)
            needed -= used
            if (needed == 0L) break
        }
        // Reject the entire withdrawal, including partial consumption, if the selected line falls short.
        require(line == null || needed == 0L) { "This amount is unavailable on the selected deposit line." }
    }

    override fun observePrimaryAccount(): Flow<WalletAccount?> =
        queries.selectPrimaryAccount().asFlow().mapToOneOrNull(Dispatchers.Default).map { row ->
            row?.let {
                WalletAccount(
                    id = it.id,
                    userId = it.user_id,
                    balancePaise = it.balance_paise,
                    currency = it.currency,
                    cardLast4 = it.card_last4,
                    cardType = it.card_type,
                    cardName = it.card_name,
                )
            }
        }

    override suspend fun insertAccount(account: WalletAccount) {
        queries.insertAccount(
            id = account.id,
            user_id = account.userId,
            balance_paise = account.balancePaise,
            currency = account.currency,
            card_last4 = account.cardLast4,
            card_type = account.cardType,
            card_name = account.cardName,
        )
    }

    override suspend fun updateBalance(accountId: Long, balancePaise: Long) {
        require(balancePaise >= 0)
        db.transaction {
            val account = queries.selectPrimaryAccount().executeAsOneOrNull()
            require(account != null && account.id == accountId) { "Wallet unavailable" }
            if (account.balance_paise > balancePaise) {
                consumeDeposits(accountId, account.balance_paise - balancePaise, null)
            }
            queries.updateAccountBalance(balancePaise, accountId)
        }
    }

    override suspend fun transactionsCount(): Long =
        queries.transactionCount().executeAsOne()

    override fun observeRecentTransactions(limit: Long): Flow<List<WalletTransaction>> =
        queries.recentTransactions(limit).asFlow().mapToList(Dispatchers.Default).map { rows ->
            rows.map { it.toDomain() }
        }

    override fun observeAllTransactions(): Flow<List<WalletTransaction>> =
        queries.selectAllTransactions().asFlow().mapToList(Dispatchers.Default).map { rows ->
            rows.map { it.toDomain() }
        }

    override suspend fun insertTransaction(transaction: WalletTransaction) {
        queries.insertTransaction(
            id = transaction.id,
            account_id = transaction.accountId,
            title = transaction.title,
            meta = transaction.meta,
            amount_paise = transaction.amountPaise,
            is_credit = if (transaction.isCredit) 1L else 0L,
            created_at_epoch = transaction.createdAtEpoch,
        )
    }

    private fun Wallet_transactions.toDomain() = WalletTransaction(
        id = id,
        accountId = account_id,
        title = title,
        meta = meta,
        amountPaise = amount_paise,
        isCredit = is_credit == 1L,
        createdAtEpoch = created_at_epoch,
    )
}
