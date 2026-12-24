package com.localwallet.base.storage

/** Data kept outside the main database, so that "delete all data" reaches it too. */
fun interface UserDataStore {
    suspend fun deleteAll()
}
