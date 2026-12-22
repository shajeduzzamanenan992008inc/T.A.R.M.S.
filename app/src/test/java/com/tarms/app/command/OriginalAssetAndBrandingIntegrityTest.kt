package com.tarms.app.command

import com.tarms.app.domain.model.TelegramLanguagePreference
import com.tarms.app.networking.api.TelegramBotApi
import com.tarms.app.presentation.brand.TARMSBrandSystem
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.TelegramCredentialVault
import com.tarms.app.security.vault.TelegramCredentials
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Verifies byte-for-byte preservation of original assets (`assets/logo.png`,
 * `assets/tarms-welcome.png`), JPEG derivative integrity for Bot API 9.4 `setMyProfilePhoto`,
 * official Telegram Bot API character limits, multilingual welcome templates,
 * HTML escaping, and non-destructive single-item retry behavior.
 */
class OriginalAssetAndBrandingIntegrityTest {

    private fun resolveRepoFile(relativePath: String): File {
        val candidates = listOf(
            File(relativePath),
            File("..", relativePath),
        )
        return candidates.firstOrNull { it.isFile }
            ?: error("Could not locate '$relativePath' from working dir '${File(".").absolutePath}'")
    }

    private fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    @Test
    fun `original logo and welcome PNG assets are preserved byte-for-byte across repo`() {
        val origLogo = resolveRepoFile("assets/logo.png")
        val miniLogo = resolveRepoFile("mini-app/assets/logo.png")
        val androidLogo = resolveRepoFile("app/src/main/res/drawable-nodpi/tarms_original_logo.png")

        assertEquals(TARMSBrandSystem.ORIGINAL_LOGO_SHA256, sha256Hex(origLogo))
        assertEquals(TARMSBrandSystem.ORIGINAL_LOGO_SHA256, sha256Hex(miniLogo))
        assertEquals(TARMSBrandSystem.ORIGINAL_LOGO_SHA256, sha256Hex(androidLogo))

        val origWelcome = resolveRepoFile("assets/tarms-welcome.png")
        val miniWelcome = resolveRepoFile("mini-app/assets/tarms-welcome.png")
        val androidWelcomeDrawable = resolveRepoFile("app/src/main/res/drawable-nodpi/tarms_original_welcome.png")
        val androidWelcomeRaw = resolveRepoFile("app/src/main/res/raw/tarms_telegram_welcome_original.png")

        assertEquals(TARMSBrandSystem.ORIGINAL_WELCOME_SHA256, sha256Hex(origWelcome))
        assertEquals(TARMSBrandSystem.ORIGINAL_WELCOME_SHA256, sha256Hex(miniWelcome))
        assertEquals(TARMSBrandSystem.ORIGINAL_WELCOME_SHA256, sha256Hex(androidWelcomeDrawable))
        assertEquals(TARMSBrandSystem.ORIGINAL_WELCOME_SHA256, sha256Hex(androidWelcomeRaw))

        assertEquals("tarms-welcome.png", TARMSBrandSystem.WELCOME_PHOTO_FILENAME)
        assertEquals("image/png", TARMSBrandSystem.WELCOME_PHOTO_MIME)
    }

    @Test
    fun `bot avatar JPEG derivative exists, is valid JPEG, and matches baseline SHA-256`() {
        val avatar = resolveRepoFile("app/src/main/res/raw/tarms_bot_avatar.jpg")
        assertTrue(avatar.isFile)
        assertTrue(TARMSBrandSystem.isWelcomePhotoSizeSafe(avatar.length()))
        assertEquals(TARMSBrandSystem.BOT_AVATAR_DERIVATIVE_SHA256, sha256Hex(avatar))
        val header = avatar.inputStream().use { it.readNBytes(3) }
        assertEquals(3, header.size)
        assertEquals(0xFF.toByte(), header[0])
        assertEquals(0xD8.toByte(), header[1])
        assertEquals(0xFF.toByte(), header[2])
    }

