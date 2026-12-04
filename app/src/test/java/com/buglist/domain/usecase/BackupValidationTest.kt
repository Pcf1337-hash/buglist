package com.buglist.domain.usecase

import com.buglist.data.backup.*
import org.junit.Test

class BackupValidationTest {
    private val payload = BackupPayload(
        persons = listOf(PersonBackup(id = 1, name = "Ada", createdAt = 1)),
        debtEntries = listOf(DebtEntryBackup(id = 1, personId = 1, amount = 50.0,
            isOwedToMe = true, date = 1, createdAt = 1))
    )

    @Test fun `valid legacy backup is accepted`() { validateBackupPayload(payload) }
    @Test fun `empty backup remains supported`() { validateBackupPayload(BackupPayload()) }
    @Test(expected = IllegalArgumentException::class)
    fun `missing parent is rejected`() { validateBackupPayload(payload.copy(persons = emptyList())) }
    @Test(expected = IllegalArgumentException::class)
    fun `duplicate IDs are rejected`() { validateBackupPayload(payload.copy(persons = payload.persons + payload.persons)) }
    @Test(expected = IllegalArgumentException::class)
    fun `orphan payment is rejected`() { validateBackupPayload(payload.copy(payments = listOf(
        PaymentBackup(id = 1, debtEntryId = 9, amount = 1.0, date = 1)))) }
    @Test(expected = IllegalArgumentException::class)
    fun `non finite amount is rejected`() { validateBackupPayload(payload.copy(debtEntries = listOf(
        payload.debtEntries.single().copy(amount = Double.NaN)))) }
    @Test(expected = IllegalArgumentException::class)
    fun `unknown future schema cannot replace existing data`() { validateBackupPayload(payload.copy(schemaVersion = 10)) }
}
