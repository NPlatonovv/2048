package com.example.game2048.data.auth

import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.util.UUID

internal class SessionAuthorizationInterceptor(
    private val origin: HttpUrl,
    private val sessions: SessionManager
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val url = request.url
        if (url.scheme != origin.scheme || url.host != origin.host || url.port != origin.port) {
            throw IOException("Unexpected API origin")
        }
        val expected = request.tag(UUID::class.java)
        val active = sessionForRequest(expected = expected)
        if (chain.call().isCanceled()) throw IOException("Request cancelled")
        if (sessions.currentSession()?.playerId != active.playerId) throw IOException("Account changed")
        fun authorized(session: AuthSession) = request.newBuilder()
            .header("Authorization", "Bearer ${session.accessToken}").build()
        val response = chain.proceed(authorized(active))
        if (response.code != 401 || request.body?.isOneShot() == true || request.body?.isDuplex() == true) return response
        response.close()
        val renewed = sessionForRequest(active, true, expected)
        if (chain.call().isCanceled()) throw IOException("Request cancelled")
        if (sessions.currentSession()?.playerId != renewed.playerId) throw IOException("Account changed")
        return chain.proceed(authorized(renewed))
    }

    private fun sessionForRequest(previous: AuthSession? = null, force: Boolean = false, expected: UUID? = null): AuthSession = try {
        runBlocking {
            sessions.awaitReady()
            val observed = previous ?: sessions.currentSession() ?: throw IOException("Authentication required")
            if (expected != null && observed.playerId != expected) throw IOException("Account changed")
            sessions.accessSession(observed, force)
        }
    } catch (e: IOException) {
        throw e
    } catch (e: Exception) {
        throw IOException("Session unavailable", e)
    }
}
