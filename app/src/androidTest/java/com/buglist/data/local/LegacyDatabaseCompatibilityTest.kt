package com.buglist.data.local

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.buglist.data.repository.DebtRepositoryImpl
import com.buglist.data.repository.RoomLedgerTransaction
import com.buglist.domain.model.DebtEntry
import com.buglist.domain.model.Result
import com.buglist.domain.usecase.UpdateDebtEntryUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.security.SecureRandom
import java.util.UUID

/**
 * Creates real encrypted historical files from the committed Room schema exports.
 * Opens each through the current migration chain with the ORIGINAL passphrase;
 * no destructive fallback, fixture rewrite, or passphrase regeneration is involved.
 */
@RunWith(AndroidJUnit4::class)
class LegacyDatabaseCompatibilityTest {
    @Test fun schema1RetainsEncryptedLedger() = runTest { verifyUpgrade(1) }
    @Test fun schema2RetainsEncryptedLedger() = runTest { verifyUpgrade(2) }
    @Test fun schema3RetainsEncryptedLedger() = runTest { verifyUpgrade(3) }
    @Test fun schema4RetainsEncryptedLedger() = runTest { verifyUpgrade(4) }
    @Test fun schema5RetainsEncryptedLedger() = runTest { verifyUpgrade(5) }
    @Test fun schema6RetainsEncryptedLedger() = runTest { verifyUpgrade(6) }
    @Test fun schema7RetainsEncryptedLedger() = runTest { verifyUpgrade(7) }
    @Test fun schema8RetainsEncryptedLedger() = runTest { verifyUpgrade(8) }
    @Test fun schema9ReopensWithoutSchemaChanges() = runTest { verifyUpgrade(9) }

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun schema(version: Int): JSONObject {
        val assets = InstrumentationRegistry.getInstrumentation().context.assets
        return assets.open("com.buglist.data.local.AppDatabase/$version.json").bufferedReader().use {
            JSONObject(it.readText()).getJSONObject("database")
        }
    }

    private suspend fun verifyUpgrade(version: Int) {
        System.loadLibrary("sqlcipher")
        val name = "legacy_compat_${version}_${UUID.randomUUID()}.db"
        val key = ByteArray(32).also { SecureRandom().nextBytes(it) }
        try {
            val originalRows = createHistoricalDatabase(name, key, version)
            assertEncryptedFile(name)
            val upgraded = openCurrentDatabase(name, key)
            try {
                assertRetainedData(upgraded, version)
                // Legacy versions could mark PAID without inserting a Payment row.
                // A harmless edit must never turn that historical payment into debt.
                if (version < 9) {
                    val edited = UpdateDebtEntryUseCase(
                        DebtRepositoryImpl(upgraded.debtEntryDao()), RoomLedgerTransaction(upgraded)
                    )(DebtEntry(id = 12, personId = 7, amount = 40.0, isOwedToMe = false,
                        description = "Legacy note corrected", date = 1_700_000_000_000))
                    assertTrue("Legacy paid edit must succeed for v$version", edited is Result.Success)
                    assertEquals("PAID", upgraded.debtEntryDao().getDebtEntryOnce(12)?.status)
                    assertTrue(upgraded.paymentDao().getPaymentsForDebtEntry(12).first().isEmpty())
                } else {
                    assertEquals("Current schema must reopen without changing any stored row",
                        originalRows, snapshot(upgraded.openHelper.writableDatabase))
                }
            } finally {
                upgraded.close()
            }
            // A second open proves the migrated file remains usable with the same key.
            val reopened = openCurrentDatabase(name, key)
            try {
                assertEquals(9, reopened.openHelper.writableDatabase.version)
                assertRetainedData(reopened, version)
                assertEquals(1, reopened.personDao().getAllPersonsSnapshot().size)
                assertEquals(if (version < 9) "Legacy note corrected" else "Original debt 12",
                    reopened.debtEntryDao().getDebtEntryOnce(12)?.description)
                assertEquals("PAID", reopened.debtEntryDao().getDebtEntryOnce(12)?.status)
                assertEquals(25.25, reopened.paymentDao().getAllPayments().single().amount, 0.001)
                if (version == 9) assertEquals(originalRows, snapshot(reopened.openHelper.writableDatabase))
            } finally {
                reopened.close()
            }
            assertEncryptedFile(name)
        } finally {
            key.fill(0)
            context.deleteDatabase(name) // Only this test's UUID-named database.
        }
    }

