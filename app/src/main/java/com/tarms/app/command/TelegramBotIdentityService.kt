package com.tarms.app.command

import android.content.Context
import com.tarms.app.networking.api.TelegramBotApi
import com.tarms.app.networking.dto.BotCommandDto
import com.tarms.app.networking.dto.SetMyCommandsRequestDto
import com.tarms.app.networking.dto.SetMyDescriptionRequestDto
import com.tarms.app.networking.dto.SetMyNameRequestDto
import com.tarms.app.networking.dto.SetMyShortDescriptionRequestDto
import com.tarms.app.presentation.brand.TARMSBrandSystem
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.TelegramCredentialVault
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Honest, typed synchronization status for each Telegram branding surface.
 * Never reports fake success for Telegram Bot API limitations (e.g., profile photo).
 */
enum class BrandingSyncStatus(val label: String) {
    SUCCESS("Verified"),
    FAILED("Failed"),
    NOT_SUPPORTED_BY_BOT_API("Not Supported by Bot API"),
    OWNER_ACTION_REQUIRED("Owner Action Required"),
    NOT_RUN("Not Run"),
}

data class BrandingItemResult(
    val key: String,
    val label: String,
    val status: BrandingSyncStatus,
    val detail: String,
    val expectedValue: String? = null,
    val actualValue: String? = null,
)

data class BotIdentitySnapshot(
    val botId: Long = 0L,
    val botUsername: String = "",
    val displayName: String = "",
    val description: String = "",
    val shortDescription: String = "",
    val commands: List<BotCommandDto> = emptyList(),
    val hasProfilePhoto: Boolean? = null,
)

data class BotIdentityChangePreview(
    val current: BotIdentitySnapshot,
    val proposedName: String,
    val proposedDescription: String,
    val proposedShortDescription: String,
    val proposedCommands: List<BotCommandDto>,
    val manualBotFatherRequired: List<String>,
)

data class BotIdentityVerificationReport(
    val botUsername: String = "",
    val botDisplayNameStatus: BrandingItemResult = notRunItem("display_name", "Bot Display Name"),
    val descriptionStatus: BrandingItemResult = notRunItem("description", "Bot Description"),
    val shortDescriptionStatus: BrandingItemResult = notRunItem("short_description", "Bot Short Description"),
    val commandMenuStatus: BrandingItemResult = notRunItem("commands", "Command Menu"),
    val profilePhotoStatus: BrandingItemResult = BrandingItemResult(
        key = "profile_photo",
        label = "Bot Profile Photo",
        status = BrandingSyncStatus.NOT_RUN,
        detail = "Ready to upload via Bot API 9.4 setMyProfilePhoto using the JPEG derivative of assets/logo.png.",
    ),
    val miniAppStatus: BrandingItemResult = BrandingItemResult(
        key = "mini_app",
        label = "Mini App Menu Button",
        status = BrandingSyncStatus.OWNER_ACTION_REQUIRED,
        detail = "Deployment-ready bundle in mini-app/ (not deployed). Host over HTTPS and configure via @BotFather -> /setmenubutton.",
    ),
    val welcomeExperienceStatus: BrandingItemResult = notRunItem("welcome", "Welcome Experience"),
    val verifiedAtEpochMs: Long? = null,
    val isSyncInProgress: Boolean = false,
    val overallSummary: String = "Branding sync has not run yet.",
) {
    val allItems: List<BrandingItemResult>
        get() = listOf(
            botDisplayNameStatus,
            descriptionStatus,
            shortDescriptionStatus,
            commandMenuStatus,
            welcomeExperienceStatus,
            profilePhotoStatus,
            miniAppStatus,
        )

    val allApiManagedSucceeded: Boolean
        get() = botDisplayNameStatus.status == BrandingSyncStatus.SUCCESS &&
            descriptionStatus.status == BrandingSyncStatus.SUCCESS &&
            shortDescriptionStatus.status == BrandingSyncStatus.SUCCESS &&
            commandMenuStatus.status == BrandingSyncStatus.SUCCESS

    companion object {
        fun notRunItem(key: String, label: String): BrandingItemResult = BrandingItemResult(
            key = key,
            label = label,
            status = BrandingSyncStatus.NOT_RUN,
            detail = "Not synchronized yet.",
        )
    }
}

