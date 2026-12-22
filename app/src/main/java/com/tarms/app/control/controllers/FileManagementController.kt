package com.tarms.app.control.controllers

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import android.provider.OpenableColumns
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tarms.app.control.registry.ActionExecutionResult
import com.tarms.app.control.registry.ActionExecutionStatus
import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CREATE_AUTHORIZED_BACKUP
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CREATE_AUTHORIZED_ZIP
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_LIST_AUTHORIZED_FILES
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_FILE_PICKER
import com.tarms.app.intelligence.StructuredCommand
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

private val Context.authorizedFilesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tarms_authorized_saf_files",
)

@Serializable
data class AuthorizedFileEntry(
    val uriString: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val addedAtEpochMs: Long,
)

enum class PendingSafUiAction {
    OPEN_DOCUMENT_PICKER,
    CREATE_ZIP_DESTINATION,
    CREATE_BACKUP_DESTINATION,
}

interface FileManagementController {
    val authorizedFilesFlow: Flow<List<AuthorizedFileEntry>>
    val pendingUiAction: StateFlow<PendingSafUiAction?>
    fun clearPendingUiAction()
    suspend fun registerUserSelectedUri(uri: Uri): AppResult<AuthorizedFileEntry>
    suspend fun removeAuthorizedUri(uriString: String)
    suspend fun clearAllAuthorizedUris()
    suspend fun createZipFromAuthorizedFiles(outputUri: Uri): AppResult<String>
    suspend fun execute(commandId: String, command: StructuredCommand): ActionExecutionResult
}

/**
 * Strictly Storage Access Framework (SAF) compliant file controller.
 * - NEVER requests READ_EXTERNAL_STORAGE, READ_MEDIA_*, or MANAGE_EXTERNAL_STORAGE.
 * - ONLY accesses URIs explicitly selected by the device owner via Android's document picker.
 */
