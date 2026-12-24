package com.localwallet.domain.work

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Provider

/**
 * Creates a worker with its dependencies. Each worker has an `@AssistedFactory`
 * that extends this, bound into a map under the worker's class with `@ClassKey`.
 */
interface WorkerCreator<T : ListenableWorker> {
    fun create(context: Context, params: WorkerParameters): T
}

/**
 * Without this Android can't create any worker that has dependencies: it logs an
 * error, marks the work as failed and never runs it again.
 *
 * The bindings are written out rather than left to `@HiltWorker`, which needs an
 * annotation processor of its own and silently does nothing when that is missing.
 */
class WalletWorkerFactory @Inject constructor(
    private val creators: Map<Class<*>, @JvmSuppressWildcards Provider<WorkerCreator<*>>>,
) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? {
        val creator = creators.entries.firstOrNull { it.key.name == workerClassName }?.value
        if (creator == null) Timber.e("No WorkerCreator is bound for $workerClassName")
        return creator?.get()?.create(appContext, workerParameters)
    }
}