data class BotIdentityApplyResult(
    val succeeded: Boolean,
    val backupSnapshot: BotIdentitySnapshot?,
    val appliedItems: List<String>,
    val failedItems: List<String>,
    val message: String,
    val verifiedSnapshot: BotIdentitySnapshot? = null,
    val verificationReport: BotIdentityVerificationReport? = null,
)

/**
 * Official T.A.R.M.S. Telegram Bot Identity inspector, owner-approved updater, and verifier.
 *
 * - Guards against concurrent duplicate updates using [syncMutex].
 * - Never overwrites bot identity without explicit [confirmedByOwner] approval.
 * - Never exposes or logs the Bot Token (every message passes through [SecurityValidator.redactSecrets]).
 * - Supports post-update read-back verification (`getMe`, `getMyName`, `getMyDescription`,
 *   `getMyShortDescription`, `getMyCommands`) comparing actual vs expected official values.
 * - Uploads the bundled JPEG derivative of `assets/logo.png` via official Telegram Bot API 9.4
 *   `setMyProfilePhoto` (`InputProfilePhotoStatic`) with optional `getUserProfilePhotos` presence
 *   verification, and honestly reports [BrandingSyncStatus.NOT_SUPPORTED_BY_BOT_API] if an older
 *   Bot API server rejects the method.
 */
