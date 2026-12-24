package com.localwallet.wallet.di

import com.localwallet.domain.AppStarter
import com.localwallet.wallet.WalletAppStarter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class AppBindingsModule {
    @Binds
    abstract fun appStarter(appStarter: WalletAppStarter): AppStarter
}
