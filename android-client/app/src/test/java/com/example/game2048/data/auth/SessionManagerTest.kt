package com.example.game2048.data.auth

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

class SessionManagerTest {
    private val now = Instant.parse("2026-01-01T00:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)
    private fun session(expiry: Instant = now.plusSeconds(3600)) = AuthSession("test-token", expiry, UUID.randomUUID(), "Player")
    private class MemoryStore(var saved: AuthSession? = null, val failLoad: Boolean = false, val failSave: Boolean = false) : SessionStore {
        override fun load(): AuthSession? { if (failLoad) error("corrupt"); return saved }
        override fun save(session: AuthSession) { if (failSave) error("disk"); saved = session }
        override fun clear() { saved = null }
    }
    private fun checkStore(store: MemoryStore, block: suspend (SessionManager) -> Unit) = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try { val manager = SessionManager(store, scope, clock); manager.awaitReady(); block(manager) }
        finally { scope.cancel() }
    }
    @Test fun restoresValidSession() {
        val expected = session()
        checkStore(MemoryStore(expected)) { assertSame(expected, it.currentSession()) }
    }
    @Test fun expiredSessionIsCleared() {
        val store = MemoryStore(session(now))
        checkStore(store) { assertNull(it.currentSession()); assertNull(store.saved); assertTrue(it.state.value is SessionState.SignedOut) }
    }
    @Test fun savesAndClearsSession() {
        val store = MemoryStore()
        checkStore(store) { val expected = session(); it.save(expected); assertSame(expected, store.saved); assertSame(expected, it.currentSession()); it.clear(); assertNull(store.saved); assertNull(it.currentSession()) }
    }
    @Test fun corruptStorageFailsClosed() {
        val store = MemoryStore(session(), failLoad = true)
        checkStore(store) { assertNull(it.currentSession()); assertNull(store.saved); assertTrue((it.state.value as SessionState.SignedOut).storageError) }
    }
    @Test fun failedSaveDoesNotAuthenticate() {
        checkStore(MemoryStore(failSave = true)) { manager ->
            try { manager.save(session()); fail("Expected failure") } catch (_: IllegalStateException) { }
            assertNull(manager.currentSession())
        }
    }
}
