package com.tarms.app.temporal

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.tarmsTemporalDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tarms_temporal_store",
)

/**
 * Durable DataStore-backed persistence for reminders, active timers, and recent
 * calendar event deduplication fingerprints.
 */
@Singleton
class TemporalStore(
    private val dataStore: DataStore<Preferences>,
    private val json: Json,
) {
    @Inject
    constructor(
        @ApplicationContext context: Context,
        json: Json,
    ) : this(context.tarmsTemporalDataStore, json)

    private val reminderListSerializer = ListSerializer(TemporalReminderRecord.serializer())
    private val timerListSerializer = ListSerializer(TemporalTimerRecord.serializer())
    private val dedupMapSerializer = MapSerializer(String.serializer(), Long.serializer())

    val remindersFlow: Flow<List<TemporalReminderRecord>> = dataStore.data.map { prefs ->
        decodeList(prefs[KEY_REMINDERS], reminderListSerializer)
    }

    val activeRemindersFlow: Flow<List<TemporalReminderRecord>> = remindersFlow.map { list ->
        list.filter {
            it.status == ReminderStatus.SCHEDULED || it.status == ReminderStatus.NEEDS_NOTIFICATION_PERMISSION
        }.sortedBy { it.triggerAtEpochMs }
    }

    val timersFlow: Flow<List<TemporalTimerRecord>> = dataStore.data.map { prefs ->
        decodeList(prefs[KEY_TIMERS], timerListSerializer)
    }

    val activeTimersFlow: Flow<List<TemporalTimerRecord>> = timersFlow.map { list ->
        list.filter { it.status == TimerStatus.ACTIVE }.sortedBy { it.endsAtEpochMs }
    }

    suspend fun getAllReminders(): List<TemporalReminderRecord> = remindersFlow.first()

    suspend fun getAllTimers(): List<TemporalTimerRecord> = timersFlow.first()

    suspend fun findReminderById(id: String): TemporalReminderRecord? =
        getAllReminders().firstOrNull { it.id == id }

    suspend fun findTimerById(id: String): TemporalTimerRecord? =
        getAllTimers().firstOrNull { it.id == id }

    suspend fun hasDuplicateReminder(dedupKey: String): Boolean {
        return getAllReminders().any {
            it.dedupKey == dedupKey &&
                (it.status == ReminderStatus.SCHEDULED || it.status == ReminderStatus.NEEDS_NOTIFICATION_PERMISSION)
        }
    }

    suspend fun saveReminder(record: TemporalReminderRecord) {
        dataStore.edit { prefs ->
            val current = decodeList(prefs[KEY_REMINDERS], reminderListSerializer).toMutableList()
            val idx = current.indexOfFirst { it.id == record.id }
            if (idx >= 0) current[idx] = record else current.add(record)
            prefs[KEY_REMINDERS] = json.encodeToString(
                reminderListSerializer,
                current.sortedByDescending { it.createdAtEpochMs }.take(MAX_STORED_ITEMS),
            )
        }
    }

    suspend fun cancelReminder(id: String): TemporalReminderRecord? {
        var updated: TemporalReminderRecord? = null
        dataStore.edit { prefs ->
            val current = decodeList(prefs[KEY_REMINDERS], reminderListSerializer).toMutableList()
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) {
                val cancelled = current[idx].copy(status = ReminderStatus.CANCELLED)
                current[idx] = cancelled
                updated = cancelled
                prefs[KEY_REMINDERS] = json.encodeToString(reminderListSerializer, current)
            }
        }
        return updated
    }

    suspend fun updateReminderStatus(
        id: String,
        status: ReminderStatus,
        nextTriggerAtEpochMs: Long? = null,
        lastFiredAtEpochMs: Long? = null,
    ): TemporalReminderRecord? {
        var updated: TemporalReminderRecord? = null
        dataStore.edit { prefs ->
            val current = decodeList(prefs[KEY_REMINDERS], reminderListSerializer).toMutableList()
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) {
                val old = current[idx]
                val next = old.copy(
                    status = status,
                    triggerAtEpochMs = nextTriggerAtEpochMs ?: old.triggerAtEpochMs,
                    lastFiredAtEpochMs = lastFiredAtEpochMs ?: old.lastFiredAtEpochMs,
                )
                current[idx] = next
                updated = next
                prefs[KEY_REMINDERS] = json.encodeToString(reminderListSerializer, current)
            }
        }
        return updated
    }

    suspend fun saveTimer(record: TemporalTimerRecord) {
        dataStore.edit { prefs ->
            val current = decodeList(prefs[KEY_TIMERS], timerListSerializer).toMutableList()
            val idx = current.indexOfFirst { it.id == record.id }
            if (idx >= 0) current[idx] = record else current.add(record)
            prefs[KEY_TIMERS] = json.encodeToString(
                timerListSerializer,
                current.sortedByDescending { it.startedAtEpochMs }.take(MAX_STORED_ITEMS),
            )
        }
    }

    suspend fun cancelTimer(id: String): TemporalTimerRecord? {
        return updateTimerStatus(id, TimerStatus.CANCELLED)
    }

    suspend fun completeTimer(id: String): TemporalTimerRecord? {
        return updateTimerStatus(id, TimerStatus.COMPLETED)
    }

    private suspend fun updateTimerStatus(id: String, status: TimerStatus): TemporalTimerRecord? {
        var updated: TemporalTimerRecord? = null
        dataStore.edit { prefs ->
            val current = decodeList(prefs[KEY_TIMERS], timerListSerializer).toMutableList()
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) {
                val next = current[idx].copy(status = status)
                current[idx] = next
                updated = next
                prefs[KEY_TIMERS] = json.encodeToString(timerListSerializer, current)
            }
        }
        return updated
    }

    suspend fun hasRecentCalendarEvent(
        fingerprint: String,
        nowEpochMs: Long,
        windowMs: Long = CALENDAR_DEDUP_WINDOW_MS,
    ): Boolean {
        val prefs = dataStore.data.first()
        val map = decodeMap(prefs[KEY_CALENDAR_DEDUP])
        val recordedAt = map[fingerprint] ?: return false
        return (nowEpochMs - recordedAt) in 0L..windowMs
    }

    suspend fun recordCalendarEvent(fingerprint: String, nowEpochMs: Long) {
        dataStore.edit { prefs ->
            val current = decodeMap(prefs[KEY_CALENDAR_DEDUP]).toMutableMap()
            val cutoff = nowEpochMs - CALENDAR_DEDUP_WINDOW_MS
            current.entries.removeAll { it.value < cutoff }
            current[fingerprint] = nowEpochMs
            prefs[KEY_CALENDAR_DEDUP] = json.encodeToString(dedupMapSerializer, current)
        }
    }

    private fun <T> decodeList(
        raw: String?,
        serializer: kotlinx.serialization.KSerializer<List<T>>,
    ): List<T> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString(serializer, raw) }.getOrDefault(emptyList())
    }

    private fun decodeMap(raw: String?): Map<String, Long> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching { json.decodeFromString(dedupMapSerializer, raw) }.getOrDefault(emptyMap())
    }

    @androidx.annotation.VisibleForTesting
    internal suspend fun clearAll() {
        dataStore.edit { it.clear() }
    }

    companion object {
        private val KEY_REMINDERS = stringPreferencesKey("reminders_json")
        private val KEY_TIMERS = stringPreferencesKey("timers_json")
        private val KEY_CALENDAR_DEDUP = stringPreferencesKey("calendar_dedup_json")
        private const val MAX_STORED_ITEMS = 100
        const val CALENDAR_DEDUP_WINDOW_MS = 10 * 60 * 1000L
    }
}

/**
 * Shared singleton-backed factory used by WorkManager workers and BroadcastReceivers
 * without requiring custom HiltWorkerFactory configuration.
 */
object TemporalStoreFactory {
    private val sharedJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun create(context: Context): TemporalStore =
        TemporalStore(context.applicationContext, sharedJson)
}
