package com.localwallet.data.datastore

import com.localwallet.base.storage.StorageNames
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

typealias WalletDataStore = DataStore<Preferences>

val Context.dataStore: WalletDataStore by preferencesDataStore(
    name = StorageNames.DATASTORE
)

@Composable
fun datastore(): WalletDataStore {
    return LocalContext.current.dataStore
}