@Singleton
class TelegramBotIdentityService private constructor(
    private val appContext: Context?,
    private val telegramBotApi: TelegramBotApi,
    private val credentialVault: TelegramCredentialVault,
    private val securityValidator: SecurityValidator,
    @Suppress("UNUSED_PARAMETER") constructorTag: Byte,
) {
    @Inject
    constructor(
        @ApplicationContext context: Context,
        telegramBotApi: TelegramBotApi,
        credentialVault: TelegramCredentialVault,
        securityValidator: SecurityValidator,
    ) : this(
        appContext = context,
        telegramBotApi = telegramBotApi,
        credentialVault = credentialVault,
        securityValidator = securityValidator,
        constructorTag = 0,
    )

    /**
     * Backwards-compatible 3-arg constructor for unit tests without an Android Context.
     */
    constructor(
        telegramBotApi: TelegramBotApi,
        credentialVault: TelegramCredentialVault,
        securityValidator: SecurityValidator,
    ) : this(
        appContext = null,
        telegramBotApi = telegramBotApi,
        credentialVault = credentialVault,
        securityValidator = securityValidator,
        constructorTag = 0,
    )

    internal var telegramApiBaseUrl: String = "https://api.telegram.org"
    internal var nowEpochMsProvider: () -> Long = { System.currentTimeMillis() }
    internal var customBotAvatarLoaderForTest: (() -> ByteArray?)? = null

    private val syncMutex = Mutex()
    private val reportFlow = MutableStateFlow(BotIdentityVerificationReport())
    val verificationReport: StateFlow<BotIdentityVerificationReport> = reportFlow.asStateFlow()

    /**
     * Only registers commands that have real handlers in [TelegramCommandPoller].
     */
    fun officialBotCommands(): List<BotCommandDto> = listOf(
        BotCommandDto("start", "Open T.A.R.M.S. welcome & interactive Command Center"),
        BotCommandDto("menu", "Display the T.A.R.M.S. Command Center menu"),
        BotCommandDto("controls", "Android settings, flashlight, lock & call controls"),
        BotCommandDto("tasks", "View live session task monitor & status"),
        BotCommandDto("status", "Check Telegram connection & polling health"),
        BotCommandDto("voice", "Voice Intelligence capabilities & usage"),
        BotCommandDto("lang", "Switch language (English, Bangla, Banglish)"),
        BotCommandDto("settings", "Personalization, style, permissions & disconnect"),
        BotCommandDto("help", "Command guide, examples & privacy rules"),
    )

    fun manualBotFatherActions(): List<String> = listOf(
        "Telegram Mini App menu button: host mini-app/ over HTTPS and configure via @BotFather -> /setmenubutton",
        "Bot profile photo fallback (only if server lacks Bot API 9.4 setMyProfilePhoto): upload assets/logo.png via @BotFather -> /setuserpic",
        "Inline mode / privacy mode settings: configure in @BotFather if needed later",
    )

    fun recordWelcomeOutcome(
        succeeded: Boolean,
        detail: String,
    ) {
        val current = reportFlow.value
        val status = if (succeeded) BrandingSyncStatus.SUCCESS else BrandingSyncStatus.FAILED
        reportFlow.value = current.copy(
            welcomeExperienceStatus = BrandingItemResult(
                key = "welcome",
                label = "Welcome Experience",
                status = status,
                detail = securityValidator.redactSecrets(detail),
            ),
        )
    }

    fun resetReport() {
        reportFlow.value = BotIdentityVerificationReport()
    }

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
                botId = me?.id ?: 0L,
                botUsername = me?.username.orEmpty(),
                displayName = name?.takeIf { it.isNotBlank() } ?: me?.firstName.orEmpty(),
                description = desc.orEmpty(),
                shortDescription = shortDesc.orEmpty(),
                commands = cmds,
            )
        } catch (c: CancellationException) {
            throw c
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

    suspend fun applyAndVerifyOfficialIdentity(
        confirmedByOwner: Boolean,
        updateName: Boolean = true,
        updateDescription: Boolean = true,
        updateCommands: Boolean = true,
        updateProfilePhoto: Boolean = true,
    ): BotIdentityApplyResult = applyOfficialIdentity(
        confirmedByOwner = confirmedByOwner,
        updateName = updateName,
        updateDescription = updateDescription,
        updateCommands = updateCommands,
        verifyAfterApply = true,
        updateProfilePhoto = updateProfilePhoto,
    )

    suspend fun applyOfficialIdentity(
        confirmedByOwner: Boolean,
        updateName: Boolean = true,
        updateDescription: Boolean = true,
        updateCommands: Boolean = true,
        verifyAfterApply: Boolean = false,
        updateProfilePhoto: Boolean = false,
    ): BotIdentityApplyResult {
        if (!confirmedByOwner) {
            val report = reportFlow.value.copy(
                overallSummary = "Owner approval is required before updating Telegram bot identity.",
            )
            reportFlow.value = report
            return BotIdentityApplyResult(
                succeeded = false,
                backupSnapshot = null,
                appliedItems = emptyList(),
                failedItems = emptyList(),
                message = "Owner confirmation required before updating Telegram bot identity.",
                verificationReport = report,
            )
        }

        if (!syncMutex.tryLock()) {
            return BotIdentityApplyResult(
                succeeded = false,
                backupSnapshot = null,
                appliedItems = emptyList(),
                failedItems = emptyList(),
                message = "A Telegram branding sync is already in progress.",
                verificationReport = reportFlow.value,
            )
        }

        try {
            val creds = credentialVault.load()
            if (creds == null || creds.botToken.isBlank()) {
                val failedReport = reportFlow.value.copy(
                    isSyncInProgress = false,
                    overallSummary = "Telegram bot is not connected.",
                )
                reportFlow.value = failedReport
                return BotIdentityApplyResult(
                    succeeded = false,
                    backupSnapshot = null,
                    appliedItems = emptyList(),
                    failedItems = emptyList(),
                    message = "Telegram bot is not connected.",
                    verificationReport = failedReport,
                )
            }

            reportFlow.value = reportFlow.value.copy(
                isSyncInProgress = true,
                overallSummary = "Synchronizing official T.A.R.M.S. bot identity…",
            )

            val backup = inspectCurrentIdentity()
            val base = telegramApiBaseUrl.trimEnd('/')
            val token = creds.botToken
            val applied = mutableListOf<String>()
            val failed = mutableListOf<String>()
            val itemErrors = mutableMapOf<String, String>()

            if (updateName) {
                val outcome = executeApiCall("setMyName") {
                    telegramBotApi.setMyName(
                        url = "$base/bot$token/setMyName",
                        request = SetMyNameRequestDto(TARMSBrandSystem.BOT_DISPLAY_NAME),
                    )
                }
                if (outcome.ok) applied += "setMyName" else {
                    failed += "setMyName"
                    itemErrors["setMyName"] = outcome.errorDetail
                }
            }

            if (updateDescription) {
                val descOutcome = executeApiCall("setMyDescription") {
                    telegramBotApi.setMyDescription(
                        url = "$base/bot$token/setMyDescription",
                        request = SetMyDescriptionRequestDto(TARMSBrandSystem.OFFICIAL_BOT_DESCRIPTION),
                    )
                }
                if (descOutcome.ok) applied += "setMyDescription" else {
                    failed += "setMyDescription"
                    itemErrors["setMyDescription"] = descOutcome.errorDetail
                }

                val shortOutcome = executeApiCall("setMyShortDescription") {
                    telegramBotApi.setMyShortDescription(
                        url = "$base/bot$token/setMyShortDescription",
                        request = SetMyShortDescriptionRequestDto(TARMSBrandSystem.OFFICIAL_BOT_SHORT_DESCRIPTION),
                    )
                }
                if (shortOutcome.ok) applied += "setMyShortDescription" else {
                    failed += "setMyShortDescription"
                    itemErrors["setMyShortDescription"] = shortOutcome.errorDetail
                }
            }

            if (updateCommands) {
                val cmdOutcome = executeApiCall("setMyCommands") {
                    telegramBotApi.setMyCommands(
                        url = "$base/bot$token/setMyCommands",
                        request = SetMyCommandsRequestDto(officialBotCommands()),
                    )
                }
                if (cmdOutcome.ok) applied += "setMyCommands" else {
                    failed += "setMyCommands"
                    itemErrors["setMyCommands"] = cmdOutcome.errorDetail
                }
            }

            val photoItem = if (updateProfilePhoto) {
                val photoOutcome = syncProfilePhotoInternal(
                    base = base,
                    token = token,
                    botId = backup?.botId ?: 0L,
                    verifyAfterApply = verifyAfterApply,
                )
                when (photoOutcome.status) {
                    BrandingSyncStatus.SUCCESS -> applied += "setMyProfilePhoto"
                    BrandingSyncStatus.FAILED -> {
                        failed += "setMyProfilePhoto"
                        itemErrors["setMyProfilePhoto"] = photoOutcome.detail
                    }
                    else -> Unit
                }
                photoOutcome
            } else {
                reportFlow.value.profilePhotoStatus
            }

            val verifiedSnapshot = if (verifyAfterApply) inspectCurrentIdentity() else null
            val verifiedAt = nowEpochMsProvider()
            val expectedCommands = officialBotCommands()

            val finalPhotoItem = if (
                updateProfilePhoto &&
                photoItem.status == BrandingSyncStatus.SUCCESS &&
                verifyAfterApply &&
                (backup?.botId ?: 0L) == 0L &&
                (verifiedSnapshot?.botId ?: 0L) > 0L
            ) {
                verifyProfilePhotoPresence(
                    base = base,
                    token = token,
                    botId = verifiedSnapshot!!.botId,
                )
            } else {
                photoItem
            }

            val previousReport = reportFlow.value
            val nameItem = if (updateName) {
                buildFieldResult(
                    key = "display_name",
                    label = "Bot Display Name",
                    requested = true,
                    writeOk = "setMyName" in applied,
                    writeError = itemErrors["setMyName"],
                    expected = TARMSBrandSystem.BOT_DISPLAY_NAME,
                    actual = verifiedSnapshot?.displayName,
                    verifyAfterApply = verifyAfterApply,
                    hasSnapshot = verifiedSnapshot != null,
                )
            } else {
                previousReport.botDisplayNameStatus
            }
            val descItem = if (updateDescription) {
                buildFieldResult(
                    key = "description",
                    label = "Bot Description",
                    requested = true,
                    writeOk = "setMyDescription" in applied,
                    writeError = itemErrors["setMyDescription"],
                    expected = TARMSBrandSystem.OFFICIAL_BOT_DESCRIPTION,
                    actual = verifiedSnapshot?.description,
                    verifyAfterApply = verifyAfterApply,
                    hasSnapshot = verifiedSnapshot != null,
                )
            } else {
                previousReport.descriptionStatus
            }
            val shortItem = if (updateDescription) {
                buildFieldResult(
                    key = "short_description",
                    label = "Bot Short Description",
                    requested = true,
                    writeOk = "setMyShortDescription" in applied,
                    writeError = itemErrors["setMyShortDescription"],
                    expected = TARMSBrandSystem.OFFICIAL_BOT_SHORT_DESCRIPTION,
                    actual = verifiedSnapshot?.shortDescription,
                    verifyAfterApply = verifyAfterApply,
                    hasSnapshot = verifiedSnapshot != null,
                )
            } else {
                previousReport.shortDescriptionStatus
            }
            val commandsItem = if (updateCommands) {
                buildCommandsResult(
                    requested = true,
                    writeOk = "setMyCommands" in applied,
                    writeError = itemErrors["setMyCommands"],
                    expected = expectedCommands,
                    actual = verifiedSnapshot?.commands,
                    verifyAfterApply = verifyAfterApply,
                    hasSnapshot = verifiedSnapshot != null,
                )
            } else {
                previousReport.commandMenuStatus
            }

            if (updateProfilePhoto && finalPhotoItem.status == BrandingSyncStatus.FAILED && "setMyProfilePhoto" !in failed) {
                applied.remove("setMyProfilePhoto")
                failed += "setMyProfilePhoto"
                itemErrors["setMyProfilePhoto"] = finalPhotoItem.detail
            }

            val allRequestedVerified = listOf(
                updateName to nameItem,
                updateDescription to descItem,
                updateDescription to shortItem,
                updateCommands to commandsItem,
            ).all { (req, item) -> !req || item.status == BrandingSyncStatus.SUCCESS }

            val summary = securityValidator.redactSecrets(
                buildString {
                    append("Applied: ${applied.ifEmpty { listOf("none") }.joinToString(", ")}. ")
                    append("Failed: ${failed.ifEmpty { listOf("none") }.joinToString(", ")}.")
                    if (updateProfilePhoto && finalPhotoItem.status == BrandingSyncStatus.NOT_SUPPORTED_BY_BOT_API) {
                        append(" Profile photo requires Bot API 9.4 or manual @BotFather /setuserpic.")
                    }
                    if (verifyAfterApply) {
                        append(
                            if (verifiedSnapshot != null) {
                                if (allRequestedVerified) " Read-back verified." else " Read-back mismatch detected."
                            } else {
                                " Read-back verification unavailable."
                            },
                        )
                    }
                    if (itemErrors.isNotEmpty()) {
                        append(" Errors: ${itemErrors.entries.joinToString("; ") { "${it.key}=${it.value}" }}")
                    }
                },
            )

            val updatedReport = reportFlow.value.copy(
                botUsername = verifiedSnapshot?.botUsername?.takeIf { it.isNotBlank() }
                    ?: backup?.botUsername.orEmpty(),
                botDisplayNameStatus = nameItem,
                descriptionStatus = descItem,
                shortDescriptionStatus = shortItem,
                commandMenuStatus = commandsItem,
                profilePhotoStatus = finalPhotoItem,
                verifiedAtEpochMs = if (applied.isNotEmpty()) verifiedAt else reportFlow.value.verifiedAtEpochMs,
                isSyncInProgress = false,
                overallSummary = summary,
            )
            reportFlow.value = updatedReport

            return BotIdentityApplyResult(
                succeeded = failed.isEmpty() && applied.isNotEmpty() && (!verifyAfterApply || allRequestedVerified),
                backupSnapshot = backup,
                appliedItems = applied,
                failedItems = failed,
                message = summary,
                verifiedSnapshot = verifiedSnapshot,
                verificationReport = updatedReport,
            )
        } finally {
            syncMutex.unlock()
        }
    }

    private fun loadBotAvatarBytes(): ByteArray? {
        customBotAvatarLoaderForTest?.let { return it() }
        val context = appContext ?: return null
        return try {
            context.resources.openRawResource(TARMSBrandSystem.telegramBotAvatarRes).use { it.readBytes() }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun syncProfilePhotoInternal(
        base: String,
        token: String,
        botId: Long,
        verifyAfterApply: Boolean,
    ): BrandingItemResult {
        val bytes = loadBotAvatarBytes()
        if (bytes == null) {
            return BrandingItemResult(
                key = "profile_photo",
                label = "Bot Profile Photo",
                status = BrandingSyncStatus.OWNER_ACTION_REQUIRED,
                detail = "Bundled JPEG avatar derivative unavailable in this runtime context. Upload assets/logo.png via @BotFather -> /setuserpic.",
            )
        }
        if (!TARMSBrandSystem.isWelcomePhotoSizeSafe(bytes.size.toLong())) {
            return BrandingItemResult(
                key = "profile_photo",
                label = "Bot Profile Photo",
                status = BrandingSyncStatus.FAILED,
                detail = "Bot profile photo payload is empty or exceeds Telegram's 10 MB limit.",
            )
        }

        val photoSpec = """{"type":"static","photo":"attach://avatar"}"""
            .toRequestBody("text/plain; charset=utf-8".toMediaType())
        val avatarPart = MultipartBody.Part.createFormData(
            "avatar",
            TARMSBrandSystem.BOT_AVATAR_FILENAME,
            bytes.toRequestBody(TARMSBrandSystem.BOT_AVATAR_MIME.toMediaType()),
        )

        return try {
            val res = telegramBotApi.setMyProfilePhoto(
                url = "$base/bot$token/setMyProfilePhoto",
                photoSpecJson = photoSpec,
                avatar = avatarPart,
            )
            val body = res.body()
            if (res.isSuccessful && body?.ok == true && body.result != false) {
                if (verifyAfterApply && botId > 0L) {
                    verifyProfilePhotoPresence(base = base, token = token, botId = botId)
                } else {
                    BrandingItemResult(
                        key = "profile_photo",
                        label = "Bot Profile Photo",
                        status = BrandingSyncStatus.SUCCESS,
                        detail = "Uploaded via Bot API 9.4 setMyProfilePhoto (ok=true; presence check pending bot ID).",
                    )
                }
            } else {
                val code = res.code()
                val rawDesc = body?.description.orEmpty().ifBlank { res.errorBody()?.string().orEmpty() }
                val redactedDesc = securityValidator.redactSecrets(rawDesc.take(240))
                val lowerDesc = redactedDesc.lowercase()
                val isUnsupported = code == 404 ||
                    lowerDesc.contains("method not found") ||
                    lowerDesc.contains("unsupported") ||
                    lowerDesc.contains("not found")
                if (isUnsupported) {
                    BrandingItemResult(
                        key = "profile_photo",
                        label = "Bot Profile Photo",
                        status = BrandingSyncStatus.NOT_SUPPORTED_BY_BOT_API,
                        detail = "Server does not support Bot API 9.4 setMyProfilePhoto (HTTP $code). Upload assets/logo.png manually via @BotFather -> /setuserpic.",
                    )
                } else {
                    val reason = when (code) {
                        401 -> "Unauthorized (HTTP 401): token invalid or revoked."
                        403 -> "Forbidden (HTTP 403): bot lacks permission."
                        429 -> "Rate limited (HTTP 429): retry after ${body?.parameters?.retryAfter ?: "a moment"}s."
                        else -> "setMyProfilePhoto failed (HTTP $code)${if (redactedDesc.isNotBlank()) ": $redactedDesc" else "."}"
                    }
                    BrandingItemResult(
                        key = "profile_photo",
                        label = "Bot Profile Photo",
                        status = BrandingSyncStatus.FAILED,
                        detail = securityValidator.redactSecrets(reason),
                    )
                }
            }
        } catch (c: CancellationException) {
            throw c
        } catch (_: SocketTimeoutException) {
            BrandingItemResult(
                key = "profile_photo",
                label = "Bot Profile Photo",
                status = BrandingSyncStatus.FAILED,
                detail = "setMyProfilePhoto timed out.",
            )
        } catch (e: IOException) {
            BrandingItemResult(
                key = "profile_photo",
                label = "Bot Profile Photo",
                status = BrandingSyncStatus.FAILED,
                detail = securityValidator.redactSecrets("Network error during setMyProfilePhoto: ${e.message ?: "offline"}"),
            )
        } catch (e: Exception) {
            BrandingItemResult(
                key = "profile_photo",
                label = "Bot Profile Photo",
                status = BrandingSyncStatus.FAILED,
                detail = securityValidator.redactSecrets("Unexpected error during setMyProfilePhoto: ${e.message ?: "unknown"}"),
            )
        }
    }

    private suspend fun verifyProfilePhotoPresence(
        base: String,
        token: String,
        botId: Long,
    ): BrandingItemResult {
        return try {
            val res = telegramBotApi.getUserProfilePhotos(
                url = "$base/bot$token/getUserProfilePhotos",
                userId = botId,
                limit = 1,
            )
            val body = res.body()
            if (res.isSuccessful && body?.ok == true) {
                val count = body.result?.totalCount ?: 0
                if (count > 0) {
                    BrandingItemResult(
                        key = "profile_photo",
                        label = "Bot Profile Photo",
                        status = BrandingSyncStatus.SUCCESS,
                        detail = "Uploaded via Bot API 9.4 setMyProfilePhoto and confirmed present via getUserProfilePhotos (count=$count).",
                    )
                } else {
                    BrandingItemResult(
                        key = "profile_photo",
                        label = "Bot Profile Photo",
                        status = BrandingSyncStatus.FAILED,
                        detail = "setMyProfilePhoto returned ok, but getUserProfilePhotos reported 0 photos.",
                    )
                }
            } else {
                BrandingItemResult(
                    key = "profile_photo",
                    label = "Bot Profile Photo",
                    status = BrandingSyncStatus.SUCCESS,
                    detail = "Uploaded via Bot API 9.4 setMyProfilePhoto (ok=true; getUserProfilePhotos read-back returned HTTP ${res.code()}).",
                )
            }
        } catch (c: CancellationException) {
            throw c
        } catch (_: Exception) {
            BrandingItemResult(
                key = "profile_photo",
                label = "Bot Profile Photo",
                status = BrandingSyncStatus.SUCCESS,
                detail = "Uploaded via Bot API 9.4 setMyProfilePhoto (ok=true; getUserProfilePhotos read-back unavailable).",
            )
        }
    }

    private fun buildFieldResult(
        key: String,
        label: String,
        requested: Boolean,
        writeOk: Boolean,
        writeError: String?,
        expected: String,
        actual: String?,
        verifyAfterApply: Boolean,
        hasSnapshot: Boolean,
    ): BrandingItemResult {
        if (!requested) {
            return BrandingItemResult(key, label, BrandingSyncStatus.NOT_RUN, "Skipped by selection.", expected, actual)
        }
        if (!writeOk) {
            return BrandingItemResult(
                key = key,
                label = label,
                status = BrandingSyncStatus.FAILED,
                detail = securityValidator.redactSecrets(writeError ?: "Telegram rejected update."),
                expectedValue = expected,
                actualValue = actual,
            )
        }
        if (!verifyAfterApply) {
            return BrandingItemResult(
                key = key,
                label = label,
                status = BrandingSyncStatus.SUCCESS,
                detail = "Updated via Telegram Bot API (read-back skipped).",
                expectedValue = expected,
                actualValue = actual,
            )
        }
        if (!hasSnapshot) {
            return BrandingItemResult(
                key = key,
                label = label,
                status = BrandingSyncStatus.FAILED,
                detail = "Update returned ok, but read-back verification failed.",
                expectedValue = expected,
                actualValue = null,
            )
        }
        val matches = actual?.trim() == expected.trim()
        return if (matches) {
            BrandingItemResult(
                key = key,
                label = label,
                status = BrandingSyncStatus.SUCCESS,
                detail = "Applied and verified via Telegram read-back.",
                expectedValue = expected,
                actualValue = actual,
            )
        } else {
            BrandingItemResult(
                key = key,
                label = label,
                status = BrandingSyncStatus.FAILED,
                detail = "Telegram returned a different value on read-back.",
                expectedValue = expected,
                actualValue = actual,
            )
        }
    }

    private fun buildCommandsResult(
        requested: Boolean,
        writeOk: Boolean,
        writeError: String?,
        expected: List<BotCommandDto>,
        actual: List<BotCommandDto>?,
        verifyAfterApply: Boolean,
        hasSnapshot: Boolean,
    ): BrandingItemResult {
        val key = "commands"
        val label = "Command Menu"
        val expectedSummary = expected.joinToString(", ") { "/${it.command}" }
        val actualSummary = actual?.joinToString(", ") { "/${it.command}" }
        if (!requested) {
            return BrandingItemResult(key, label, BrandingSyncStatus.NOT_RUN, "Skipped by selection.", expectedSummary, actualSummary)
        }
        if (!writeOk) {
            return BrandingItemResult(
                key = key,
                label = label,
                status = BrandingSyncStatus.FAILED,
                detail = securityValidator.redactSecrets(writeError ?: "Telegram rejected setMyCommands."),
                expectedValue = expectedSummary,
                actualValue = actualSummary,
            )
        }
        if (!verifyAfterApply) {
            return BrandingItemResult(
                key = key,
                label = label,
                status = BrandingSyncStatus.SUCCESS,
                detail = "${expected.size} commands registered (read-back skipped).",
                expectedValue = expectedSummary,
                actualValue = actualSummary,
            )
        }
        if (!hasSnapshot || actual == null) {
            return BrandingItemResult(
                key = key,
                label = label,
                status = BrandingSyncStatus.FAILED,
                detail = "setMyCommands returned ok, but getMyCommands read-back failed.",
                expectedValue = expectedSummary,
                actualValue = null,
            )
        }
        val expectedNames = expected.map { it.command.lowercase() }.toSet()
        val actualNames = actual.map { it.command.lowercase() }.toSet()
        return if (actualNames == expectedNames) {
            BrandingItemResult(
                key = key,
                label = label,
                status = BrandingSyncStatus.SUCCESS,
                detail = "${actual.size} commands verified via getMyCommands.",
                expectedValue = expectedSummary,
                actualValue = actualSummary,
            )
        } else {
            BrandingItemResult(
                key = key,
                label = label,
                status = BrandingSyncStatus.FAILED,
                detail = "Command list mismatch on read-back.",
                expectedValue = expectedSummary,
                actualValue = actualSummary,
            )
        }
    }

    private data class ApiCallOutcome(
        val ok: Boolean,
        val errorDetail: String = "",
    )

    private suspend fun executeApiCall(
        methodName: String,
        block: suspend () -> Response<com.tarms.app.networking.dto.TelegramApiResponse<Boolean>>,
    ): ApiCallOutcome {
        return try {
            val res = block()
            val body = res.body()
            if (res.isSuccessful && body?.ok == true) {
                ApiCallOutcome(ok = true)
            } else {
                val code = res.code()
                val description = securityValidator.redactSecrets(body?.description.orEmpty())
                val reason = when (code) {
                    401 -> "Unauthorized (HTTP 401): token invalid or revoked."
                    403 -> "Forbidden (HTTP 403): bot lacks permission."
                    404 -> "Not found (HTTP 404): Telegram method unavailable."
                    429 -> "Rate limited (HTTP 429): retry after ${body?.parameters?.retryAfter ?: "a moment"}s."
                    else -> "$methodName failed (HTTP $code)${if (description.isNotBlank()) ": $description" else "."}"
                }
                ApiCallOutcome(ok = false, errorDetail = reason)
            }
        } catch (c: CancellationException) {
            throw c
        } catch (_: SocketTimeoutException) {
            ApiCallOutcome(ok = false, errorDetail = "$methodName timed out.")
        } catch (e: IOException) {
            ApiCallOutcome(
                ok = false,
                errorDetail = securityValidator.redactSecrets("Network error during $methodName: ${e.message ?: "offline"}"),
            )
        } catch (e: Exception) {
            ApiCallOutcome(
                ok = false,
                errorDetail = securityValidator.redactSecrets("Unexpected error during $methodName: ${e.message ?: "unknown"}"),
            )
        }
    }
}
