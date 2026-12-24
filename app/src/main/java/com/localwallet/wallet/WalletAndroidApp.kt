package com.localwallet.wallet

import android.app.Application
import com.localwallet.domain.work.WalletWorkerFactory
import androidx.work.Configuration
import com.localwallet.base.legacy.appContext
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber
import timber.log.Timber.DebugTree
import javax.inject.Inject

@HiltAndroidApp
class WalletAndroidApp : Application(), Configuration.Provider {
    @Inject
    lateinit var workerFactory: WalletWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        appContext = this

        if (BuildConfig.DEBUG) {
            Timber.plant(DebugTree())
        }
    }
}
