package com.buglist.domain.usecase

import com.buglist.domain.model.DebtEntry
import com.buglist.domain.model.DebtStatus
import com.buglist.domain.model.Result
import com.buglist.domain.repository.DebtRepository
import com.buglist.domain.repository.LedgerTransaction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject

/**
 * Use case for updating an existing debt entry.
 *
 * Recomputes payment status from the recorded payments when changing the amount.
 * Cancelled entries remain cancelled. The id and personId are immutable.
 *
 * Validation rules:
 * - Entry id must be > 0 (existing entry).
 * - Amount must be > 0.
 * - Amount must not exceed 999,999.99.
 * - Date must be > 0.
 */
class UpdateDebtEntryUseCase @Inject constructor(
    private val debtRepository: DebtRepository,
    private val transaction: LedgerTransaction
) {
    suspend operator fun invoke(debtEntry: DebtEntry): Result<Unit> {
        if (debtEntry.id <= 0) {
            return Result.Error("Entry id must be valid for an update")
        }
        if (!debtEntry.amount.isFinite() || debtEntry.amount <= 0.0) {
            return Result.Error("Amount must be greater than 0")
        }
        if (debtEntry.amount > 999_999.99) {
            return Result.Error("Amount must not exceed 999,999.99")
        }
        if (debtEntry.date <= 0) {
            return Result.Error("A valid date must be provided")
        }
        return try {
            transaction.run {
                val current = debtRepository.getDebtEntryWithPayments(debtEntry.id).firstOrNull()
                    ?: return@run Result.Error("Debt entry not found")
                if (debtEntry.personId != current.entry.personId) {
                    return@run Result.Error("The person of an existing debt cannot be changed")
                }
                if (debtEntry.amount + 0.001 < current.totalPaid) {
                    return@run Result.Error("Amount must not be less than the payments already recorded")
                }
                val status = when {
                    current.entry.status == DebtStatus.CANCELLED -> DebtStatus.CANCELLED
                    // Early versions could mark an entry paid without creating a
                    // payment row. Preserve that historical terminal state.
                    current.entry.status == DebtStatus.PAID && current.payments.isEmpty() -> DebtStatus.PAID
                    debtEntry.amount - current.totalPaid < 0.001 -> DebtStatus.PAID
                    current.totalPaid > 0.0 -> DebtStatus.PARTIAL
                    else -> DebtStatus.OPEN
                }
                debtRepository.updateDebtEntry(debtEntry.copy(
                    status = status,
                    createdAt = current.entry.createdAt,
                    syncSerial = current.entry.syncSerial
                ))
                Result.Success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.Error("Failed to update debt: ${e.message}", e)
        }
    }
}
