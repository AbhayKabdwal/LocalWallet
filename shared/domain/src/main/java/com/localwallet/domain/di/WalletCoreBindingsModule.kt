package com.localwallet.domain.di

import com.localwallet.domain.features.Features
import com.localwallet.domain.features.WalletFeatures
import dagger.Binds
import dagger.Module
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface WalletCoreBindingsModule {
    @Binds
    fun bindFeatures(features: WalletFeatures): Features
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface FeaturesEntryPoint {
    fun getFeatures(): Features
}
