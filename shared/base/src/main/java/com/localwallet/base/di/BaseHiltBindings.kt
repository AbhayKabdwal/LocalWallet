package com.localwallet.base.di

import com.localwallet.base.resource.AndroidResourceProvider
import com.localwallet.base.resource.ResourceProvider
import com.localwallet.base.threading.DispatchersProvider
import com.localwallet.base.threading.WalletDispatchersProvider
import com.localwallet.base.time.TimeConverter
import com.localwallet.base.time.TimeProvider
import com.localwallet.base.time.impl.DeviceTimeProvider
import com.localwallet.base.time.impl.StandardTimeConverter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface BaseHiltBindings {
    @Binds
    fun dispatchersProvider(impl: WalletDispatchersProvider): DispatchersProvider

    @Binds
    fun bindTimezoneProvider(impl: DeviceTimeProvider): TimeProvider

    @Binds
    fun bindTimeConverter(impl: StandardTimeConverter): TimeConverter

    @Binds
    fun resourceProvider(impl: AndroidResourceProvider): ResourceProvider
}