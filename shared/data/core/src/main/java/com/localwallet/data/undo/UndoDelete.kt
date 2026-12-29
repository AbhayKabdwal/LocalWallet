package com.localwallet.data.undo

import kotlinx.coroutines.NonCancellable
import com.localwallet.base.threading.DispatchersProvider
import com.localwallet.data.DataObserver
import com.localwallet.data.DataWriteEvent
import com.localwallet.data.repository.AccountRepository
import com.localwallet.data.repository.CategoryRepository
import com.localwallet.data.repository.TagRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lets the user take back their last delete.
 *
 * It compares what is stored before and after, so it brings back whatever went
 * missing, however many tables that touched: an account comes back with its
 * transactions, a loan with its records. Anything added since stays.
 *
 * Kept in memory only. Closing the app makes the delete final.
 */
@Singleton
class UndoDelete @Inject constructor(
    private val tables: UndoTables,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
    private val tagRepository: TagRepository,
    private val dataObserver: DataObserver,
    private val dispatchers: DispatchersProvider,
) {
    /** What can be taken back right now. [id] tells one delete from the next. */
    data class Offer(val id: Int, val kind: Kind)
    enum class Kind { Deleted, Skipped }

    private val _offer = MutableStateFlow<Offer?>(null)
    val offer: StateFlow<Offer?> = _offer.asStateFlow()

    private val _restoredCount = MutableStateFlow(0)

    /** Goes up each time something came back, for screens to load their data again. */
    val restoredCount: StateFlow<Int> = _restoredCount.asStateFlow()

    private var lastId = 0
    private var restore: (suspend () -> Unit)? = null

    suspend fun <T> track(
        kind: Kind = Kind.Deleted,
        enabled: Boolean = true,
        delete: suspend () -> T,
    ): T = withContext(dispatchers.io + NonCancellable) { // deleting often closes the screen that asked for it
        if (!enabled) return@withContext delete()

        val before = tables.read()
        val result = delete()
        val missing = tables.missingSince(before)
        if (missing != null) {
            restore = missing
            _offer.value = Offer(id = ++lastId, kind = kind)
        }
        result
    }

    suspend fun undo(offer: Offer) {
        if (!_offer.compareAndSet(offer, null)) return
        val putBack = restore ?: return
        restore = null
        withContext(dispatchers.io) {
            putBack()
            // The rows were written past these repositories, which keep a copy.
            accountRepository.forget()
            categoryRepository.forget()
            tagRepository.forget()
            dataObserver.post(DataWriteEvent.AllDataChange)
        }
        _restoredCount.update { it + 1 }
    }

    fun dismiss(offer: Offer) {
        if (_offer.compareAndSet(offer, null)) restore = null
    }
}
