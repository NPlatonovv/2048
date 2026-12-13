package com.example.game2048.data.auth

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

class SessionRefreshFailureTest {
    private val now = Instant.parse("2026-01-01T00:00:00Z")
    private val old = AuthSession("old", now, UUID.randomUUID(), "Player", "a".repeat(43), now.plusSeconds(86400))
    private class MemoryStore(var saved: AuthSession?) : SessionStore {
        override fun load() = saved
        override fun save(session: AuthSession) { saved = session }
        override fun clear() { saved = null }
    }
    private fun checkFailure(refresh: suspend (String) -> AuthSession, cleared: Boolean) = runBlocking {
        val store = MemoryStore(old)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val manager = SessionManager(store, scope, Clock.fixed(now, ZoneOffset.UTC), refresh)
            manager.awaitReady()
            try { manager.accessSession(old); fail("Expected IOException") }
            catch (_: IOException) { }
            if (cleared) {
                assertNull(store.saved)
                assertTrue(manager.state.value is SessionState.SignedOut)
            } else {
                assertSame(old, store.saved)
                assertSame(old, manager.currentSession())
            }
        } finally { scope.cancel() }
    }
    private fun httpError(code: Int) = HttpException(Response.error<Unit>(code, "".toResponseBody()))
    @Test fun rejectedRefreshClearsSession() = checkFailure({ throw httpError(401) }, true)
    @Test fun unavailableServerPreservesSession() = checkFailure({ throw httpError(503) }, false)
    @Test fun responseForDifferentPlayerClearsSession() = checkFailure({
        AuthSession("new", now.plusSeconds(3600), UUID.randomUUID(), "Other", "b".repeat(43), now.plusSeconds(86400))
    }, true)
    @Test fun reusedRefreshTokenClearsSession() = checkFailure({
        AuthSession("new", now.plusSeconds(3600), old.playerId, "Player", old.refreshToken, now.plusSeconds(86400))
    }, true)
}
