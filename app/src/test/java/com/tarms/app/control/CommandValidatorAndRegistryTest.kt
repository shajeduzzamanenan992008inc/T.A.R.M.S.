package com.tarms.app.control

import android.os.Build
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tarms.app.control.ledger.CommandExecutionLedger
import com.tarms.app.control.registry.ActionExecutionResult
import com.tarms.app.control.registry.ActionExecutionStatus
import com.tarms.app.control.registry.AndroidActionRegistry
import com.tarms.app.control.registry.CommandExecutionRequest
import com.tarms.app.control.registry.CommandOrigin
import com.tarms.app.control.validation.CommandValidationOutcome
import com.tarms.app.control.validation.CommandValidator
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.ManagedScope
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.RemoteSessionState
import com.tarms.app.domain.model.TelegramConnectionMetadata
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.intelligence.CommandLanguageHint
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CREATE_AUTHORIZED_ZIP
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_LOCK_DEVICE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_BRIGHTNESS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_VOLUME
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_UNINSTALL_APP
import com.tarms.app.intelligence.StructuredCommand
import com.tarms.app.security.vault.TelegramCredentialVault
import com.tarms.app.security.vault.TelegramCredentials
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CommandValidatorAndRegistryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val registry = AndroidActionRegistry()

    private class FakeVault(var creds: TelegramCredentials? = null) : TelegramCredentialVault {
        override fun save(credentials: TelegramCredentials) {
            creds = credentials
        }
        override fun load(): TelegramCredentials? = creds
        override fun hasCredentials(): Boolean = creds != null
        override fun clear() {
            creds = null
        }
    }

    private fun createDeps(
        name: String,
        sdkInt: Int = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
    ): Triple<TarmsPreferencesDataSource, CommandExecutionLedger, Pair<FakeVault, CommandValidator>> {
        val prefsStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(tempFolder.root, "${name}_prefs.preferences_pb") },
        )
        val ledgerStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(tempFolder.root, "${name}_ledger.preferences_pb") },
        )
        val prefs = TarmsPreferencesDataSource(prefsStore, json)
        val ledger = CommandExecutionLedger(ledgerStore, json)
        val vault = FakeVault()
        val validator = CommandValidator(
            registry = registry,
            ledger = ledger,
            prefs = prefs,
            telegramVault = vault,
            sdkIntProvider = { sdkInt },
        )
        return Triple(prefs, ledger, vault to validator)
    }

    private fun structured(actionId: String, params: Map<String, String> = emptyMap()) = StructuredCommand(
        actionId = actionId,
        parameters = params,
        confidence = 0.96f,
        detectedLanguage = CommandLanguageHint.ENGLISH,
        normalizedCommand = actionId.lowercase(),
        parserSource = "TEST",
    )

    @Test
    fun `registry defines unique action IDs with non-empty schemas`() {
        val specs = registry.allSpecs()
        assertTrue(specs.size >= 30)
        assertEquals(specs.size, specs.map { it.schema.actionId }.distinct().size)
    }

    @Test
    fun `rejects missing commandId, duplicate replay, and missing owner consent`() = runTest {
        val (prefs, ledger, pair) = createDeps("consent_replay")
        val (_, validator) = pair

        val missingId = validator.validate(
            CommandExecutionRequest(
                commandId = "  ",
                rawCommandText = "Volume 50%",
                structuredCommand = structured(ACTION_SET_VOLUME, mapOf("level_percent" to "50")),
                origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
                requestedAtEpochMs = 1_000L,
            ),
        )
        assertEquals("COMMAND_ID_MISSING", (missingId as CommandValidationOutcome.Rejected).code)

        val noConsent = validator.validate(
            CommandExecutionRequest(
                commandId = "cmd_1",
                rawCommandText = "Volume 50%",
                structuredCommand = structured(ACTION_SET_VOLUME, mapOf("level_percent" to "50")),
                origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
                requestedAtEpochMs = 1_000L,
            ),
        )
        assertEquals("OWNER_CONSENT_REQUIRED", (noConsent as CommandValidationOutcome.Rejected).code)

        prefs.saveConsent(ConsentRecord(isAccepted = true, acceptedAtEpochMs = 500L))
        ledger.recordExecution(
            CommandOrigin.IN_APP_OWNER_CONSOLE,
            ActionExecutionResult(
                commandId = "cmd_1",
                actionId = ACTION_SET_VOLUME,
                status = ActionExecutionStatus.SUCCESS,
                summary = "Done",
                executedAtEpochMs = 900L,
            ),
        )
        val replay = validator.validate(
            CommandExecutionRequest(
                commandId = "cmd_1",
                rawCommandText = "Volume 50%",
                structuredCommand = structured(ACTION_SET_VOLUME, mapOf("level_percent" to "50")),
                origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
                requestedAtEpochMs = 1_000L,
            ),
        )
        assertTrue(replay is CommandValidationOutcome.DuplicateReplay)
    }

    @Test
    fun `enforces Telegram chat ID authorization and backend pairing session checks`() = runTest {
        val (prefs, _, pair) = createDeps("auth_checks")
        val (vault, validator) = pair
        prefs.saveConsent(ConsentRecord(isAccepted = true, acceptedAtEpochMs = 500L))
        prefs.saveTelegramMetadata(
            TelegramConnectionMetadata(
                isConnected = true,
                botId = 123L,
                botUsername = "tarms_bot",
                chatIdMasked = "99•••11",
                mode = TelegramConnectionMode.DIRECT_HTTPS,
                verifiedAtEpochMs = 500L,
            ),
        )
        vault.creds = TelegramCredentials(botToken = "123456:ABCDEF", chatId = "99900011")

        val badSender = validator.validate(
            CommandExecutionRequest(
                commandId = "tg_1",
                rawCommandText = "Volume 50%",
                structuredCommand = structured(ACTION_SET_VOLUME, mapOf("level_percent" to "50")),
                origin = CommandOrigin.TELEGRAM_DIRECT,
                senderChatId = "88888888",
                requestedAtEpochMs = 1_000L,
            ),
        )
        assertEquals("UNAUTHORIZED_TELEGRAM_SENDER", (badSender as CommandValidationOutcome.Rejected).code)

        val goodSender = validator.validate(
            CommandExecutionRequest(
                commandId = "tg_2",
                rawCommandText = "Volume 50%",
                structuredCommand = structured(ACTION_SET_VOLUME, mapOf("level_percent" to "50")),
                origin = CommandOrigin.TELEGRAM_DIRECT,
                senderChatId = "99900011",
                requestedAtEpochMs = 1_000L,
            ),
        )
        assertTrue(goodSender is CommandValidationOutcome.Valid)

        val unpairedBackend = validator.validate(
            CommandExecutionRequest(
                commandId = "bk_1",
                rawCommandText = "Volume 50%",
                structuredCommand = structured(ACTION_SET_VOLUME, mapOf("level_percent" to "50")),
                origin = CommandOrigin.TELEGRAM_BACKEND_PROXY,
                deviceId = "dev_1",
                requestedAtEpochMs = 1_000L,
            ),
        )
        assertEquals("DEVICE_NOT_PAIRED", (unpairedBackend as CommandValidationOutcome.Rejected).code)

        prefs.savePairingState(
            PairingState.Paired(
                sessionId = "pair_1",
                operatorLabel = "Owner",
                pairedAtEpochMs = 500L,
                expiresAtEpochMs = 50_000L,
                grantedScopes = setOf(ManagedScope.SESSION_STATUS_SYNC),
                deviceId = "dev_1",
            ),
        )
        prefs.saveRemoteSessionState(
            RemoteSessionState(
                isActive = true,
                sessionId = "sess_1",
                deviceId = "dev_1",
                startedAtEpochMs = 600L,
                expiresAtEpochMs = 50_000L,
                isAuthorizedByServer = true,
            ),
        )
        val deviceMismatch = validator.validate(
            CommandExecutionRequest(
                commandId = "bk_2",
                rawCommandText = "Volume 50%",
                structuredCommand = structured(ACTION_SET_VOLUME, mapOf("level_percent" to "50")),
                origin = CommandOrigin.TELEGRAM_BACKEND_PROXY,
                deviceId = "dev_other",
                requestedAtEpochMs = 1_000L,
            ),
        )
        assertEquals("DEVICE_IDENTITY_MISMATCH", (deviceMismatch as CommandValidationOutcome.Rejected).code)
    }

    @Test
    fun `rejects out-of-range parameters, enforces SDK checks, and gates sensitive actions on owner confirmation`() = runTest {
        val (prefs, _, pairApi27) = createDeps("bounds_sdk", sdkInt = Build.VERSION_CODES.O_MR1)
        val (_, validator27) = pairApi27
        prefs.saveConsent(ConsentRecord(isAccepted = true, acceptedAtEpochMs = 500L))

        val highVolume = validator27.validate(
            CommandExecutionRequest(
                commandId = "b_1",
                rawCommandText = "Volume 150%",
                structuredCommand = structured(ACTION_SET_VOLUME, mapOf("level_percent" to "150")),
                origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
                requestedAtEpochMs = 1_000L,
            ),
        )
        assertEquals("INVALID_ACTION_PARAMETERS", (highVolume as CommandValidationOutcome.Rejected).code)

        val negativeBrightness = validator27.validate(
            CommandExecutionRequest(
                commandId = "b_2",
                rawCommandText = "Brightness -5%",
                structuredCommand = structured(ACTION_SET_BRIGHTNESS, mapOf("level_percent" to "-5")),
                origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
                requestedAtEpochMs = 1_000L,
            ),
        )
        assertEquals("INVALID_ACTION_PARAMETERS", (negativeBrightness as CommandValidationOutcome.Rejected).code)

        val lowSdkLock = validator27.validate(
            CommandExecutionRequest(
                commandId = "b_3",
                rawCommandText = "Lock phone",
                structuredCommand = structured(ACTION_LOCK_DEVICE),
                origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
                requestedAtEpochMs = 1_000L,
            ),
        )
        assertEquals("ANDROID_SDK_TOO_LOW", (lowSdkLock as CommandValidationOutcome.Rejected).code)

        val (prefs34, _, pairApi34) = createDeps("confirm_api34", sdkInt = Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        val (_, validator34) = pairApi34
        prefs34.saveConsent(ConsentRecord(isAccepted = true, acceptedAtEpochMs = 500L))

        listOf(
            structured(ACTION_LOCK_DEVICE),
            structured(ACTION_UNINSTALL_APP, mapOf("app_query" to "Chrome")),
            structured(ACTION_CREATE_AUTHORIZED_ZIP),
        ).forEachIndexed { idx, cmd ->
            val unconfirmed = validator34.validate(
                CommandExecutionRequest(
                    commandId = "conf_$idx",
                    rawCommandText = cmd.actionId,
                    structuredCommand = cmd,
                    origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
                    ownerConfirmed = false,
                    requestedAtEpochMs = 1_000L,
                ),
            )
            assertTrue("Expected NeedsOwnerConfirmation for ${cmd.actionId}", unconfirmed is CommandValidationOutcome.NeedsOwnerConfirmation)
        }

        val confirmed = validator34.validate(
            CommandExecutionRequest(
                commandId = "conf_ok",
                rawCommandText = "Lock phone",
                structuredCommand = structured(ACTION_LOCK_DEVICE),
                origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
                ownerConfirmed = true,
                requestedAtEpochMs = 1_000L,
            ),
        )
        assertTrue(confirmed is CommandValidationOutcome.Valid)
    }
}
