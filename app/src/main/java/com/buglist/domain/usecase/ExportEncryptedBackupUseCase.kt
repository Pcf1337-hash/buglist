package com.buglist.domain.usecase

import android.content.Context
import com.buglist.data.backup.BackupCrypto
import com.buglist.data.backup.BackupPayload
import com.buglist.data.backup.SettingsBackup
import com.buglist.data.backup.toBackup
import com.buglist.data.local.dao.DebtEntryDao
import com.buglist.data.local.dao.DividerDao
import com.buglist.data.local.dao.PaymentDao
import com.buglist.data.local.dao.PersonDao
import com.buglist.data.local.dao.TagDao
import com.buglist.domain.model.Result
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

/**
 * Reads all data from the database, serializes it to JSON, encrypts with Argon2id + AES-256-GCM,
 * and writes the result to a `.blbak` file in [Context.getCacheDir].
 *
 * The caller receives the [File] reference and is responsible for sharing it via Intent
 * while the recipient reads it. Stale encrypted exports are removed on later exports.
 *
 * @param password User-supplied backup password; used only during this call.
 * @param settings Current app settings (read from ViewModel state — no DataStore I/O here).
 */
class ExportEncryptedBackupUseCase @Inject constructor(
    private val personDao: PersonDao,
    private val debtEntryDao: DebtEntryDao,
    private val paymentDao: PaymentDao,
    private val tagDao: TagDao,
    private val dividerDao: DividerDao,
    private val transaction: com.buglist.domain.repository.LedgerTransaction,
    @ApplicationContext private val context: Context
) {

    suspend operator fun invoke(password: String, settings: SettingsBackup): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                // Capture one consistent ledger; encryption runs after the transaction ends.
                val payload = transaction.run {
                    val persons = personDao.getAllPersonsSnapshot()
                    val debtEntries = debtEntryDao.getAllDebtEntries()
                    val payments = paymentDao.getAllPayments()
                    val tags = tagDao.getAllTagsSnapshot()
                    val crossRefs = tagDao.getAllCrossRefs()
                    val dividers = dividerDao.getAllDividersSnapshot()

                    // 2. Build payload
                    BackupPayload(
                        persons = persons.map { it.toBackup() },
                        debtEntries = debtEntries.map { it.toBackup() },
                        payments = payments.map { it.toBackup() },
                        tags = tags.map { it.toBackup() },
                        debtEntryTags = crossRefs.map { it.toBackup() },
                        dividers = dividers.map { it.toBackup() },
                        settings = settings
                    )
                }

                // 3. Serialize → encrypt
                val json = Json.encodeToString(payload)
                val encrypted = BackupCrypto.encrypt(json.toByteArray(Charsets.UTF_8), password)

                // Retain shared encrypted files for 24 hours; a chooser may read them later.
                val cutoff = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
                context.cacheDir.listFiles()?.filter {
                    it.name.startsWith("BugList_Backup_") && it.extension == "blbak" && it.lastModified() < cutoff
                }?.forEach { it.delete() }
                // 4. Write to cacheDir — filename includes timestamp for uniqueness
                val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                val file = File.createTempFile("BugList_Backup_${timestamp}_", ".blbak", context.cacheDir)
                file.writeBytes(encrypted)

                file
            }.fold(
                onSuccess = { Result.Success(it) },
                onFailure = { Result.Error("Backup-Export fehlgeschlagen: ${it.message}", it) }
            )
        }
}