    @Test
    fun `official Telegram identity text and commands stay within Bot API limits`() {
        assertTrue(TARMSBrandSystem.BOT_DISPLAY_NAME.length in 1..TARMSBrandSystem.TELEGRAM_MAX_BOT_NAME_CHARS)
        assertTrue(TARMSBrandSystem.OFFICIAL_BOT_DESCRIPTION.length in 1..TARMSBrandSystem.TELEGRAM_MAX_BOT_DESCRIPTION_CHARS)
        assertTrue(TARMSBrandSystem.OFFICIAL_BOT_SHORT_DESCRIPTION.length in 1..TARMSBrandSystem.TELEGRAM_MAX_BOT_SHORT_DESCRIPTION_CHARS)
        assertTrue(TARMSBrandSystem.OFFICIAL_BOT_DESCRIPTION.contains("Shajeduzzaman Enan"))

        val lowerDesc = TARMSBrandSystem.OFFICIAL_BOT_DESCRIPTION.lowercase()
        assertFalse(lowerDesc.contains("fully autonomous asi"))
        assertFalse(lowerDesc.contains("unlimited control"))

        val securityValidator = SecurityValidator()
        val dummyServer = MockWebServer().apply { start() }
        try {
            val api = Retrofit.Builder()
                .baseUrl(dummyServer.url("/"))
                .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(TelegramBotApi::class.java)
            val emptyVault = object : TelegramCredentialVault {
                override fun save(credentials: TelegramCredentials) {}
                override fun load(): TelegramCredentials? = null
                override fun hasCredentials(): Boolean = false
                override fun clear() {}
            }
            val commands = TelegramBotIdentityService(api, emptyVault, securityValidator).officialBotCommands()
            assertTrue(commands.isNotEmpty())
            val cmdRegex = Regex("^[a-z0-9_]{1,32}$")
            commands.forEach { cmd ->
                assertTrue("Invalid command name: ${cmd.command}", cmdRegex.matches(cmd.command))
                assertTrue(
                    "Invalid description length for /${cmd.command}: ${cmd.description.length}",
                    cmd.description.length in 3..TARMSBrandSystem.TELEGRAM_MAX_COMMAND_DESCRIPTION_CHARS,
                )
            }
        } finally {
            dummyServer.shutdown()
        }
    }

    @Test
    fun `multilingual welcome templates stay within caption limit and escape dynamic HTML`() {
        val languages = listOf(
            TelegramLanguagePreference.ENGLISH,
            TelegramLanguagePreference.BANGLA,
            TelegramLanguagePreference.BANGLISH,
        )
        languages.forEach { lang ->
            val msg = TelegramMessageTemplates.welcome(
                connected = true,
                language = lang,
                commandsProcessed = 7,
                pendingReplies = 1,
            )
            assertTrue(msg.textHtml.contains(TARMSBrandSystem.BOT_DISPLAY_NAME))
            assertTrue(msg.textHtml.contains("Shajeduzzaman Enan"))
            assertTrue((msg.photoCaptionHtml ?: "").length <= TelegramMessageTemplates.TELEGRAM_CAPTION_MAX)
            assertTrue(msg.replyMarkup!!.inlineKeyboard.flatten().all { !it.callbackData.isNullOrBlank() })
        }

        val knownCallbacks = setOf(
            TelegramMessageTemplates.CB_AI_CENTER,
            TelegramMessageTemplates.CB_CONTROLS,
            TelegramMessageTemplates.CB_VOICE,
            TelegramMessageTemplates.CB_TASKS,
            TelegramMessageTemplates.CB_DIAG,
            TelegramMessageTemplates.CB_LANG_MENU,
            TelegramMessageTemplates.CB_SETTINGS,
            TelegramMessageTemplates.CB_HISTORY,
            TelegramMessageTemplates.CB_HELP,
        )
        val menuCallbacks = TelegramMessageTemplates.mainMenuKeyboard().inlineKeyboard.flatten().mapNotNull { it.callbackData }.toSet()
        assertEquals(knownCallbacks, menuCallbacks)

        assertEquals(
            "&lt;b&gt;test&amp;&quot;x&quot;&lt;/b&gt;",
            TelegramMessageTemplates.escapeHtml("<b>test&\"x\"</b>"),
        )
    }

