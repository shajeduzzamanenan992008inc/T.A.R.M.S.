package com.tarms.app.command

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreWorkflowCheckpointStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun createPrefs(scope: CoroutineScope, fileName: String): TarmsPreferencesDataSource {
        val file = tempFolder.root.resolve(fileName)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        return TarmsPreferencesDataSource(dataStore = dataStore, json = json)
    }

    @Test
    fun savePersistsAcrossFreshStoreHydrationAndClearRemovesIt() = runBlocking {
        val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val prefs = createPrefs(ioScope, "checkpoint_test.preferences_pb")
            val store = DataStoreWorkflowCheckpointStore(prefs = prefs, json = json, ioScope = ioScope)

            val checkpoint = WorkflowCheckpoint(
                runId = "wf-run-99",
                workflowId = AutomationWorkflowEngine.TEMPLATE_EVENING_QUIET_MODE,
                workflowVersion = 2,
                nextStepIndex = 2,
                completedStepIds = listOf("s1", "s2"),
                paused = true,
                updatedAtEpochMs = 1_750_000_000_000L,
            )

            store.save(checkpoint)
            assertEquals(checkpoint, store.load())

            withTimeout(5_000L) {
                prefs.workflowCheckpointJsonFlow.first { !it.isNullOrBlank() }
            }

            // Allow async flush to complete before testing hydration.
            delay(100)

            // Simulate a fresh store instance after process restart sharing the same DataStore.
            val restartedStore = DataStoreWorkflowCheckpointStore(prefs = prefs, json = json, ioScope = ioScope)
            assertNull(restartedStore.load())
            val hydrated = restartedStore.hydrate()
            assertNotNull(hydrated)
            assertEquals(checkpoint, hydrated)
            assertEquals(checkpoint, restartedStore.load())

            restartedStore.clear()
            assertNull(restartedStore.load())
            withTimeout(5_000L) {
                prefs.workflowCheckpointJsonFlow.first { it == null }
            }
            assertNull(prefs.workflowCheckpointJsonFlow.first())
        } finally {
            ioScope.cancel()
        }
    }

    @Test
    fun hydrateFailsClosedAndWipesCorruptJson() = runBlocking {
        val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val prefs = createPrefs(ioScope, "corrupt_checkpoint.preferences_pb")
            prefs.saveWorkflowCheckpointJson("{broken json payload!!!")

            val store = DataStoreWorkflowCheckpointStore(prefs = prefs, json = json, ioScope = ioScope)
            assertNull(store.hydrate())
            assertNull(store.load())
            assertNull(prefs.workflowCheckpointJsonFlow.first())
        } finally {
            ioScope.cancel()
        }
    }
}
