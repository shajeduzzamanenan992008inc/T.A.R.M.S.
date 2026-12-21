package com.tarms.app.command

import com.tarms.app.networking.api.TelegramBotApi
import com.tarms.app.networking.dto.BotCommandDto
import com.tarms.app.networking.dto.SetMyCommandsRequestDto
import com.tarms.app.networking.dto.SetMyDescriptionRequestDto
import com.tarms.app.networking.dto.SetMyNameRequestDto
import com.tarms.app.networking.dto.SetMyShortDescriptionRequestDto
import com.tarms.app.presentation.brand.TARMSBrandSystem
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.TelegramCredentialVault
import javax.inject.Inject
import javax.inject.Singleton

data class BotIdentitySnapshot(
    val botUsername: String = "",
    val displayName: String = "",
    val description: String = "",
    val shortDescription: String = "",
    val commands: List<BotCommandDto> = emptyList(),
)

data class BotIdentityChangePreview(
    val current: BotIdentitySnapshot,
    val proposedName: String,
    val proposedDescription: String,
    val proposedShortDescription: String,
    val proposedCommands: List<BotCommandDto>,
    val manualBotFatherRequired: List<String>,
)

data class BotIdentityApplyResult(
    val succeeded: Boolean,
    val backupSnapshot: BotIdentitySnapshot?,
    val appliedItems: List<String>,
    val failedItems: List<String>,
    val message: String,
)

/**
 * Explicit Bot Identity inspector & opt-in updater (Phase B15).
 *
 * - Never overwrites bot identity silently; callers should inspect [previewOfficialIdentity] first.
 * - Never exposes or logs the Bot Token.
 * - Clearly documents settings that Telegram requires configuring manually in @BotFather.
 */
