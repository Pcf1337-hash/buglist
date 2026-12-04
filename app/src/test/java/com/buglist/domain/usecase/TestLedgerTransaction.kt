package com.buglist.domain.usecase

import com.buglist.domain.repository.LedgerTransaction

/** Domain tests use repository doubles; rollback itself is covered with Room instrumentation. */
internal object TestLedgerTransaction : LedgerTransaction {
    override suspend fun <T> run(block: suspend () -> T): T = block()
}
