package com.buglist.domain.repository

/**
 * Commits a complete ledger operation or rolls back all its database changes.
 * The block must throw on failure; a returned Result.Error is an ordinary return value.
 */
interface LedgerTransaction {
    suspend fun <T> run(block: suspend () -> T): T
}
