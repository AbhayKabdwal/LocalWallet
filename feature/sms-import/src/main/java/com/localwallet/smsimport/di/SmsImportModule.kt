package com.localwallet.smsimport.di

import android.content.Context
import androidx.room.Room
import com.localwallet.data.backup.BackupSection
import com.localwallet.smsimport.data.SmsImportBackupSection
import com.localwallet.smsimport.data.SmsImportDao
import com.localwallet.smsimport.data.SmsImportDatabase
import dagger.Module
import dagger.Provides
import dagger.multibindings.IntoSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.localwallet.base.storage.UserDataStore
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SmsImportModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SmsImportDatabase =
        Room.databaseBuilder(context, SmsImportDatabase::class.java, SmsImportDatabase.NAME)
            .addMigrations(SmsImportDatabase.MIGRATION_1_2, SmsImportDatabase.MIGRATION_2_3)
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    @Singleton
    fun provideDao(database: SmsImportDatabase): SmsImportDao = database.dao()

    @Provides
    @IntoSet
    fun provideUserDataStore(database: SmsImportDatabase): UserDataStore = UserDataStore {
        withContext(Dispatchers.IO) { database.clearAllTables() }
    }

    @Provides
    @IntoSet
    fun provideBackupSection(section: SmsImportBackupSection): BackupSection = section
}
