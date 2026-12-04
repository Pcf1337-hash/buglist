package com.buglist.data.repository

import android.util.Log
import androidx.room.withTransaction
import com.buglist.data.local.AppDatabase
import com.buglist.domain.repository.LedgerTransaction
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import javax.inject.Inject

/** Sync and in-memory refresh signals must only observe a successfully committed ledger. */
private class CommitCallbacks : AbstractCoroutineContextElement(Key) {
    companion object Key : CoroutineContext.Key<CommitCallbacks>
    val actions = mutableListOf<() -> Unit>()
}

internal suspend fun afterLedgerCommit(action: () -> Unit) {
    val callbacks = currentCoroutineContext()[CommitCallbacks]
    if (callbacks == null) deliverNotification(action) else callbacks.actions += action
}

private fun deliverNotification(action: () -> Unit) {
    try {
        action()
    } catch (_: Exception) {
        // Persistence already committed. A notification failure must not make
        // the UI retry and book the same operation a second time.
        Log.w("LedgerTransaction", "Post-commit notification could not be delivered")
    }
}

class RoomLedgerTransaction @Inject constructor(private val database: AppDatabase) : LedgerTransaction {
    override suspend fun <T> run(block: suspend () -> T): T {
        // Nested operations share the outer commit and its deferred notifications.
        if (currentCoroutineContext()[CommitCallbacks] != null) {
            return database.withTransaction { block() }
        }
        val callbacks = CommitCallbacks()
        val result = withContext(callbacks) { database.withTransaction { block() } }
        callbacks.actions.forEach(::deliverNotification)
        return result
    }
}
