package com.localwallet.wallet.migrations

interface Migration {
    val key: String

    suspend fun migrate()
}
