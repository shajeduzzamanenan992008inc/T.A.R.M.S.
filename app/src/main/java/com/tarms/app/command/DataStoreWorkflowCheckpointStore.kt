package com.tarms.app.command

import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Durable DataStore-backed implementation of [WorkflowCheckpointStore].
 *
 * - Keeps an in-memory cache for fast synchronous [load] without blocking the main thread.
 * - Serializes disk writes/clears through a [Mutex] and always flushes the latest [cached]
 *   snapshot so rapid save/clear sequences can never reorder out of sequence.
 * - Fails closed on corrupt JSON during [hydrate] by wiping invalid persisted data cleanly.
 * - Stores ONLY non-secret workflow step metadata (never tokens, passwords, or PINs).
 */
@Singleton
class DataStoreWorkflowCheckpointStore internal constructor(
    private val prefs: TarmsPreferencesDataSource,
    private val json: Json,
    private val ioScope: CoroutineScope,
) : WorkflowCheckpointStore {

    @Inject
    constructor(
        prefs: TarmsPreferencesDataSource,
        json: Json,
    ) : this(
        prefs = prefs,
        json = json,
        ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    )

    private val persistMutex = Mutex()
    private val flushLock = Any()

    @Volatile
    private var flushTail: Job? = null

    @Volatile
    private var cached: WorkflowCheckpoint? = null

    suspend fun hydrate(): WorkflowCheckpoint? = persistMutex.withLock {
        val raw = runCatching { prefs.workflowCheckpointJsonFlow.first() }.getOrNull()
        if (raw.isNullOrBlank()) {
            cached = null
            return@withLock null
        }
        val decoded = runCatching { json.decodeFromString<WorkflowCheckpoint>(raw) }.getOrNull()
        if (decoded == null) {
            // Fail closed on corrupt persisted JSON.
            cached = null
            runCatching { prefs.saveWorkflowCheckpointJson(null) }
            return@withLock null
        }
        cached = decoded
        decoded
    }

    override fun save(checkpoint: WorkflowCheckpoint) {
        cached = checkpoint
        scheduleFlush()
    }

    override fun load(): WorkflowCheckpoint? = cached

    override fun clear() {
        cached = null
        scheduleFlush()
    }

    /**
     * Suspends until every flush scheduled so far has completed. Flushes are chained in launch
     * order, so joining the newest job also waits for all earlier ones.
     */
    internal suspend fun awaitPendingFlush() {
        val tail = synchronized(flushLock) { flushTail }
        tail?.join()
    }

    private fun scheduleFlush() {
        synchronized(flushLock) {
            val previous = flushTail
            val next = ioScope.launch(start = CoroutineStart.LAZY) {
                previous?.join()
                persistMutex.withLock {
                    val snapshot = cached
                    val encoded = snapshot?.let { runCatching { json.encodeToString(it) }.getOrNull() }
                    runCatching { prefs.saveWorkflowCheckpointJson(encoded) }
                }
            }
            flushTail = next
            next.start()
        }
    }
}
