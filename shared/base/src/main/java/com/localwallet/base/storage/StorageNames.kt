package com.localwallet.base.storage

/**
 * The names of the files the app keeps its data in.
 *
 * Do not "clean these up". They predate the app's current name, and they are
 * the only link between an installed copy and the data it already holds: change
 * one and the app opens a new, empty file on the next update, which looks to
 * the user exactly like losing everything. This is the one place in the code
 * where the old name survives, on purpose.
 */
object StorageNames {
    const val DATABASE = "ivywallet.db"
    const val SMS_IMPORT_DATABASE = "ivy_sms_import.db"
    const val DATASTORE = "ivy_wallet_datastore_v1"
    const val LEGACY_DATASTORE = "ivy_wallet"
    const val SHARED_PREFS = "ivy_wallet_prefs"
}
