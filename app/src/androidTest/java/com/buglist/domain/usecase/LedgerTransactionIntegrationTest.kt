package com.buglist.domain.usecase

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.buglist.data.local.AppDatabase
import com.buglist.data.local.entity.PersonEntity
import com.buglist.data.repository.*
import com.buglist.domain.model.DebtEntry
import com.buglist.domain.model.DebtStatus
import com.buglist.domain.model.Payment
import com.buglist.domain.model.Result
import com.buglist.domain.repository.DebtRepository
import com.buglist.domain.repository.PaymentRepository
import com.buglist.domain.repository.SyncScheduler
import io.mockk.*
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.async
import kotlinx.coroutines.Dispatchers
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.security.SecureRandom

@RunWith(AndroidJUnit4::class)
class LedgerTransactionIntegrationTest {
    private lateinit var db: AppDatabase
    private lateinit var debts: DebtRepositoryImpl
    private lateinit var payments: PaymentRepositoryImpl
    private lateinit var transaction: RoomLedgerTransaction
    private lateinit var scheduler: SyncScheduler

    @Before fun setup() {
        System.loadLibrary("sqlcipher")
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .openHelperFactory(SupportOpenHelperFactory(ByteArray(32).also { SecureRandom().nextBytes(it) }))
            .build()
        scheduler = mockk(relaxed = true)
        debts = DebtRepositoryImpl(db.debtEntryDao(), scheduler)
        payments = PaymentRepositoryImpl(db.paymentDao(), db.debtEntryDao(), scheduler)
        transaction = RoomLedgerTransaction(db)
    }

    @After fun close() { db.close() }

    private suspend fun seed(): List<Long> {
        db.personDao().insert(PersonEntity(id = 1, name = "Ada"))
        return listOf(1L, 2L).map { id ->
            debts.addDebtEntry(DebtEntry(personId = 1, amount = 50.0, isOwedToMe = true, date = id))
        }.also { clearMocks(scheduler) }
    }

    @Test fun secondPaymentFailureRollsBackEveryPaymentAndStatus() = runTest {
        val ids = seed()
        var calls = 0
        val failingPayments = object : PaymentRepository by payments {
            override suspend fun insertPaymentAndUpdateStatus(payment: Payment, newStatus: String): Long {
                if (++calls == 2) throw IllegalStateException("Second payment failed")
                return payments.insertPaymentAndUpdateStatus(payment, newStatus)
            }
        }

        val result = SettleDebtsUseCase(debts, failingPayments, transaction)(1, 100.0, true)

        assertTrue(result is Result.Error)
        assertTrue(db.paymentDao().getAllPayments().isEmpty())
        ids.forEach { assertEquals(DebtStatus.OPEN.name, db.debtEntryDao().getDebtEntryOnce(it)?.status) }
        verify(exactly = 0) { scheduler.afterPaymentChanged(any(), any(), any()) }
    }

    @Test fun successfulSettlementCommitsAndSchedulesOnlyCompleteLedger() = runTest {
        seed()

        assertTrue(SettleDebtsUseCase(debts, payments, transaction)(1, 100.0, true) is Result.Success)

        assertEquals(2, db.paymentDao().getAllPayments().size)
        assertTrue(db.debtEntryDao().getAllDebtEntries().all { it.status == "PAID" })
        verify(exactly = 2) { scheduler.afterPaymentChanged(any(), any(), 1) }
    }

    @Test fun textReplacementFailureRestoresOriginalEntriesAndPayments() = runTest {
        val ids = seed()
        payments.insertPaymentAndUpdateStatus(Payment(debtEntryId = ids.first(), amount = 20.0), "PARTIAL")
        clearMocks(scheduler)
        var calls = 0
        val failingDebts = object : DebtRepository by debts {
            override suspend fun addDebtEntry(debtEntry: DebtEntry): Long {
                if (++calls == 2) throw IllegalStateException("Second entry failed")
                return debts.addDebtEntry(debtEntry)
            }
        }
        val useCase = ImportDebtListUseCase(failingDebts, payments, TagRepositoryImpl(db.tagDao()), transaction)

        assertTrue(useCase(1, "• 01.12.26 | +€ 10,00\n• 02.12.26 | +€ 15,00") is Result.Error)

        assertEquals(ids, db.debtEntryDao().getAllDebtEntries().map { it.id }.sorted())
        assertEquals(20.0, db.paymentDao().getAllPayments().single().amount, 0.001)
        verify(exactly = 0) { scheduler.afterDebtChanged(any(), any()) }
        verify(exactly = 0) { scheduler.afterLocalChange(any()) }
    }

    @Test fun concurrentPaymentsValidateRemainingBalanceInsideTransaction() = runTest {
        val id = seed().first()
        val useCase = AddPartialPaymentUseCase(payments, debts, transaction)

        val first = async(Dispatchers.IO) { useCase(Payment(debtEntryId = id, amount = 40.0)) }
        val second = async(Dispatchers.IO) { useCase(Payment(debtEntryId = id, amount = 40.0)) }
        val results = listOf(first.await(), second.await())

        assertEquals(1, results.count { it is Result.Success })
        assertEquals(1, results.count { it is Result.Error })
        assertEquals(40.0, db.paymentDao().getTotalPaidForDebtEntry(id), 0.001)
    }

    @Test fun editingThenMarkingPaidUsesFreshRemainder() = runTest {
        val id = seed().first()
        assertTrue(AddPartialPaymentUseCase(payments, debts, transaction)(
            Payment(debtEntryId = id, amount = 20.0)) is Result.Success)
        assertTrue(UpdateDebtEntryUseCase(debts, transaction)(DebtEntry(
            id = id, personId = 1, amount = 80.0, isOwedToMe = true, date = 1)) is Result.Success)

        assertTrue(MarkDebtAsPaidUseCase(payments, debts, transaction)(id) is Result.Success)

        assertEquals(80.0, db.paymentDao().getTotalPaidForDebtEntry(id), 0.001)
        assertEquals("PAID", db.debtEntryDao().getDebtEntryOnce(id)?.status)
    }

    @Test fun outerFailureRollsBackSuccessfulNestedOperationAndDiscardsNotifications() = runTest {
        val id = seed().first()
        try {
            transaction.run {
                assertTrue(AddPartialPaymentUseCase(payments, debts, transaction)(
                    Payment(debtEntryId = id, amount = 20.0)) is Result.Success)
                throw IllegalStateException("Later operation failed")
            }
        } catch (_: IllegalStateException) {
            // Expected: even a completed nested use case belongs to the outer commit.
        }

        assertEquals(0.0, db.paymentDao().getTotalPaidForDebtEntry(id), 0.001)
        assertEquals("OPEN", db.debtEntryDao().getDebtEntryOnce(id)?.status)
        verify(exactly = 0) { scheduler.afterPaymentChanged(any(), any(), any()) }
    }

    @Test fun failedNotificationCannotTurnCommittedPaymentIntoError() = runTest {
        val id = seed().first()
        every { scheduler.afterPaymentChanged(any(), any(), any()) } throws IllegalStateException("Notification failure")

        val result = AddPartialPaymentUseCase(payments, debts, transaction)(
            Payment(debtEntryId = id, amount = 20.0))

        assertTrue(result is Result.Success)
        assertEquals(20.0, db.paymentDao().getTotalPaidForDebtEntry(id), 0.001)
    }
}
