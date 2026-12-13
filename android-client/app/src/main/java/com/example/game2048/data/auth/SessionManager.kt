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
import java.time.Clock
import java.time.Duration

sealed interface SessionState {
    data object Loading : SessionState
    data class SignedOut(val storageError: Boolean = false) : SessionState
    data class SignedIn(val session: AuthSession) : SessionState
}

class SessionManager internal constructor(
    private val store: SessionStore,
    private val scope: CoroutineScope,
    private val clock: Clock = Clock.systemUTC()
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

    private fun isValid(session: AuthSession) = session.expiresAt.isAfter(clock.instant())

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
                delay(Duration.between(clock.instant(), session.expiresAt).toMillis().coerceIn(1, 60_000))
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
