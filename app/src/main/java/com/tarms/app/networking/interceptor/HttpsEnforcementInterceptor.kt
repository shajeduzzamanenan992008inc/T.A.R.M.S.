package com.tarms.app.networking.interceptor

import com.tarms.app.core.config.AppConfig
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

class HttpsEnforcementInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        if (!original.url.isHttps) {
            throw IOException("Security policy violation: cleartext HTTP requests are blocked by T.A.R.M.S.")
        }
        val hardenedRequest = original.newBuilder()
            .header("X-TARMS-Protocol", AppConfig.CLIENT_PROTOCOL_VERSION)
            .header("Accept", "application/json")
            .build()
        return chain.proceed(hardenedRequest)
    }
}
