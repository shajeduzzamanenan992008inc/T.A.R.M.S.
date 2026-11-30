package com.tarms.app.networking.interceptor

import android.util.Log
import com.tarms.app.security.validation.SecurityValidator
import okhttp3.logging.HttpLoggingInterceptor

class RedactingHttpLogger(
    private val validator: SecurityValidator,
    private val sink: (String) -> Unit = { Log.d("TarmsHttp", it) },
) : HttpLoggingInterceptor.Logger {
    override fun log(message: String) {
        val safe = validator.redactSecrets(message)
        sink(safe)
    }
}
