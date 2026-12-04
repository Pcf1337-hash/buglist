package com.buglist.di

import com.buglist.data.repository.DebtRepositoryImpl
import com.buglist.data.repository.SyncRepositoryImpl
import com.buglist.data.sync.SyncSchedulerImpl
import com.buglist.data.repository.DividerRepositoryImpl
import com.buglist.data.repository.PaymentRepositoryImpl
import com.buglist.data.repository.PersonRepositoryImpl
import com.buglist.data.repository.TagRepositoryImpl
import com.buglist.domain.repository.DebtRepository
import com.buglist.domain.repository.SyncRepository
import com.buglist.domain.repository.SyncScheduler
import com.buglist.domain.repository.DividerRepository
import com.buglist.domain.repository.PaymentRepository
import com.buglist.domain.repository.PersonRepository
import com.buglist.domain.repository.TagRepository
import com.buglist.domain.repository.LedgerTransaction
import com.buglist.data.repository.RoomLedgerTransaction
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module binding repository interfaces to their implementations.
 *
 * Uses @Binds rather than @Provides to avoid the extra wrapper object that
 * @Provides creates for interface bindings.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindLedgerTransaction(impl: RoomLedgerTransaction): LedgerTransaction

    @Binds
    @Singleton
    abstract fun bindPersonRepository(impl: PersonRepositoryImpl): PersonRepository

    @Binds
    @Singleton
    abstract fun bindDebtRepository(impl: DebtRepositoryImpl): DebtRepository

    @Binds
    @Singleton
    abstract fun bindPaymentRepository(impl: PaymentRepositoryImpl): PaymentRepository

    @Binds
    @Singleton
    abstract fun bindTagRepository(impl: TagRepositoryImpl): TagRepository

    @Binds
    @Singleton
    abstract fun bindDividerRepository(impl: DividerRepositoryImpl): DividerRepository

    @Binds
    @Singleton
    abstract fun bindSyncRepository(impl: SyncRepositoryImpl): SyncRepository

    @Binds
    @Singleton
    abstract fun bindSyncScheduler(impl: SyncSchedulerImpl): SyncScheduler
}
