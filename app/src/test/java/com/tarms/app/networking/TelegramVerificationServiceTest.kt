package com.tarms.app.networking

import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.networking.api.TelegramBotApi
import com.tarms.app.networking.interceptor.HttpsEnforcementInterceptor
import com.tarms.app.security.validation.SecurityValidator
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

class TelegramVerificationServiceTest {

    private lateinit var server: MockWebServer
    private lateinit var service: DefaultTelegramVerificationService
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val validator = SecurityValidator()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()

        val testClient = OkHttpClient.Builder()
            .connectTimeout(1, TimeUnit.SECONDS)
            .readTimeout(1, TimeUnit.SECONDS)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(testClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

        service = DefaultTelegramVerificationService(
            telegramBotApi = retrofit.create(TelegramBotApi::class.java),
            validator = validator,
            json = json,
        ).apply {
            telegramApiBaseUrl = server.url("/").toString().trimEnd('/')
        }
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `direct HTTPS verification executes getMe, getChat, and sendChatAction typing`() = runTest {
        val token = "7123456789:AAFakeBotTokenExample_9876543210abcd"
        val chatId = "987654321"

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"result":{"id":7123456789,"is_bot":true,"first_name":"TARMS Guard","username":"tarms_guard_bot"}}""",
            ),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"result":{"id":987654321,"type":"private","first_name":"Owner"}}""",
            ),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody("""{"ok":true,"result":true}"""),
        )

        val result = service.verifyDirectHttpsConnection(token, chatId)
        assertTrue(result is AppResult.Success)
        val verified = (result as AppResult.Success).data
        assertEquals(7123456789L, verified.botId)
        assertEquals("tarms_guard_bot", verified.botUsername)
        assertEquals("Owner", verified.chatTitle)
        assertEquals(TelegramConnectionMode.DIRECT_HTTPS, verified.mode)

        val r1 = server.takeRequest()
        val r2 = server.takeRequest()
        val r3 = server.takeRequest()
        assertEquals("/bot$token/getMe", r1.path)
        assertTrue(r2.path.orEmpty().startsWith("/bot$token/getChat"))
        assertEquals("/bot$token/sendChatAction", r3.path)
        assertFalse(r3.path.orEmpty().contains("sendMessage"))
        assertTrue(r3.body.readUtf8().contains("typing"))
    }

    @Test
    fun `invalid token on getMe fails cleanly without exposing bot token`() = runTest {
        val token = "7123456789:AAFakeBotTokenExample_9876543210abcd"
        server.enqueue(
            MockResponse().setResponseCode(401).setBody("""{"ok":false,"description":"Unauthorized"}"""),
        )

        val result = service.verifyDirectHttpsConnection(token, "987654321")
        assertTrue(result is AppResult.Failure)
        val failure = result as AppResult.Failure
        assertEquals("TOKEN_REVOKED_OR_INVALID", failure.code)
        assertFalse(failure.message.contains(token))
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `transient Telegram server error is retried once and recovers when the API returns healthy`() = runTest {
        val token = "7123456789:AAFakeBotTokenExample_9876543210abcd"
        val chatId = "987654321"
        service.maxTransientRetries = 1

        server.enqueue(
            MockResponse().setResponseCode(503).setBody("""{"ok":false,"description":"Service Unavailable"}"""),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"result":{"id":7123456789,"is_bot":true,"first_name":"TARMS Guard","username":"tarms_guard_bot"}}""",
            ),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"result":{"id":987654321,"type":"private","first_name":"Owner"}}""",
            ),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody("""{"ok":true,"result":true}"""),
        )

        val result = service.verifyDirectHttpsConnection(token, chatId)
        assertTrue(result is AppResult.Success)
        assertEquals("tarms_guard_bot", (result as AppResult.Success).data.botUsername)
        assertEquals(4, server.requestCount)
    }

    @Test
    fun `persistent transient failure is bounded and never fabricates a connected result`() = runTest {
        val token = "7123456789:AAFakeBotTokenExample_9876543210abcd"
        service.maxTransientRetries = 1

        server.enqueue(
            MockResponse().setResponseCode(500).setBody("""{"ok":false,"description":"Internal Server Error"}"""),
        )
        server.enqueue(
            MockResponse().setResponseCode(502).setBody("""{"ok":false,"description":"Bad Gateway"}"""),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"result":{"id":7123456789,"is_bot":true,"first_name":"TARMS Guard","username":"tarms_guard_bot"}}""",
            ),
        )

        val result = service.verifyDirectHttpsConnection(token, "987654321")
        assertTrue(result is AppResult.Failure)
        assertEquals("TELEGRAM_SERVER_ERROR", (result as AppResult.Failure).code)
        assertFalse(result.message.contains(token))
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `network timeout reports a redacted failure instead of success`() = runTest {
        val token = "7123456789:AAFakeBotTokenExample_9876543210abcd"
        service.maxTransientRetries = 0
        server.enqueue(MockResponse().setSocketPolicy(okhttp3.mockwebserver.SocketPolicy.NO_RESPONSE))

        val result = service.verifyDirectHttpsConnection(token, "987654321")
        assertTrue(result is AppResult.Failure)
        val failure = result as AppResult.Failure
        assertEquals("NETWORK_VERIFICATION_FAILED", failure.code)
        assertFalse(failure.message.contains(token))
        assertFalse(failure.message.contains("AAFakeBotTokenExample"))
    }

    @Test
    fun `inaccessible chat on getChat fails without calling sendChatAction`() = runTest {
        val token = "7123456789:AAFakeBotTokenExample_9876543210abcd"
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"result":{"id":7123456789,"is_bot":true,"first_name":"TARMS Guard","username":"tarms_guard_bot"}}""",
            ),
        )
        server.enqueue(
            MockResponse().setResponseCode(400).setBody(
                """{"ok":false,"description":"Bad Request: chat not found"}""",
            ),
        )

        val result = service.verifyDirectHttpsConnection(token, "99999999")
        assertTrue(result is AppResult.Failure)
        val failure = result as AppResult.Failure
        assertEquals("CHAT_INACCESSIBLE", failure.code)
        assertTrue(failure.message.contains("chat not found"))
        assertFalse(failure.message.contains(token))
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `blocked sendChatAction fails communication test`() = runTest {
        val token = "7123456789:AAFakeBotTokenExample_9876543210abcd"
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"result":{"id":7123456789,"is_bot":true,"first_name":"TARMS Guard","username":"tarms_guard_bot"}}""",
            ),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"result":{"id":987654321,"type":"private","first_name":"Owner"}}""",
            ),
        )
        server.enqueue(
            MockResponse().setResponseCode(403).setBody(
                """{"ok":false,"description":"Forbidden: bot was blocked by the user"}""",
            ),
        )

        val result = service.verifyDirectHttpsConnection(token, "987654321")
        assertTrue(result is AppResult.Failure)
        assertEquals("COMMUNICATION_TEST_FAILED", (result as AppResult.Failure).code)
    }

    @Test
    fun `non-bot Telegram account rejected cleanly`() = runTest {
        val token = "7123456789:AAFakeBotTokenExample_9876543210abcd"
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"result":{"id":123456,"is_bot":false,"first_name":"Human","username":"human_user"}}""",
            ),
        )

        val result = service.verifyDirectHttpsConnection(token, "987654321")
        assertTrue(result is AppResult.Failure)
        assertEquals("NOT_A_BOT_ACCOUNT", (result as AppResult.Failure).code)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `HttpsEnforcementInterceptor rejects cleartext http requests`() {
        val client = OkHttpClient.Builder()
            .addInterceptor(HttpsEnforcementInterceptor())
            .build()
        val request = Request.Builder()
            .url("http://api.telegram.org/bot123456789:fake/getMe")
            .build()

        var thrown: IOException? = null
        try {
            client.newCall(request).execute()
        } catch (e: IOException) {
            thrown = e
        }
        assertTrue(thrown != null)
        assertTrue(thrown?.message.orEmpty().contains("HTTP"))
    }
}