    @Test
    fun `single-item profile photo retry preserves previously verified text and command statuses`() = runTest {
        val server = MockWebServer()
        server.start()
        try {
            val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
            val api = Retrofit.Builder()
                .baseUrl(server.url("/"))
                .client(OkHttpClient.Builder().connectTimeout(1, TimeUnit.SECONDS).readTimeout(1, TimeUnit.SECONDS).build())
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(TelegramBotApi::class.java)
            val vault = object : TelegramCredentialVault {
                private var creds: TelegramCredentials? = TelegramCredentials("7123456789:MOCKTOKENABCDEFGHIJKLMNOPQRSTUVWX1234", "555987654")
                override fun save(credentials: TelegramCredentials) { creds = credentials }
                override fun load(): TelegramCredentials? = creds
                override fun hasCredentials(): Boolean = creds != null
                override fun clear() { creds = null }
            }
            val service = TelegramBotIdentityService(api, vault, SecurityValidator()).apply {
                telegramApiBaseUrl = server.url("/").toString().trimEnd('/')
                customBotAvatarLoaderForTest = { byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()) }
            }
            val expectedCmds = service.officialBotCommands().joinToString(",") { """{"command":"${it.command}","description":"desc"}""" }
            val photoAttempt = AtomicInteger(0)

            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val path = request.path.orEmpty()
                    return when {
                        path.contains("/setMyProfilePhoto") -> {
                            if (photoAttempt.incrementAndGet() == 1) {
                                MockResponse().setResponseCode(500).setBody("""{"ok":false,"description":"Temporary failure"}""")
                            } else {
                                MockResponse().setBody("""{"ok":true,"result":true}""")
                            }
                        }
                        path.contains("/getUserProfilePhotos") ->
                            MockResponse().setBody("""{"ok":true,"result":{"total_count":1}}""")
                        path.contains("/getMe") ->
                            MockResponse().setBody("""{"ok":true,"result":{"id":7123456789,"is_bot":true,"first_name":"${TARMSBrandSystem.BOT_DISPLAY_NAME}","username":"tarms_official_bot"}}""")
                        path.contains("/getMyName") ->
                            MockResponse().setBody("""{"ok":true,"result":{"name":"${TARMSBrandSystem.BOT_DISPLAY_NAME}"}}""")
                        path.contains("/getMyDescription") ->
                            MockResponse().setBody("""{"ok":true,"result":{"description":"${TARMSBrandSystem.OFFICIAL_BOT_DESCRIPTION}"}}""")
                        path.contains("/getMyShortDescription") ->
                            MockResponse().setBody("""{"ok":true,"result":{"short_description":"${TARMSBrandSystem.OFFICIAL_BOT_SHORT_DESCRIPTION}"}}""")
                        path.contains("/getMyCommands") ->
                            MockResponse().setBody("""{"ok":true,"result":[$expectedCmds]}""")
                        else -> MockResponse().setBody("""{"ok":true,"result":true}""")
                    }
                }
            }

            val initial = service.applyAndVerifyOfficialIdentity(confirmedByOwner = true)
            assertFalse(initial.succeeded)
            assertEquals(BrandingSyncStatus.SUCCESS, initial.verificationReport?.botDisplayNameStatus?.status)
            assertEquals(BrandingSyncStatus.FAILED, initial.verificationReport?.profilePhotoStatus?.status)

            val retried = service.applyAndVerifyOfficialIdentity(
                confirmedByOwner = true,
                updateName = false,
                updateDescription = false,
                updateCommands = false,
                updateProfilePhoto = true,
            )
            assertTrue(retried.succeeded)
            assertEquals(BrandingSyncStatus.SUCCESS, retried.verificationReport?.botDisplayNameStatus?.status)
            assertEquals(BrandingSyncStatus.SUCCESS, retried.verificationReport?.descriptionStatus?.status)
            assertEquals(BrandingSyncStatus.SUCCESS, retried.verificationReport?.shortDescriptionStatus?.status)
            assertEquals(BrandingSyncStatus.SUCCESS, retried.verificationReport?.commandMenuStatus?.status)
            assertEquals(BrandingSyncStatus.SUCCESS, retried.verificationReport?.profilePhotoStatus?.status)
            assertEquals(2, photoAttempt.get())
        } finally {
            server.shutdown()
        }
    }
}
