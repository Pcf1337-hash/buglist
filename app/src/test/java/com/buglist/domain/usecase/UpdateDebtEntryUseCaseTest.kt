package com.buglist.domain.usecase

import com.buglist.domain.model.DebtEntry
import com.buglist.domain.model.DebtEntryWithPayments
import com.buglist.domain.model.DebtStatus
import com.buglist.domain.model.Payment
import com.buglist.domain.model.Result
import com.buglist.domain.repository.DebtRepository
import io.mockk.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class UpdateDebtEntryUseCaseTest {
    private val repository = mockk<DebtRepository>()
    private val useCase = UpdateDebtEntryUseCase(repository, TestLedgerTransaction)
    private val entry = DebtEntry(id = 1, personId = 2, amount = 100.0, isOwedToMe = true, date = 1)

    private fun existing(paid: Double, status: DebtStatus) {
        every { repository.getDebtEntryWithPayments(1) } returns flowOf(
            DebtEntryWithPayments.from(entry.copy(status = status),
                if (paid > 0) listOf(Payment(debtEntryId = 1, amount = paid)) else emptyList())
        )
        coEvery { repository.updateDebtEntry(any()) } just Runs
    }

    @Test fun `raising a paid debt reopens its unpaid remainder`() = runTest {
        existing(100.0, DebtStatus.PAID)
        assertTrue(useCase(entry.copy(amount = 150.0, status = DebtStatus.PAID)) is Result.Success)
        coVerify { repository.updateDebtEntry(match { it.status == DebtStatus.PARTIAL && it.amount == 150.0 }) }
    }

    @Test fun `reducing debt below recorded payments is rejected`() = runTest {
        existing(80.0, DebtStatus.PARTIAL)
        assertTrue(useCase(entry.copy(amount = 50.0)) is Result.Error)
        coVerify(exactly = 0) { repository.updateDebtEntry(any()) }
    }

    @Test fun `reducing debt to recorded payments marks it paid`() = runTest {
        existing(80.0, DebtStatus.PARTIAL)
        assertTrue(useCase(entry.copy(amount = 80.0)) is Result.Success)
        coVerify { repository.updateDebtEntry(match { it.status == DebtStatus.PAID }) }
    }

    @Test fun `cancelled status and immutable ownership come from stored entry`() = runTest {
        existing(0.0, DebtStatus.CANCELLED)
        assertTrue(useCase(entry.copy(personId = 99, status = DebtStatus.OPEN)) is Result.Error)
        coVerify(exactly = 0) { repository.updateDebtEntry(any()) }
        assertTrue(useCase(entry.copy(status = DebtStatus.OPEN)) is Result.Success)
        coVerify { repository.updateDebtEntry(match { it.status == DebtStatus.CANCELLED && it.personId == 2L }) }
    }

    @Test fun `invalid and missing entries never write`() = runTest {
        assertTrue(useCase(entry.copy(amount = Double.NaN)) is Result.Error)
        assertTrue(useCase(entry.copy(amount = Double.POSITIVE_INFINITY)) is Result.Error)
        every { repository.getDebtEntryWithPayments(1) } returns flowOf(null)
        assertTrue(useCase(entry) is Result.Error)
        coVerify(exactly = 0) { repository.updateDebtEntry(any()) }
    }

    @Test fun `editing a legacy paid description preserves paid state without inventing payments`() = runTest {
        existing(0.0, DebtStatus.PAID)
        assertTrue(useCase(entry.copy(description = "Corrected note")) is Result.Success)
        coVerify { repository.updateDebtEntry(match {
            it.status == DebtStatus.PAID && it.description == "Corrected note"
        }) }
    }

    @Test fun `editing a legacy paid amount preserves its historical paid semantics`() = runTest {
        existing(0.0, DebtStatus.PAID)
        assertTrue(useCase(entry.copy(amount = 120.0)) is Result.Success)
        coVerify { repository.updateDebtEntry(match { it.status == DebtStatus.PAID && it.amount == 120.0 }) }
    }
}
