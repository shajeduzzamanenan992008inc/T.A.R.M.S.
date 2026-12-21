package com.tarms.app.intelligence.cloud

import com.tarms.app.command.CommandAction
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.security.validation.SecurityValidator
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

class Phase4CloudFallbackTest {

    private lateinit var server: MockWebServer
    private val json = Json { ignoreUnknownKeys = true }
    private val securityValidator = SecurityValidator()
    private val clock = object : TimeProvider {
        var now = 2_000_000L
        override fun nowEpochMs(): Long = now
    }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun providerFor(
        enabled: Boolean = true,
        endpointUrl: String = server.url("/v1/interpret").toString(),
        apiKey: String = "test-cloud-key-abc123",
        timeoutMs: Long = 1_500L,
        maxRequestsPerMinute: Int = 10,
        allowInsecureForTests: Boolean = true,
    ): OkHttpCloudIntelligenceProvider = OkHttpCloudIntelligenceProvider(
        config = CloudIntelligenceConfig(
            enabled = enabled,
            endpointUrl = endpointUrl,
            apiKey = apiKey,
            providerName = "mock-provider",
            timeoutMs = timeoutMs,
            maxRequestsPerMinute = maxRequestsPerMinute,
        ),
        baseClient = OkHttpClient(),
        json = json,
        securityValidator = securityValidator,
        timeProvider = clock,
        allowInsecureForTests = allowInsecureForTests,
    )

    @Test
    fun `disabled by default performs zero network requests`() = runTest {
        val defaultConfig = CloudIntelligenceConfig()
        assertFalse(defaultConfig.enabled)
        assertFalse(defaultConfig.isReady)

        val provider = providerFor(enabled = false)
        val result = provider.interpret(CloudCommandRequest("maybe turn down sound", "en"))
        assertEquals(CloudProviderResult.Disabled, result)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `rejects plaintext http endpoint when production HTTPS guard is active`() = runTest {
        val provider = providerFor(
            endpointUrl = "http://insecure.example.com/interpret",
            allowInsecureForTests = false,
        )
        val result = provider.interpret(CloudCommandRequest("wifi off", "en"))
        assertTrue(result is CloudProviderResult.InsecureEndpoint)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `sends minimal privacy payload and validates successful structured response`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"intent":"SET_VOLUME","parameters":{"percent":45},"language":"bn-Latn","confidence":0.92,"requires_confirmation":false}"""),
        )
        val provider = providerFor()
        val result = provider.interpret(CloudCommandRequest("ektu sound 45 kore dao", "bn-Latn"))
        assertTrue(result is CloudProviderResult.Success)
        val cmd = (result as CloudProviderResult.Success).command
        assertEquals(CommandAction.SetVolume(45), cmd.action)

        val recorded = server.takeRequest(2, TimeUnit.SECONDS)!!
        val body = recorded.body.readUtf8()
        assertTrue(body.contains(""""command":"ektu sound 45 kore dao""""))
        assertTrue(body.contains(""""language":"bn-Latn""""))
        assertTrue(body.contains(""""allowed_intents""""))
        // Ensure zero private device data keys exist in the outgoing payload
        assertFalse(body.contains("chatId"))
        assertFalse(body.contains("battery"))
        assertFalse(body.contains("contacts"))
        assertFalse(body.contains("sms"))
        assertFalse(body.contains("location"))
    }

    @Test
    fun `handles all 8 cloud failure modes gracefully without throwing or leaking API keys`() = runTest {
        val provider = providerFor(timeoutMs = 500L, maxRequestsPerMinute = 20)

        // 1. Timeout
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"intent":"WIFI_ON","parameters":{},"language":"en","confidence":0.9}""")
                .setBodyDelay(1_200, TimeUnit.MILLISECONDS),
        )
        assertTrue(provider.interpret(CloudCommandRequest("wifi", "en")) is CloudProviderResult.Timeout)

        // 2. Unauthorized (401 & 403)
        server.enqueue(MockResponse().setResponseCode(401).setBody("invalid key test-cloud-key-abc123"))
        val unauth401 = provider.interpret(CloudCommandRequest("wifi", "en"))
        assertTrue(unauth401 is CloudProviderResult.Unauthorized)
        assertFalse((unauth401 as CloudProviderResult.Unauthorized).reason.contains("test-cloud-key-abc123"))

        server.enqueue(MockResponse().setResponseCode(403).setBody("forbidden"))
        assertTrue(provider.interpret(CloudCommandRequest("wifi", "en")) is CloudProviderResult.Unauthorized)

        // 3. Rate limited (429)
        server.enqueue(MockResponse().setResponseCode(429).setBody("too many requests"))
        assertTrue(provider.interpret(CloudCommandRequest("wifi", "en")) is CloudProviderResult.RateLimited)

        // 4. Server error (500 & 503)
        server.enqueue(MockResponse().setResponseCode(500).setBody("oops"))
        assertTrue(provider.interpret(CloudCommandRequest("wifi", "en")) is CloudProviderResult.ServerError)
        server.enqueue(MockResponse().setResponseCode(503).setBody("unavailable"))
        assertTrue(provider.interpret(CloudCommandRequest("wifi", "en")) is CloudProviderResult.ServerError)

        // 5. Empty response
        server.enqueue(MockResponse().setResponseCode(200).setBody("   "))
        assertTrue(provider.interpret(CloudCommandRequest("wifi", "en")) is CloudProviderResult.EmptyResponse)

        // 6. Malformed JSON
        server.enqueue(MockResponse().setResponseCode(200).setBody("{not valid json"))
        assertTrue(provider.interpret(CloudCommandRequest("wifi", "en")) is CloudProviderResult.MalformedResponse)

        // 7. Invalid / unknown intent or out-of-range schema
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"intent":"READ_ALL_SMS","parameters":{},"language":"en","confidence":0.99}"""),
        )
        assertTrue(provider.interpret(CloudCommandRequest("read sms", "en")) is CloudProviderResult.InvalidSchema)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"intent":"SET_VOLUME","parameters":{"percent":999},"language":"en","confidence":0.99}"""),
        )
        assertTrue(provider.interpret(CloudCommandRequest("loud", "en")) is CloudProviderResult.InvalidSchema)

        // 8. Network unavailable (connection refused after shutdown)
        val offlineProvider = providerFor(endpointUrl = "http://127.0.0.1:1/unreachable", timeoutMs = 600L)
        assertTrue(offlineProvider.interpret(CloudCommandRequest("wifi", "en")) is CloudProviderResult.NetworkUnavailable)
    }

    @Test
    fun `local rate limit blocks excessive cloud fallback calls`() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"intent":"HELP","parameters":{},"language":"en","confidence":0.9}"""))
        val provider = providerFor(maxRequestsPerMinute = 1)
        assertTrue(provider.interpret(CloudCommandRequest("first", "en")) is CloudProviderResult.Success)
        assertTrue(provider.interpret(CloudCommandRequest("second", "en")) is CloudProviderResult.RateLimited)
        assertEquals(1, server.requestCount)
    }
}
