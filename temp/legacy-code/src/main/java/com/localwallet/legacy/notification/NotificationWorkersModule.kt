package com.localwallet.wallet.domain.deprecated.logic.notification

import com.localwallet.domain.work.WorkerCreator
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.ClassKey
import dagger.multibindings.IntoMap

@Module
@InstallIn(SingletonComponent::class)
interface NotificationWorkersModule {
    @Binds
    @IntoMap
    @ClassKey(MoneyNotificationsWorker::class)
    fun moneyNotificationsWorker(creator: MoneyNotificationsWorker.Creator): WorkerCreator<*>

    @Binds
    @IntoMap
    @ClassKey(PlannedPaymentReminderWorker::class)
    fun plannedPaymentReminderWorker(creator: PlannedPaymentReminderWorker.Creator): WorkerCreator<*>

    @Binds
    @IntoMap
    @ClassKey(TransactionReminderWorker::class)
    fun transactionReminderWorker(creator: TransactionReminderWorker.Creator): WorkerCreator<*>
}
