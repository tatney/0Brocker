package com.homeapp

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.homeapp.data.cloud.CloudWalletRepository
import com.homeapp.data.database.SeedData
import com.homeapp.data.repository.PreviewLine.LINE_1001
import com.homeapp.data.repository.PreviewLine.LINE_2002
import com.homeapp.data.repository.WalletRepositoryImpl
import com.homeapp.db.HomeAppDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.*

class WithdrawalTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    private val db = HomeAppDatabase(driver)
    private val q = db.homeAppDatabaseQueries
    private val repo = WalletRepositoryImpl(db)

    @BeforeTest fun prepare() = runBlocking {
        HomeAppDatabase.Schema.create(driver)
        SeedData.seed(db)
        SeedData.ensureTestAccount(db)
        q.upsertSession(1, 2, "", "tester@0brocker.app", "", 0, 1)
        repo.ensurePreviewAccount()
    }

    @AfterTest fun close() = driver.close()

    @Test fun liveAccountsCannotRecordDemoDepositsOrWithdrawals() = runBlocking<Unit> {
        val cloud = CloudWalletRepository()
        assertTrue(cloud.observePreviewLines().first().isEmpty())
        assertFailsWith<IllegalStateException> { cloud.depositPreview(2, 100, LINE_1001) }
        assertFailsWith<IllegalStateException> { cloud.withdrawPreview(2, 100, LINE_1001) }
    }

    @Test fun aCreditLabelIsNotProofOfDepositAndAnUnusedLineIsRejected() = runBlocking<Unit> {
        repo.recordPreviewTransfer(2, 50000, true, "Added to Hive Cash", "From ${LINE_1001.label}")
        assertTrue(repo.observePreviewLines().first().isEmpty())
        assertFailsWith<IllegalArgumentException> { repo.withdrawPreview(2, 100, LINE_1001) }
        repo.depositPreview(2, 40000, LINE_1001)
        assertFailsWith<IllegalArgumentException> { repo.withdrawPreview(2, 100, LINE_2002) }
        assertFailsWith<IllegalArgumentException> { repo.withdrawPreview(2, 40100, LINE_1001) }
        assertEquals(90000, repo.observePrimaryAccount().first()!!.balancePaise)
        assertEquals(40000, repo.observePreviewLines().first().single().remaining)
        assertEquals(2, repo.observeAllTransactions().first().size)
    }

    @Test fun perLineCapIsAtomicAcrossDepositsRestartsAndSpending() = runBlocking {
        repo.depositPreview(2, 20000, LINE_1001)
        repo.depositPreview(2, 30000, LINE_2002)
        repo.depositPreview(2, 40000, LINE_1001)
        val reopened = WalletRepositoryImpl(db)
        assertEquals(listOf(60000L, 30000L), reopened.observePreviewLines().first().map { it.remaining })
        assertFailsWith<IllegalArgumentException> { reopened.withdrawPreview(2, 60100, LINE_1001) }
        assertEquals(3, reopened.observeAllTransactions().first().size)
        reopened.withdrawPreview(2, 50000, LINE_1001)
        val debit = reopened.observeAllTransactions().first().single { !it.isCredit }
        assertEquals(50000, debit.amountPaise)
        assertContains(debit.meta, LINE_1001.label)
        reopened.recordPreviewTransfer(2, 25000, false, "Send", "Demo")
        assertFailsWith<IllegalArgumentException> { reopened.withdrawPreview(2, 10000, LINE_2002) }
        reopened.withdrawPreview(2, 5000, LINE_2002)
        assertEquals(LINE_1001, reopened.observePreviewLines().first().single().line)
        reopened.withdrawPreview(2, 10000, LINE_1001)
        assertTrue(reopened.observePreviewLines().first().isEmpty())
        assertEquals(0, reopened.observePrimaryAccount().first()!!.balancePaise)
    }

    @Test fun balanceAdjustmentsCannotRestoreSpentDepositLimits() = runBlocking<Unit> {
        repo.depositPreview(2, 30000, LINE_1001)
        repo.updateBalance(2, 5000)
        repo.updateBalance(2, 30000)
        assertEquals(5000, repo.observePreviewLines().first().single().remaining)
        assertFailsWith<IllegalArgumentException> { repo.withdrawPreview(2, 6000, LINE_1001) }
    }

    @Test fun rejectStaleAccountAndInvalidAmounts() = runBlocking<Unit> {
        repo.depositPreview(2, 30000, LINE_1001)
        for (amount in listOf(-100L, 0L, 99L, 100_000_000_100L)) {
            assertFailsWith<IllegalArgumentException> { repo.withdrawPreview(2, amount, LINE_1001) }
            assertFailsWith<IllegalArgumentException> { repo.depositPreview(2, amount, LINE_1001) }
        }
        q.upsertSession(1, 1, "", "", "", 0, 1)
        assertTrue(repo.observePreviewLines().first().isEmpty())
        assertFailsWith<IllegalArgumentException> { repo.withdrawPreview(2, 100, LINE_1001) }
        assertEquals(30000, q.walletById(2).executeAsOne().balance_paise)
    }

    @Test fun upgradePreservesHistoryWithoutAuthorisingOldCredits() = runBlocking {
        repo.recordPreviewTransfer(2, 90000, true, "Existing credit", "Legacy top-up")
        val before = repo.observeAllTransactions().first()
        driver.execute(null, "DROP TABLE preview_deposits", 0)
        HomeAppDatabase.Schema.migrate(driver, 14, 15)
        assertEquals(before, repo.observeAllTransactions().first())
        assertEquals(90000, repo.observePrimaryAccount().first()!!.balancePaise)
        assertTrue(repo.observePreviewLines().first().isEmpty())
    }
}