@Singleton
class AndroidFileManagementController internal constructor(
    private val context: Context,
    private val dataStore: DataStore<Preferences>,
    private val json: Json,
    private val timeProvider: TimeProvider,
) : FileManagementController {

    @Inject
    constructor(
        @ApplicationContext context: Context,
        json: Json,
        timeProvider: TimeProvider,
    ) : this(
        context = context,
        dataStore = context.authorizedFilesDataStore,
        json = json,
        timeProvider = timeProvider,
    )

    private val mutex = Mutex()
    private val pendingUiActionState = MutableStateFlow<PendingSafUiAction?>(null)
    override val pendingUiAction: StateFlow<PendingSafUiAction?> = pendingUiActionState.asStateFlow()

    override val authorizedFilesFlow: Flow<List<AuthorizedFileEntry>> = dataStore.data.map { prefs ->
        decodeEntries(prefs[KEY_AUTHORIZED_URIS])
    }

    override fun clearPendingUiAction() {
        pendingUiActionState.value = null
    }

    override suspend fun registerUserSelectedUri(uri: Uri): AppResult<AuthorizedFileEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, flags)
            }
            val meta = readMetadata(uri)
            mutex.withLock {
                dataStore.edit { prefs ->
                    val current = decodeEntries(prefs[KEY_AUTHORIZED_URIS])
                    val updated = (listOf(meta) + current.filterNot { it.uriString == meta.uriString })
                        .take(MAX_AUTHORIZED_FILES)
                    prefs[KEY_AUTHORIZED_URIS] = json.encodeToString(updated)
                }
            }
            AppResult.Success(meta)
        }.getOrElse { err ->
            AppResult.Failure("SAF_URI_REGISTER_FAILED", err.message ?: "Unable to authorize selected document URI.", err)
        }
    }

    override suspend fun removeAuthorizedUri(uriString: String) {
        mutex.withLock {
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    uriString.toUri(),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            dataStore.edit { prefs ->
                val updated = decodeEntries(prefs[KEY_AUTHORIZED_URIS]).filterNot { it.uriString == uriString }
                prefs[KEY_AUTHORIZED_URIS] = json.encodeToString(updated)
            }
        }
    }

    override suspend fun clearAllAuthorizedUris() {
        mutex.withLock {
            val current = decodeEntries(dataStore.data.first()[KEY_AUTHORIZED_URIS])
            current.forEach { entry ->
                runCatching {
                    context.contentResolver.releasePersistableUriPermission(
                        entry.uriString.toUri(),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
            }
            dataStore.edit { it.remove(KEY_AUTHORIZED_URIS) }
        }
    }

    override suspend fun createZipFromAuthorizedFiles(outputUri: Uri): AppResult<String> = withContext(Dispatchers.IO) {
        val entries = authorizedFilesFlow.first()
        if (entries.isEmpty()) {
            return@withContext AppResult.Failure(
                code = "NO_AUTHORIZED_FILES",
                message = "No user-authorized SAF files selected. Pick files first using Android's document picker.",
            )
        }
        return@withContext runCatching {
            val outStream = context.contentResolver.openOutputStream(outputUri)
                ?: throw IllegalStateException("Unable to open destination URI for writing ZIP archive.")
            var archivedCount = 0
            val usedNames = mutableSetOf<String>()
            ZipOutputStream(outStream).use { zip ->
                val buffer = ByteArray(8192)
                for (entry in entries) {
                    val uri = entry.uriString.toUri()
                    val input = context.contentResolver.openInputStream(uri) ?: continue
                    val safeName = sanitizeZipEntryName(entry.displayName, usedNames)
                    zip.putNextEntry(ZipEntry(safeName))
                    BufferedInputStream(input).use { bis ->
                        while (true) {
                            val read = bis.read(buffer)
                            if (read <= 0) break
                            zip.write(buffer, 0, read)
                        }
                    }
                    zip.closeEntry()
                    archivedCount++
                }
            }
            if (archivedCount == 0) {
                throw IllegalStateException("None of the authorized URIs could be read.")
            }
            AppResult.Success("Created ZIP archive containing $archivedCount owner-authorized file(s).")
        }.getOrElse { err ->
            AppResult.Failure("SAF_ZIP_FAILED", err.message ?: "Failed to create SAF ZIP archive.", err)
        }
    }

    override suspend fun execute(commandId: String, command: StructuredCommand): ActionExecutionResult {
        val now = timeProvider.nowEpochMs()
        val files = authorizedFilesFlow.first()
        return when (command.actionId) {
            ACTION_OPEN_FILE_PICKER -> {
                pendingUiActionState.value = PendingSafUiAction.OPEN_DOCUMENT_PICKER
                ActionExecutionResult(
                    commandId = commandId,
                    actionId = ACTION_OPEN_FILE_PICKER,
                    status = ActionExecutionStatus.NEEDS_USER_ACTION,
                    summary = "Queued Android Storage Access Framework document picker. Select files on device to grant explicit access.",
                    errorCode = "SAF_PICKER_PROMPTED",
                    userActionHint = "Tap 'Select Authorized Files' in T.A.R.M.S. AI Control Center.",
                    executedAtEpochMs = now,
                )
            }

            ACTION_LIST_AUTHORIZED_FILES -> {
                if (files.isEmpty()) {
                    ActionExecutionResult(
                        commandId = commandId,
                        actionId = ACTION_LIST_AUTHORIZED_FILES,
                        status = ActionExecutionStatus.NEEDS_USER_ACTION,
                        summary = "No SAF files have been authorized yet. Only user-picked files are accessible.",
                        errorCode = "NO_AUTHORIZED_FILES",
                        userActionHint = "Select files via the Storage Access Framework picker.",
                        executedAtEpochMs = now,
                    )
                } else {
                    val preview = files.take(15).joinToString("\n") {
                        "• ${it.displayName} (${formatBytes(it.sizeBytes)})"
                    }
                    ActionExecutionResult(
                        commandId = commandId,
                        actionId = ACTION_LIST_AUTHORIZED_FILES,
                        status = ActionExecutionStatus.SUCCESS,
                        summary = "${files.size} owner-authorized SAF file(s):\n$preview",
                        diagnosticsData = mapOf("authorizedFileCount" to files.size.toString()),
                        executedAtEpochMs = now,
                    )
                }
            }

            ACTION_CREATE_AUTHORIZED_ZIP,
            ACTION_CREATE_AUTHORIZED_BACKUP,
            -> {
                if (files.isEmpty()) {
                    pendingUiActionState.value = PendingSafUiAction.OPEN_DOCUMENT_PICKER
                    return ActionExecutionResult(
                        commandId = commandId,
                        actionId = command.actionId,
                        status = ActionExecutionStatus.NEEDS_USER_ACTION,
                        summary = "No user-authorized SAF files are selected yet. Select files first before creating a ZIP or backup.",
                        errorCode = "NO_AUTHORIZED_FILES",
                        userActionHint = "Select files with Android's SAF document picker.",
                        executedAtEpochMs = now,
                    )
                }
                pendingUiActionState.value = if (command.actionId == ACTION_CREATE_AUTHORIZED_BACKUP) {
                    PendingSafUiAction.CREATE_BACKUP_DESTINATION
                } else {
                    PendingSafUiAction.CREATE_ZIP_DESTINATION
                }
                ActionExecutionResult(
                    commandId = commandId,
                    actionId = command.actionId,
                    status = ActionExecutionStatus.NEEDS_USER_ACTION,
                    summary = "Ready to archive ${files.size} owner-authorized file(s). Choose destination archive URI on device via SAF Save dialog.",
                    errorCode = "SAF_DESTINATION_REQUIRED",
                    userActionHint = "Confirm the destination ZIP filename in Android's Create Document dialog.",
                    executedAtEpochMs = now,
                )
            }

            else -> ActionExecutionResult(
                commandId = commandId,
                actionId = command.actionId,
                status = ActionExecutionStatus.UNSUPPORTED,
                summary = "Unsupported file management action '${command.actionId}'.",
                errorCode = "UNSUPPORTED_ACTION",
                executedAtEpochMs = now,
            )
        }
    }

    private fun readMetadata(uri: Uri): AuthorizedFileEntry {
        var displayName = uri.lastPathSegment ?: "document"
        var sizeBytes = -1L
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        displayName = cursor.getString(nameIdx)?.takeIf { it.isNotBlank() } ?: displayName
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            }
        }
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty().ifBlank { "application/octet-stream" }
        return AuthorizedFileEntry(
            uriString = uri.toString(),
            displayName = displayName,
            mimeType = mime,
            sizeBytes = sizeBytes,
            addedAtEpochMs = timeProvider.nowEpochMs(),
        )
    }

    private fun sanitizeZipEntryName(raw: String, usedNames: MutableSet<String>): String {
        val cleanBase = raw
            .replace('\\', '_')
            .replace('/', '_')
            .replace("..", "_")
            .trim()
            .ifBlank { "file" }
        var candidate = cleanBase
        var index = 1
        while (!usedNames.add(candidate)) {
            candidate = "${index}_$cleanBase"
            index++
        }
        return candidate
    }

    private fun formatBytes(bytes: Long): String = when {
        bytes < 0L -> "size unknown"
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
        else -> "${bytes / (1024L * 1024L)} MB"
    }

    private fun decodeEntries(raw: String?): List<AuthorizedFileEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<AuthorizedFileEntry>>(raw) }.getOrDefault(emptyList())
    }

    private companion object {
        val KEY_AUTHORIZED_URIS = stringPreferencesKey("authorized_saf_file_entries")
        const val MAX_AUTHORIZED_FILES = 100
    }
}
