package com.example.game2048.data.auth

import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

internal class SessionAuthorizationInterceptor(
    private val origin: HttpUrl,
    private val session: () -> AuthSession?
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val url = request.url
        if (url.scheme != origin.scheme || url.host != origin.host || url.port != origin.port) {
            throw IOException("Unexpected API origin")
        }
        val active = session() ?: throw IOException("Authentication required")
        return chain.proceed(request.newBuilder()
            .header("Authorization", "Bearer ${active.accessToken}")
            .build())
    }
}
