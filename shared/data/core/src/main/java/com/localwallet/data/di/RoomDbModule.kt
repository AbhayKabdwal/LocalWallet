package com.localwallet.data.di

import android.content.Context
import com.localwallet.data.db.WalletRoomDatabase
import com.localwallet.data.db.dao.read.AccountDao
import com.localwallet.data.db.dao.read.BudgetDao
import com.localwallet.data.db.dao.read.CategoryDao
import com.localwallet.data.db.dao.read.ExchangeRatesDao
import com.localwallet.data.db.dao.read.LoanDao
import com.localwallet.data.db.dao.read.LoanRecordDao
import com.localwallet.data.db.dao.read.PlannedPaymentRuleDao
import com.localwallet.data.db.dao.read.CategoryRuleDao
import com.localwallet.data.db.dao.read.SavingsGoalDao
import com.localwallet.data.db.dao.read.SettingsDao
import com.localwallet.data.db.dao.read.TagAssociationDao
import com.localwallet.data.db.dao.read.TagDao
import com.localwallet.data.db.dao.read.TransactionDao
import com.localwallet.data.db.dao.read.UserDao
import com.localwallet.data.db.dao.write.WriteAccountDao
import com.localwallet.data.db.dao.write.WriteBudgetDao
import com.localwallet.data.db.dao.write.WriteCategoryDao
import com.localwallet.data.db.dao.write.WriteExchangeRatesDao
import com.localwallet.data.db.dao.write.WriteLoanDao
import com.localwallet.data.db.dao.write.WriteLoanRecordDao
import com.localwallet.data.db.dao.write.WritePlannedPaymentRuleDao
import com.localwallet.data.db.dao.write.WriteCategoryRuleDao
import com.localwallet.data.db.dao.write.WriteSavingsGoalDao
import com.localwallet.data.db.dao.write.WriteSettingsDao
import com.localwallet.data.db.dao.write.WriteTagAssociationDao
import com.localwallet.data.db.dao.write.WriteTagDao
import com.localwallet.data.db.dao.write.WriteTransactionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RoomDbModule {

    @Provides
    @Singleton
    fun provideWalletRoomDatabase(
        @ApplicationContext appContext: Context,
    ): WalletRoomDatabase {
        return WalletRoomDatabase.create(
            applicationContext = appContext,
        )
    }

    @Provides
    fun provideUserDao(db: WalletRoomDatabase): UserDao {
        return db.userDao
    }

    @Provides
    fun provideAccountDao(db: WalletRoomDatabase): AccountDao {
        return db.accountDao
    }

    @Provides
    fun provideTransactionDao(db: WalletRoomDatabase): TransactionDao {
        return db.transactionDao
    }

    @Provides
    fun provideCategoryDao(db: WalletRoomDatabase): CategoryDao {
        return db.categoryDao
    }

    @Provides
    fun provideBudgetDao(db: WalletRoomDatabase): BudgetDao {
        return db.budgetDao
    }

    @Provides
    fun provideSettingsDao(db: WalletRoomDatabase): SettingsDao {
        return db.settingsDao
    }

    @Provides
    fun provideSavingsGoalDao(db: WalletRoomDatabase): SavingsGoalDao {
        return db.savingsGoalDao
    }

    @Provides
    fun provideWriteSavingsGoalDao(db: WalletRoomDatabase): WriteSavingsGoalDao {
        return db.writeSavingsGoalDao
    }

    @Provides
    fun provideCategoryRuleDao(db: WalletRoomDatabase): CategoryRuleDao {
        return db.categoryRuleDao
    }

    @Provides
    fun provideWriteCategoryRuleDao(db: WalletRoomDatabase): WriteCategoryRuleDao {
        return db.writeCategoryRuleDao
    }

    @Provides
    fun provideLoanDao(db: WalletRoomDatabase): LoanDao {
        return db.loanDao
    }

    @Provides
    fun provideLoanRecordDao(db: WalletRoomDatabase): LoanRecordDao {
        return db.loanRecordDao
    }

    @Provides
    fun providePlannedPaymentRuleDao(db: WalletRoomDatabase): PlannedPaymentRuleDao {
        return db.plannedPaymentRuleDao
    }

    @Provides
    fun provideTagDao(db: WalletRoomDatabase): TagDao {
        return db.tagDao
    }

    @Provides
    fun provideTagAssociationDao(db: WalletRoomDatabase): TagAssociationDao {
        return db.tagAssociationDao
    }

    @Provides
    fun provideExchangeRatesDao(
        roomDatabase: WalletRoomDatabase
    ): ExchangeRatesDao {
        return roomDatabase.exchangeRatesDao
    }

    @Provides
    fun provideWriteAccountDao(db: WalletRoomDatabase): WriteAccountDao {
        return db.writeAccountDao
    }

    @Provides
    fun provideWriteTransactionDao(db: WalletRoomDatabase): WriteTransactionDao {
        return db.writeTransactionDao
    }

    @Provides
    fun provideWriteCategoryDao(db: WalletRoomDatabase): WriteCategoryDao {
        return db.writeCategoryDao
    }

    @Provides
    fun provideWriteBudgetDao(db: WalletRoomDatabase): WriteBudgetDao {
        return db.writeBudgetDao
    }

    @Provides
    fun provideWriteSettingsDao(db: WalletRoomDatabase): WriteSettingsDao {
        return db.writeSettingsDao
    }

    @Provides
    fun provideWriteLoanDao(db: WalletRoomDatabase): WriteLoanDao {
        return db.writeLoanDao
    }

    @Provides
    fun provideWriteLoanRecordDao(db: WalletRoomDatabase): WriteLoanRecordDao {
        return db.writeLoanRecordDao
    }

    @Provides
    fun provideWritePlannedPaymentRuleDao(db: WalletRoomDatabase): WritePlannedPaymentRuleDao {
        return db.writePlannedPaymentRuleDao
    }

    @Provides
    fun provideWriteExchangeRatesDao(db: WalletRoomDatabase): WriteExchangeRatesDao {
        return db.writeExchangeRatesDao
    }

    @Provides
    fun provideWriteTagDao(db: WalletRoomDatabase): WriteTagDao {
        return db.writeTagDao
    }

    @Provides
    fun provideWriteTagAssociationDao(db: WalletRoomDatabase): WriteTagAssociationDao {
        return db.writeTagAssociationDao
    }
}
