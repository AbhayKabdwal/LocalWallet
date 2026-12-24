package com.localwallet.ui.di

import com.localwallet.ui.time.DevicePreferences
import com.localwallet.ui.time.TimeFormatter
import com.localwallet.ui.time.impl.AndroidDateTimePicker
import com.localwallet.ui.time.impl.AndroidDevicePreferences
import com.localwallet.ui.time.impl.DateTimePicker
import com.localwallet.ui.time.impl.WalletTimeFormatter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface WalletUiBindings {
    @Binds
    fun timeFormatter(impl: WalletTimeFormatter): TimeFormatter

    @Binds
    fun deviceTimePreferences(impl: AndroidDevicePreferences): DevicePreferences

    @Binds
    fun dateTimePicker(impl: AndroidDateTimePicker): DateTimePicker
}