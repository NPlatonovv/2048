package com.example.game2048.data.auth

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.net.InetSocketAddress
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class SessionAuthorizationInterceptorTest {
    private val now = Instant.parse("2026-01-01T00:00:00Z")
    private val player = UUID.randomUUID()
    private fun session(token: String, expires: Instant = now.plusSeconds(3600)) =
        AuthSession(token, expires, player, "Player", (if (token == "old") "a" else "b").repeat(43), now.plusSeconds(86400))

    private class MemoryStore(var saved: AuthSession?) : SessionStore {
        override fun load() = saved
        override fun save(session: AuthSession) { saved = session }
        override fun clear() { saved = null }
    }

    private fun scenario(initial: AuthSession?, codes: List<Int>, block: (OkHttpClient, String, List<String>, AtomicInteger, MemoryStore) -> Unit) {
        val headers = CopyOnWriteArrayList<String>()
        val refreshes = AtomicInteger()
        val store = MemoryStore(initial)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val index = AtomicInteger()
        server.createContext("/") { exchange ->
            try {
                headers.add(exchange.requestHeaders.getFirst("Authorization") ?: "")
                exchange.sendResponseHeaders(codes.getOrElse(index.getAndIncrement()) { 500 }, -1)
            } finally { exchange.close() }
        }
        val manager = SessionManager(store, scope, Clock.fixed(now, ZoneOffset.UTC)) {
            assertEquals(initial?.refreshToken, it)
            refreshes.incrementAndGet()
            session("new")
        }
        server.start()
        val url = "http://127.0.0.1:${server.address.port}/"
        val client = OkHttpClient.Builder()
            .callTimeout(5, TimeUnit.SECONDS)
            .followRedirects(false)
            .addInterceptor(SessionAuthorizationInterceptor(url.toHttpUrl(), manager))
            .build()
        try {
            runBlocking { manager.awaitReady() }
            block(client, url, headers, refreshes, store)
        } finally {
            client.dispatcher.executorService.shutdownNow()
            client.connectionPool.evictAll()
            server.stop(0)
            scope.cancel()
        }
    }

    private fun get(client: OkHttpClient, url: String): Int =
        client.newCall(Request.Builder().url(url).build()).execute().use { it.code }

    @Test fun validAccessTokenIsAttachedWithoutRefresh() = scenario(session("old"), listOf(200)) { client, url, headers, refreshes, _ ->
        assertEquals(200, get(client, url))
        assertEquals(listOf("Bearer old"), headers)
        assertEquals(0, refreshes.get())
    }

    @Test fun expiredAccessTokenIsRefreshedBeforeRequest() = scenario(session("old", now), listOf(200)) { client, url, headers, refreshes, store ->
        assertEquals(200, get(client, url))
        assertEquals(listOf("Bearer new"), headers)
        assertEquals(1, refreshes.get())
        assertEquals("b".repeat(43), store.saved?.refreshToken)
    }

    @Test fun unauthorizedResponseRetriesWithNewToken() = scenario(session("old"), listOf(401, 200)) { client, url, headers, refreshes, _ ->
        assertEquals(200, get(client, url))
        assertEquals(listOf("Bearer old", "Bearer new"), headers)
        assertEquals(1, refreshes.get())
    }

    @Test fun secondUnauthorizedResponseDoesNotLoop() = scenario(session("old"), listOf(401, 401)) { client, url, headers, refreshes, _ ->
        assertEquals(401, get(client, url))
        assertEquals(listOf("Bearer old", "Bearer new"), headers)
        assertEquals(1, refreshes.get())
    }

    @Test fun foreignOriginIsRejectedBeforeNetwork() = scenario(session("old"), listOf(200)) { client, url, headers, refreshes, _ ->
        try { get(client, url.replace("127.0.0.1", "localhost")); fail("Expected IOException") }
        catch (_: IOException) { }
        assertTrue(headers.isEmpty())
        assertEquals(0, refreshes.get())
    }

    @Test fun signedOutRequestDoesNotReachServer() = scenario(null, listOf(200)) { client, url, headers, refreshes, _ ->
        try { get(client, url); fail("Expected IOException") }
        catch (_: IOException) { }
        assertTrue(headers.isEmpty())
        assertEquals(0, refreshes.get())
    }
}
