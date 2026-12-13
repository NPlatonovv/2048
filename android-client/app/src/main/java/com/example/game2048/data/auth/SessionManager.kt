package com.example.game2048.data.auth

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID
import java.time.Clock
import java.time.Duration
import java.io.IOException
import retrofit2.HttpException

sealed interface SessionState {
    data object Loading : SessionState
    data class SignedOut(val storageError: Boolean = false) : SessionState
    data class SignedIn(val session: AuthSession) : SessionState
}

class SessionManager internal constructor(
    private val store: SessionStore,
    private val scope: CoroutineScope,
    private val clock: Clock = Clock.systemUTC(),
    private val refresh: suspend (String) -> AuthSession = { throw IOException("Refresh unavailable") }
) {
    private val mutex = Mutex()
    private val mutableState = MutableStateFlow<SessionState>(SessionState.Loading)
    val state: StateFlow<SessionState> = mutableState.asStateFlow()
    private var expiryJob: Job? = null
    private val initialization = scope.launch {
        mutex.withLock {
            try {
                val session = withContext(Dispatchers.IO) { store.load() }
                if (session != null && isValid(session)) {
                    publish(session)
                } else {
                    if (session != null) withContext(Dispatchers.IO) { store.clear() }
                    mutableState.value = SessionState.SignedOut()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                try { withContext(Dispatchers.IO) { store.clear() } }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { }
                mutableState.value = SessionState.SignedOut(storageError = true)
            }
        }
    }

    suspend fun awaitReady() = initialization.join()

    fun currentSession(): AuthSession? = (state.value as? SessionState.SignedIn)?.session?.takeIf(::isValid)

    suspend fun save(session: AuthSession) {
        awaitReady()
        mutex.withLock {
            require(isValid(session))
            withContext(NonCancellable) {
                withContext(Dispatchers.IO) { store.save(session) }
                if (isValid(session)) publish(session) else clearLocked()
            }
        }
    }

    suspend fun clear() {
        awaitReady()
        mutex.withLock {
            expiryJob?.cancel()
            expiryJob = null
            clearLocked()
        }
    }

    internal suspend fun updateNickname(playerId: UUID, nickname: String) {
        awaitReady()
        mutex.withLock {
            val active = currentSession() ?: return@withLock
            if (active.playerId != playerId || active.nickname == nickname) return@withLock
            val updated = AuthSession(active.accessToken, active.expiresAt, active.playerId,
                normalizeNickname(nickname), active.refreshToken, active.refreshExpiresAt)
            withContext(NonCancellable) {
                withContext(Dispatchers.IO) { store.save(updated) }
                publish(updated)
            }
        }
    }

    internal suspend fun signOut(revoke: suspend (String) -> Unit): Boolean {
        awaitReady()
        return mutex.withLock {
            withContext(NonCancellable) {
                val token = (state.value as? SessionState.SignedIn)?.session?.refreshToken
                var revoked = true
                try {
                    if (token != null) revoke(token)
                } catch (_: Exception) {
                    revoked = false
                } finally {
                    expiryJob?.cancel()
                    expiryJob = null
                    clearLocked()
                }
                revoked
            }
        }
    }

    private fun isValid(session: AuthSession) = session.expiresAt.isAfter(clock.instant()) ||
        (session.refreshToken != null && session.refreshExpiresAt?.isAfter(clock.instant()) == true)

    private fun accessValid(session: AuthSession) = session.expiresAt.isAfter(clock.instant())

    private fun sessionDeadline(session: AuthSession) = maxOf(session.expiresAt, session.refreshExpiresAt ?: session.expiresAt)

    internal suspend fun accessSession(observed: AuthSession, force: Boolean = false): AuthSession {
        awaitReady()
        return mutex.withLock {
            val active = currentSession() ?: throw IOException("Authentication required")
            if (active.playerId != observed.playerId) throw IOException("Account changed")
            if (accessValid(active) && (!force || active.accessToken != observed.accessToken)) return@withLock active
            val token = active.refreshToken
            if (token == null || active.refreshExpiresAt?.isAfter(clock.instant()) != true) {
                clearLocked()
                throw IOException("Sign in required")
            }
            // Rotation and durable save must complete together, even if the caller is cancelled.
            withContext(NonCancellable) {
                val updated = try {
                    refresh(token)
                } catch (e: HttpException) {
                    if (e.code() == 401) clearLocked()
                    throw IOException("Session refresh failed (HTTP ${e.code()})", e)
                }
                if (updated.playerId != active.playerId || !accessValid(updated) ||
                    updated.refreshToken == null || updated.refreshToken == token ||
                    updated.refreshExpiresAt?.isAfter(clock.instant()) != true) {
                    clearLocked()
                    throw IOException("Invalid refreshed session")
                }
                try {
                    withContext(Dispatchers.IO) { store.save(updated) }
                } catch (e: Exception) {
                    // The previous refresh token was already consumed by the server.
                    clearLocked()
                    throw IOException("Could not save refreshed session", e)
                }
                publish(updated)
                updated
            }
        }
    }

    private suspend fun clearLocked() {
        mutableState.value = SessionState.SignedOut()
        try { withContext(NonCancellable + Dispatchers.IO) { store.clear() } }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            mutableState.value = SessionState.SignedOut(storageError = true)
            throw e
        }
    }

    private fun publish(session: AuthSession) {
        expiryJob?.cancel()
        mutableState.value = SessionState.SignedIn(session)
        expiryJob = scope.launch {
            while (isValid(session)) {
                delay(Duration.between(clock.instant(), sessionDeadline(session)).toMillis().coerceIn(1, 60_000))
            }
            mutex.withLock {
                if ((state.value as? SessionState.SignedIn)?.session === session && !isValid(session)) {
                    try { clearLocked() }
                    catch (e: CancellationException) { throw e }
                    catch (_: Exception) { }
                }
            }
        }
    }
}
