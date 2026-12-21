package com.tarms.app.control.ledger

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tarms.app.control.registry.ActionExecutionResult
import com.tarms.app.control.registry.CommandOrigin
import com.tarms.app.control.registry.ExecutedCommandLedgerEntry
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.commandLedgerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tarms_command_execution_ledger",
)

/**
 * Atomic, restart-persistent deduplication and execution ledger for incoming commands and
 * Telegram update cursors. Prevents duplicate/replayed commands across retries or process restarts.
 */
@Singleton
class CommandExecutionLedger internal constructor(
    private val dataStore: DataStore<Preferences>,
    private val json: Json,
) {
    @Inject
    constructor(
        @ApplicationContext context: Context,
        json: Json,
    ) : this(
        dataStore = context.commandLedgerDataStore,
        json = json,
    )

    private val mutex = Mutex()

    val entriesFlow: Flow<List<ExecutedCommandLedgerEntry>> = dataStore.data.map { prefs ->
        decodeEntries(prefs[KEY_ENTRIES_JSON])
    }

    val lastTelegramUpdateOffsetFlow: Flow<Long> = dataStore.data.map { prefs ->
        prefs[KEY_LAST_TG_UPDATE_OFFSET] ?: 0L
    }

    suspend fun hasProcessedCommand(commandId: String): Boolean {
        if (commandId.isBlank()) return false
        return mutex.withLock {
            val entries = decodeEntries(dataStore.data.first()[KEY_ENTRIES_JSON])
            entries.any { it.commandId == commandId }
        }
    }

    suspend fun getCachedResult(commandId: String): ExecutedCommandLedgerEntry? {
        if (commandId.isBlank()) return null
        return mutex.withLock {
            decodeEntries(dataStore.data.first()[KEY_ENTRIES_JSON])
                .firstOrNull { it.commandId == commandId }
        }
    }

    suspend fun recordExecution(
        origin: CommandOrigin,
        result: ActionExecutionResult,
    ) {
        if (result.commandId.isBlank()) return
        mutex.withLock {
            dataStore.edit { prefs ->
                val current = decodeEntries(prefs[KEY_ENTRIES_JSON])
                val entry = ExecutedCommandLedgerEntry(
                    commandId = result.commandId,
                    actionId = result.actionId,
                    origin = origin,
                    status = result.status,
                    summary = result.summary,
                    errorCode = result.errorCode,
                    executedAtEpochMs = result.executedAtEpochMs,
                )
                val updated = (listOf(entry) + current.filterNot { it.commandId == result.commandId })
                    .take(MAX_LEDGER_ENTRIES)
                prefs[KEY_ENTRIES_JSON] = json.encodeToString(updated)
            }
        }
    }

    suspend fun getLastTelegramUpdateOffset(): Long = mutex.withLock {
        dataStore.data.first()[KEY_LAST_TG_UPDATE_OFFSET] ?: 0L
    }

    suspend fun advanceTelegramUpdateOffset(nextOffset: Long) {
        mutex.withLock {
            dataStore.edit { prefs ->
                val current = prefs[KEY_LAST_TG_UPDATE_OFFSET] ?: 0L
                if (nextOffset > current) {
                    prefs[KEY_LAST_TG_UPDATE_OFFSET] = nextOffset
                }
            }
        }
    }

    suspend fun resetTelegramUpdateOffset() {
        mutex.withLock {
            dataStore.edit { prefs ->
                prefs.remove(KEY_LAST_TG_UPDATE_OFFSET)
            }
        }
    }

    private fun decodeEntries(raw: String?): List<ExecutedCommandLedgerEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<ExecutedCommandLedgerEntry>>(raw) }
            .getOrDefault(emptyList())
    }

    private companion object {
        val KEY_ENTRIES_JSON = stringPreferencesKey("executed_command_entries_json")
        val KEY_LAST_TG_UPDATE_OFFSET = longPreferencesKey("last_telegram_update_offset")
        const val MAX_LEDGER_ENTRIES = 150
    }
}