@Singleton
class TelegramBotIdentityService @Inject constructor(
    private val telegramBotApi: TelegramBotApi,
    private val credentialVault: TelegramCredentialVault,
    private val securityValidator: SecurityValidator,
) {
    internal var telegramApiBaseUrl: String = "https://api.telegram.org"

    fun officialBotCommands(): List<BotCommandDto> = listOf(
        BotCommandDto("start", "Open T.A.R.M.S. welcome & main menu"),
        BotCommandDto("menu", "Interactive Command Center"),
        BotCommandDto("controls", "Android controls & quick actions"),
        BotCommandDto("tasks", "Live task monitor"),
        BotCommandDto("status", "Connection & polling status"),
        BotCommandDto("voice", "Voice Intelligence overview"),
        BotCommandDto("lang", "Language settings (EN/BN/Banglish)"),
        BotCommandDto("settings", "Personalization & disconnect"),
        BotCommandDto("help", "Command guide & examples"),
    )

    fun manualBotFatherActions(): List<String> = listOf(
        "Bot profile photo (upload assets/logo.png via @BotFather -> /setuserpic)",
        "Telegram Mini App button domain (configure hosted HTTPS URL via @BotFather -> /setmenubutton)",
        "Inline mode / privacy mode settings (if changed later)",
    )

    suspend fun inspectCurrentIdentity(): BotIdentitySnapshot? {
        val creds = credentialVault.load() ?: return null
        if (creds.botToken.isBlank()) return null
        val base = telegramApiBaseUrl.trimEnd('/')
        val token = creds.botToken
        return try {
            val me = telegramBotApi.getMe("$base/bot$token/getMe").body()?.result
            val name = telegramBotApi.getMyName("$base/bot$token/getMyName").body()?.result?.name
            val desc = telegramBotApi.getMyDescription("$base/bot$token/getMyDescription").body()?.result?.description
            val shortDesc = telegramBotApi.getMyShortDescription("$base/bot$token/getMyShortDescription").body()?.result?.shortDescription
            val cmds = telegramBotApi.getMyCommands("$base/bot$token/getMyCommands").body()?.result.orEmpty()
            BotIdentitySnapshot(
                botUsername = me?.username.orEmpty(),
                displayName = name ?: me?.firstName.orEmpty(),
                description = desc.orEmpty(),
                shortDescription = shortDesc.orEmpty(),
                commands = cmds,
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun previewOfficialIdentity(): BotIdentityChangePreview? {
        val current = inspectCurrentIdentity() ?: return null
        return BotIdentityChangePreview(
            current = current,
            proposedName = TARMSBrandSystem.BOT_DISPLAY_NAME,
            proposedDescription = TARMSBrandSystem.OFFICIAL_BOT_DESCRIPTION,
            proposedShortDescription = TARMSBrandSystem.OFFICIAL_BOT_SHORT_DESCRIPTION,
            proposedCommands = officialBotCommands(),
            manualBotFatherRequired = manualBotFatherActions(),
        )
    }

    suspend fun applyOfficialIdentity(
        confirmedByOwner: Boolean,
        updateName: Boolean = true,
        updateDescription: Boolean = true,
        updateCommands: Boolean = true,
    ): BotIdentityApplyResult {
        if (!confirmedByOwner) {
            return BotIdentityApplyResult(
                succeeded = false,
                backupSnapshot = null,
                appliedItems = emptyList(),
                failedItems = emptyList(),
                message = "Owner confirmation required before updating Telegram bot identity.",
            )
        }
        val creds = credentialVault.load()
        if (creds == null || creds.botToken.isBlank()) {
            return BotIdentityApplyResult(
                succeeded = false,
                backupSnapshot = null,
                appliedItems = emptyList(),
                failedItems = emptyList(),
                message = "Telegram bot is not connected.",
            )
        }
        val backup = inspectCurrentIdentity()
        val base = telegramApiBaseUrl.trimEnd('/')
        val token = creds.botToken
        val applied = mutableListOf<String>()
        val failed = mutableListOf<String>()

        if (updateName) {
            val ok = runCatching {
                val res = telegramBotApi.setMyName(
                    url = "$base/bot$token/setMyName",
                    request = SetMyNameRequestDto(TARMSBrandSystem.BOT_DISPLAY_NAME),
                )
                res.isSuccessful && res.body()?.ok == true
            }.getOrDefault(false)
            if (ok) applied += "setMyName" else failed += "setMyName"
        }

        if (updateDescription) {
            val okDesc = runCatching {
                val res = telegramBotApi.setMyDescription(
                    url = "$base/bot$token/setMyDescription",
                    request = SetMyDescriptionRequestDto(TARMSBrandSystem.OFFICIAL_BOT_DESCRIPTION),
                )
                res.isSuccessful && res.body()?.ok == true
            }.getOrDefault(false)
            if (okDesc) applied += "setMyDescription" else failed += "setMyDescription"

            val okShort = runCatching {
                val res = telegramBotApi.setMyShortDescription(
                    url = "$base/bot$token/setMyShortDescription",
                    request = SetMyShortDescriptionRequestDto(TARMSBrandSystem.OFFICIAL_BOT_SHORT_DESCRIPTION),
                )
                res.isSuccessful && res.body()?.ok == true
            }.getOrDefault(false)
            if (okShort) applied += "setMyShortDescription" else failed += "setMyShortDescription"
        }

        if (updateCommands) {
            val ok = runCatching {
                val res = telegramBotApi.setMyCommands(
                    url = "$base/bot$token/setMyCommands",
                    request = SetMyCommandsRequestDto(officialBotCommands()),
                )
                res.isSuccessful && res.body()?.ok == true
            }.getOrDefault(false)
            if (ok) applied += "setMyCommands" else failed += "setMyCommands"
        }

        val summary = securityValidator.redactSecrets(
            "Applied: ${applied.ifEmpty { listOf("none") }.joinToString(", ")}. Failed: ${failed.ifEmpty { listOf("none") }.joinToString(", ")}.",
        )
        return BotIdentityApplyResult(
            succeeded = failed.isEmpty() && applied.isNotEmpty(),
            backupSnapshot = backup,
            appliedItems = applied,
            failedItems = failed,
            message = summary,
        )
    }
}
