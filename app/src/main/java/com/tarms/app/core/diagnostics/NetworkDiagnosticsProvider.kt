package com.tarms.app.core.diagnostics

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.domain.model.NetworkDiagnosticResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetAddress
import javax.inject.Inject

interface NetworkDiagnosticsProvider {
    suspend fun runDiagnostics(
        backendBaseUrl: String,
        dnsHostname: String = "api.telegram.org",
    ): NetworkDiagnosticResult
}

class AndroidNetworkDiagnosticsProvider @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val timeProvider: TimeProvider,
) : NetworkDiagnosticsProvider {

    override suspend fun runDiagnostics(
        backendBaseUrl: String,
        dnsHostname: String,
    ): NetworkDiagnosticResult = withContext(Dispatchers.IO) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = cm?.activeNetwork
        val caps = if (network != null) cm.getNetworkCapabilities(network) else null

        val transport = when {
            caps == null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> "NONE"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "WIFI"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "CELLULAR"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ETHERNET"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "OTHER"
        }
        val isValidated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        val isMetered = caps != null && !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)

        val cleanHost = dnsHostname.trim().ifBlank { "api.telegram.org" }
        val dnsStartNs = System.nanoTime()
        val dnsResolved = runCatching {
            InetAddress.getAllByName(cleanHost).isNotEmpty()
        }.getOrDefault(false)
        val dnsLatencyMs = ((System.nanoTime() - dnsStartNs) / 1_000_000L).coerceAtLeast(0L)

        val normalizedBase = backendBaseUrl.trim().trimEnd('/')
        val probeUrl = if (normalizedBase.startsWith("https://")) {
            "$normalizedBase/v1/health"
        } else {
            ""
        }

        var httpStatusCode = 0
        var httpLatencyMs = -1L
        if (probeUrl.isNotEmpty()) {
            val httpStartNs = System.nanoTime()
            runCatching {
                val request = Request.Builder().url(probeUrl).get().build()
                okHttpClient.newCall(request).execute().use { response ->
                    httpStatusCode = response.code
                }
            }
            httpLatencyMs = ((System.nanoTime() - httpStartNs) / 1_000_000L).coerceAtLeast(0L)
        }

        NetworkDiagnosticResult(
            transport = transport,
            isValidated = isValidated,
            isMetered = isMetered,
            dnsHostname = cleanHost,
            dnsResolved = dnsResolved,
            dnsLatencyMs = dnsLatencyMs,
            httpEndpoint = probeUrl.ifEmpty { "Not configured (HTTPS endpoint required)" },
            httpStatusCode = httpStatusCode,
            httpLatencyMs = httpLatencyMs,
            capturedAtEpochMs = timeProvider.nowEpochMs(),
        )
    }
}
