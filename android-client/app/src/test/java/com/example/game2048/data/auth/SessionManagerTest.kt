package com.example.game2048.data.auth

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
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
    private fun checkStore(store: MemoryStore, refresh: suspend (String) -> AuthSession = { error("Unexpected refresh") }, block: suspend (SessionManager) -> Unit) = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try { val manager = SessionManager(store, scope, clock, refresh); manager.awaitReady(); block(manager) }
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
    private fun renewable(expiry: Instant = now, id: UUID = UUID.randomUUID(), token: String = "a".repeat(43)) =
        AuthSession("access-$token", expiry, id, "Player", token, now.plusSeconds(86400))

    @Test fun expiredAccessDoesNotClearRenewableSession() {
        val old = renewable()
        checkStore(MemoryStore(old)) { assertSame(old, it.currentSession()) }
    }

    @Test fun refreshPersistsBothTokens() {
        val old = renewable()
        val next = renewable(now.plusSeconds(3600), old.playerId, "b".repeat(43))
        val store = MemoryStore(old)
        checkStore(store, { assertEquals(old.refreshToken, it); next }) {
            assertSame(next, it.accessSession(old))
            assertSame(next, store.saved)
        }
    }

    @Test fun concurrentRequestsRotateOnlyOnce() {
        val old = renewable()
        val next = renewable(now.plusSeconds(3600), old.playerId, "b".repeat(43))
        val calls = AtomicInteger()
        checkStore(MemoryStore(old), { calls.incrementAndGet(); next }) { manager ->
            coroutineScope {
                val first = async { manager.accessSession(old) }
                val second = async { manager.accessSession(old) }
                assertSame(next, first.await()); assertSame(next, second.await())
            }
            assertEquals(1, calls.get())
        }
    }

    @Test fun networkFailureKeepsSession() {
        val old = renewable()
        val store = MemoryStore(old)
        checkStore(store, { throw IOException("offline") }) { manager ->
            try { manager.accessSession(old); fail("Expected failure") } catch (_: IOException) { }
            assertSame(old, manager.currentSession()); assertSame(old, store.saved)
        }
    }

    @Test fun forcedRefreshReusesAlreadyRotatedSession() {
        val old = renewable(now.plusSeconds(3600))
        val next = renewable(now.plusSeconds(3600), old.playerId, "b".repeat(43))
        val calls = AtomicInteger()
        checkStore(MemoryStore(old), { calls.incrementAndGet(); next }) { manager ->
            assertSame(next, manager.accessSession(old, true))
            assertSame(next, manager.accessSession(old, true))
            assertEquals(1, calls.get())
        }
    }

    @Test fun failedSaveDoesNotAuthenticate() {
        checkStore(MemoryStore(failSave = true)) { manager ->
            try { manager.save(session()); fail("Expected failure") } catch (_: IllegalStateException) { }
            assertNull(manager.currentSession())
        }
    }
    @Test fun nicknameUpdateKeepsCurrentTokens() {
        val old = renewable(now.plusSeconds(3600))
        val store = MemoryStore(old)
        checkStore(store) { manager ->
            manager.updateNickname(old.playerId, "New Name")
            val updated = requireNotNull(manager.currentSession())
            assertEquals("New Name", updated.nickname)
            assertEquals(old.accessToken, updated.accessToken)
            assertEquals(old.refreshToken, updated.refreshToken)
            assertSame(updated, store.saved)
        }
    }

    @Test fun nicknameUpdateIgnoresAnotherPlayer() {
        val old = renewable(now.plusSeconds(3600))
        checkStore(MemoryStore(old)) { manager ->
            manager.updateNickname(UUID.randomUUID(), "Other")
            assertSame(old, manager.currentSession())
        }
    }

    @Test fun logoutUsesLatestRotatedToken() {
        val old = renewable()
        val next = renewable(now.plusSeconds(3600), old.playerId, "b".repeat(43))
        val store = MemoryStore(old)
        checkStore(store, { next }) { manager ->
            manager.accessSession(old)
            assertTrue(manager.signOut { assertEquals(next.refreshToken, it) })
            assertNull(store.saved)
            assertNull(manager.currentSession())
        }
    }

    @Test fun offlineLogoutStillClearsLocalSession() {
        val store = MemoryStore(renewable(now.plusSeconds(3600)))
        checkStore(store) { manager ->
            assertFalse(manager.signOut { throw IOException("offline") })
            assertNull(store.saved)
            assertTrue(manager.state.value is SessionState.SignedOut)
        }
    }
}