    private fun createHistoricalDatabase(name: String, key: ByteArray, version: Int): Map<String, List<List<String?>>> {
        val export = schema(version)
        val entities = export.getJSONArray("entities")
        val definitions = (0 until entities.length()).associate {
            val entity = entities.getJSONObject(it)
            entity.getString("tableName") to entity
        }
        val configuration = SupportSQLiteOpenHelper.Configuration.builder(context).name(name)
            .callback(object : SupportSQLiteOpenHelper.Callback(version) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    definitions.forEach { (table, entity) ->
                        db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                        val indices = entity.optJSONArray("indices")
                        if (indices != null) for (i in 0 until indices.length()) {
                            db.execSQL(indices.getJSONObject(i).getString("createSql").replace("\${TABLE_NAME}", table))
                        }
                    }
                    // Room omits empty optional arrays in some schema versions.
                    val views = export.optJSONArray("views")
                    if (views != null) for (i in 0 until views.length()) {
                        val view = views.getJSONObject(i)
                        db.execSQL(view.getString("createSql").replace("\${VIEW_NAME}", view.getString("viewName")))
                    }
                    val setup = export.getJSONArray("setupQueries")
                    for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                    error("Historical fixture must be created at its requested version")
                }
            }).build()
        val helper = SupportOpenHelperFactory(key.copyOf()).create(configuration)
        try {
            val db = helper.writableDatabase
            fun insert(table: String, values: Map<String, Any?>) {
                val fields = definitions.getValue(table).getJSONArray("fields")
                val allowed = (0 until fields.length()).map { fields.getJSONObject(it).getString("columnName") }.toSet()
                val row = values.filterKeys { it in allowed }
                db.execSQL("INSERT INTO `$table` (${row.keys.joinToString { "`$it`" }}) VALUES (${row.keys.joinToString { "?" }})",
                    row.values.toTypedArray())
            }
            db.beginTransaction()
            try {
                insert("persons", mapOf("id" to 7, "name" to "Legacy Ada", "phone" to "+49 123",
                    "notes" to "Keep this person", "avatarColor" to 0xFFAABBCC.toInt(),
                    "createdAt" to 1_600_000_000_000L, "sortIndex" to 12, "avatarImagePath" to "/legacy/avatar.jpg"))
                fun debt(id: Int, amount: Double, status: String, owed: Int) = mapOf<String, Any?>(
                    "id" to id, "personId" to 7, "amount" to amount, "currency" to "EUR",
                    "isOwedToMe" to owed, "description" to "Original debt $id", "date" to 1_700_000_000_000L,
                    "dueDate" to 1_800_000_000_000L, "status" to status, "createdAt" to 1_700_000_000_001L,
                    "syncSerial" to "BL-20261110-00$id")
                insert("debt_entries", debt(11, 125.50, "PARTIAL", 1))
                insert("debt_entries", debt(12, 40.0, "PAID", 0))
                insert("payments", mapOf("id" to 13, "debtEntryId" to 11, "amount" to 25.25,
                    "note" to "Original partial payment", "date" to 1_700_000_000_100L))
                if (version >= 2) {
                    insert("tags", mapOf("id" to 21, "name" to "Hase", "createdAt" to 1L))
                    // v5→v6 must deduplicate while preserving the original association.
                    if (version < 6) insert("tags", mapOf("id" to 22, "name" to "Hase", "createdAt" to 2L))
                    insert("debt_entry_tags", mapOf("debtEntryId" to 11, "tagId" to if (version < 6) 22 else 21))
                }
                if (version >= 5) insert("dividers", mapOf("id" to 31, "label" to "Freunde",
                    "color" to -2240, "lineStyle" to "DASHED", "sortIndex" to 4))
                if (version >= 7) {
                    insert("pairings", mapOf("personId" to 7, "role" to "HOST", "roomId" to "legacy-room",
                        "keyMaterial" to "legacy-encrypted-key-material", "deviceId" to "legacy-device",
                        "lastPushedHash" to "legacy-hash", "linkedAt" to 101L,
                        "wantedRole" to "HOST", "peerRole" to "GUEST", "peerSeenAt" to 202L))
                    insert("debt_sync", mapOf("debtEntryId" to 11, "syncId" to "legacy-debt-11", "updatedAt" to 102L))
                    insert("payment_sync", mapOf("paymentId" to 13, "syncId" to "legacy-payment-13", "updatedAt" to 103L))
                    insert("sync_tombstones", mapOf("id" to 51, "personId" to 7, "syncId" to "legacy-deleted",
                        "kind" to "debt", "parentSyncId" to null, "updatedAt" to 104L))
                }
                assertEquals(version, db.version)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            return snapshot(db)
        } finally {
            helper.close()
        }
    }

    private fun openCurrentDatabase(name: String, key: ByteArray): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, name)
            .openHelperFactory(SupportOpenHelperFactory(key.copyOf()))
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4, AppDatabase.MIGRATION_4_5, AppDatabase.MIGRATION_5_6,
                AppDatabase.MIGRATION_6_7, AppDatabase.MIGRATION_7_8, AppDatabase.MIGRATION_8_9)
            .addCallback(object : RoomDatabase.Callback() {
                override fun onOpen(db: SupportSQLiteDatabase) {
                    // Match the current production provider's SQLCipher configuration.
                    listOf("cipher_memory_security = ON", "secure_delete = ON", "cipher_use_hmac = ON",
                        "journal_mode = WAL", "cipher_page_size = 16384").forEach {
                        db.query("PRAGMA $it", emptyArray<Any?>()).close()
                    }
                }
            }).build()

    private suspend fun assertRetainedData(db: AppDatabase, originalVersion: Int) {
        val sqlite = db.openHelper.writableDatabase // Forces Room's schema validation and migration.
        assertEquals(9, sqlite.version)
        sqlite.query("SELECT identity_hash FROM room_master_table WHERE id = 42").use {
            assertTrue(it.moveToFirst())
            assertEquals(schema(9).getString("identityHash"), it.getString(0))
        }
        sqlite.query("PRAGMA foreign_key_check").use { assertFalse("Broken FK after v$originalVersion", it.moveToFirst()) }
        sqlite.query("PRAGMA integrity_check").use { assertTrue(it.moveToFirst()); assertEquals("ok", it.getString(0)) }
        val person = db.personDao().getAllPersonsSnapshot().single()
        assertEquals(7L, person.id)
        assertEquals("Legacy Ada", person.name)
        assertEquals("+49 123", person.phone)
        assertEquals("Keep this person", person.notes)
        assertEquals(0xFFAABBCC.toInt(), person.avatarColor)
        assertEquals(1_600_000_000_000L, person.createdAt)
        assertEquals(if (originalVersion >= 3) 12 else Int.MAX_VALUE, person.sortIndex)
        assertEquals(if (originalVersion >= 4) "/legacy/avatar.jpg" else null, person.avatarImagePath)
        val debts = db.debtEntryDao().getAllDebtEntries().associateBy { it.id }
        assertEquals(setOf(11L, 12L), debts.keys)
        val debt = debts.getValue(11)
        assertEquals(125.50, debt.amount, 0.001)
        assertEquals("PARTIAL", debt.status)
        assertEquals("EUR", debt.currency)
        assertTrue(debt.isOwedToMe)
        assertEquals("Original debt 11", debt.description)
        assertEquals(1_800_000_000_000L, debt.dueDate ?: -1L)
        assertEquals(if (originalVersion >= 8) "BL-20261110-0011" else null, debt.syncSerial)
        assertEquals("PAID", debts.getValue(12).status)
        val payment = db.paymentDao().getAllPayments().single()
        assertEquals(13L, payment.id)
        assertEquals(11L, payment.debtEntryId)
        assertEquals(25.25, payment.amount, 0.001)
        assertEquals("Original partial payment", payment.note)
        assertEquals(100.25, db.personDao().getAllPersonsWithBalance().first().single().netBalance, 0.001)
        if (originalVersion >= 2) {
            assertEquals(listOf("Hase"), db.tagDao().getAllTagsSnapshot().map { it.name })
            val ref = db.tagDao().getAllCrossRefs().single()
            assertEquals(11L, ref.debtEntryId)
            assertEquals(21L, ref.tagId)
        } else assertTrue(db.tagDao().getAllTagsSnapshot().isEmpty())
        if (originalVersion >= 5) {
            val divider = db.dividerDao().getAllDividersSnapshot().single()
            assertEquals(31L, divider.id)
            assertEquals("Freunde", divider.label)
            assertEquals("DASHED", divider.lineStyle)
            assertEquals(4, divider.sortIndex)
        } else assertTrue(db.dividerDao().getAllDividersSnapshot().isEmpty())
        if (originalVersion >= 7) {
            val pairing = requireNotNull(db.syncDao().getPairing(7))
            assertEquals("HOST", pairing.role)
            assertEquals("HOST", pairing.wantedRole)
            assertEquals("legacy-room", pairing.roomId)
            assertEquals("legacy-encrypted-key-material", pairing.keyMaterial)
            assertEquals("legacy-device", pairing.deviceId)
            assertEquals("legacy-hash", pairing.lastPushedHash)
            assertEquals(if (originalVersion >= 9) "GUEST" else null, pairing.peerRole)
            assertEquals(if (originalVersion >= 9) 202L else 0L, pairing.peerSeenAt)
            assertEquals("legacy-debt-11", db.syncDao().debtSync(11)?.syncId)
            assertEquals("legacy-payment-13", db.syncDao().paymentSync(13)?.syncId)
            assertEquals("legacy-deleted", db.syncDao().tombstones(7).single().syncId)
        } else assertNull(db.syncDao().getPairing(7))
    }

    private fun assertEncryptedFile(name: String) {
        val header = context.getDatabasePath(name).inputStream().use { input -> ByteArray(16).also { input.read(it) } }
        assertFalse("File must remain SQLCipher encrypted", header.contentEquals("SQLite format 3\u0000".toByteArray()))
    }

    private fun snapshot(db: SupportSQLiteDatabase): Map<String, List<List<String?>>> {
        val tables = mutableListOf<String>()
        db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' " +
            "AND name NOT IN ('android_metadata', 'room_table_modification_log') ORDER BY name").use {
            while (it.moveToNext()) tables += it.getString(0)
        }
        return tables.associateWith { table ->
            db.query("SELECT * FROM `$table` ORDER BY rowid").use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add((0 until cursor.columnCount).map { column ->
                        if (cursor.isNull(column)) null else cursor.getString(column)
                    })
                }
            }
        }
    }
}
