package com.example.game2048.data.online

import com.example.game2048.data.auth.AuthSession
import com.example.game2048.data.auth.SessionAuthorizationInterceptor
import com.example.game2048.data.auth.SessionManager
import com.example.game2048.data.auth.SessionStore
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
import java.time.Instant
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class ExpectedAccountInterceptorTest {
    @Test fun queuedOperationForAnotherAccountNeverReachesServer() = runBlocking {
        val player = UUID.randomUUID()
        val expected = UUID.randomUUID()
        val store = object : SessionStore {
            private var saved = AuthSession("active", Instant.now().plusSeconds(3600), player, "Player")
            override fun load() = saved
            override fun save(session: AuthSession) { saved = session }
            override fun clear() { }
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val manager = SessionManager(store, scope)
        val reached = AtomicInteger()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            reached.incrementAndGet()
            exchange.sendResponseHeaders(200, -1)
            exchange.close()
        }
        server.start()
        val url = "http://127.0.0.1:${server.address.port}/"
        val client = OkHttpClient.Builder().callTimeout(5, TimeUnit.SECONDS)
            .addInterceptor(SessionAuthorizationInterceptor(url.toHttpUrl(), manager)).build()
        try {
            manager.awaitReady()
            val request = Request.Builder().url(url).tag(UUID::class.java, expected).build()
            try {
                client.newCall(request).execute().use { fail("Unexpected network request") }
            } catch (_: IOException) { }
            assertEquals(0, reached.get())
            assertEquals(player, manager.currentSession()?.playerId)
        } finally {
            client.dispatcher.executorService.shutdownNow()
            client.connectionPool.evictAll()
            server.stop(0)
            scope.cancel()
        }
    }
}
