package com.buglist.domain.usecase

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.buglist.data.backup.BackupPayload
import com.buglist.data.backup.PersonBackup
import com.buglist.data.local.AppDatabase
import com.buglist.data.local.dao.DividerDao
import com.buglist.data.local.entity.PersonEntity
import com.buglist.domain.model.Result
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.security.SecureRandom

/** Proves replacement rollback against a real encrypted database, not mocked transactions. */
@RunWith(AndroidJUnit4::class)
class BackupRestoreTransactionTest {
    private lateinit var db: AppDatabase
    private lateinit var context: Context

    @Before fun setup() {
        System.loadLibrary("sqlcipher")
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .openHelperFactory(SupportOpenHelperFactory(ByteArray(32).also { SecureRandom().nextBytes(it) }))
            .build()
    }

    @After fun close() { db.close() }

    private fun useCase(dividers: DividerDao = db.dividerDao()) = ImportEncryptedBackupUseCase(
        db, db.personDao(), db.debtEntryDao(), db.paymentDao(), db.tagDao(), dividers, context
    )

    private val backup = BackupPayload(persons = listOf(
        PersonBackup(id = 2, name = "Restored", createdAt = 1)
    ))

    @Test fun failedFinalInsertPreservesOriginalData() = runTest {
        db.personDao().insert(PersonEntity(id = 1, name = "Original"))
        val failingDao = mockk<DividerDao>()
        coEvery { failingDao.insertAll(any()) } throws IllegalStateException("Simulated disk failure")

        assertTrue(useCase(failingDao).applyBackup(backup) is Result.Error)

        val people = db.personDao().getAllPersonsSnapshot()
        assertEquals(listOf("Original"), people.map { it.name })
        assertEquals(1L, people.single().id)
    }

    @Test fun successfulRestoreReplacesOriginalData() = runTest {
        db.personDao().insert(PersonEntity(id = 1, name = "Original"))

        assertTrue(useCase().applyBackup(backup) is Result.Success)

        assertEquals(listOf("Restored"), db.personDao().getAllPersonsSnapshot().map { it.name })
    }
}
