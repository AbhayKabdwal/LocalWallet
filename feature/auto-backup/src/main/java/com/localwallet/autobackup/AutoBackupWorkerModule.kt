package com.localwallet.autobackup

import com.localwallet.domain.work.WorkerCreator
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.ClassKey
import dagger.multibindings.IntoMap

@Module
@InstallIn(SingletonComponent::class)
interface AutoBackupWorkerModule {
    @Binds
    @IntoMap
    @ClassKey(AutoBackupWorker::class)
    fun autoBackupWorker(creator: AutoBackupWorker.Creator): WorkerCreator<*>
}
