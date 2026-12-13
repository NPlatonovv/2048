package com.example.game2048.ui.settings

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.game2048.BuildConfig
import com.example.game2048.data.auth.AuthRepository
import com.example.game2048.data.auth.GoogleCredentialProvider
import com.example.game2048.data.auth.ProfileRepository
import com.example.game2048.data.auth.SessionManager
import com.example.game2048.data.auth.normalizeNickname
import retrofit2.HttpException
import java.io.IOException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game2048.domain.settings.SettingsRepository
import com.example.game2048.domain.settings.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val sessions: SessionManager? = null,
    private val profile: (() -> ProfileRepository)? = null
) : ViewModel() {

    private val _uiState =
        MutableStateFlow(SettingsUiState())

    val uiState = _uiState.asStateFlow()

    private val _account = MutableStateFlow(AccountUiState())
    val account = _account.asStateFlow()

    fun signIn(activity: Activity) = accountOperation {
        val manager = requireNotNull(sessions)
        manager.awaitReady()
        if (manager.currentSession() == null) {
            val auth = AuthRepository.create()
            val nonce = auth.challenge()
            val idToken = GoogleCredentialProvider().getIdToken(activity, BuildConfig.GOOGLE_WEB_CLIENT_ID, nonce)
            manager.save(auth.login(idToken, nonce))
        }
    }

    fun refreshProfile() = accountOperation {
        val manager = requireNotNull(sessions)
        manager.awaitReady()
        val active = manager.currentSession() ?: return@accountOperation
        val nickname = requireNotNull(profile).invoke().profile(active.playerId)
        manager.updateNickname(active.playerId, nickname)
    }

    fun changeNickname(value: String) = accountOperation {
        val manager = requireNotNull(sessions)
        val active = manager.currentSession() ?: return@accountOperation
        val nickname = normalizeNickname(value)
        val saved = requireNotNull(profile).invoke().changeNickname(active.playerId, nickname)
        manager.updateNickname(active.playerId, saved)
    }

    fun signOut(activity: Activity) = accountOperation {
        val context = activity.applicationContext
        val revoked = requireNotNull(sessions).signOut { AuthRepository.create().logout(it) }
        var providerCleared = true
        try {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            providerCleared = false
        }
        _account.update { it.copy(message = when {
            !revoked -> "Signed out locally. Server session could not be revoked."
            !providerCleared -> "Signed out. Google credential state could not be cleared."
            else -> null
        }) }
    }

    fun dismissAccountMessage() { _account.update { it.copy(message = null) } }

    private fun accountOperation(action: suspend () -> Unit) {
        if (sessions == null || _account.value.busy) return
        _account.value = AccountUiState(busy = true)
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: GetCredentialCancellationException) {
                _account.update { it.copy(message = "Sign-in cancelled.") }
            } catch (_: GetCredentialException) {
                _account.update { it.copy(message = "Google sign-in unavailable.") }
            } catch (e: HttpException) {
                _account.update { it.copy(message = "Server request failed (HTTP ${e.code()}).") }
            } catch (_: IOException) {
                _account.update { it.copy(message = "Account request unavailable. Check connection and try again.") }
            } catch (_: Exception) {
                _account.update { it.copy(message = "Account operation failed.") }
            } finally {
                _account.update { it.copy(busy = false) }
            }
        }
    }

    private var observationJob: Job? = null

    init {
        observeSettings()
    }

    private fun observeSettings() {

        observationJob?.cancel()

        _uiState.update {
            it.copy(
                isLoading = true,
                loadError = null
            )
        }

        observationJob = viewModelScope.launch {

            try {
                repository.settings.collect { settings ->

                    _uiState.update {
                        it.copy(
                            themeMode = settings.themeMode,
                            isLoading = false,
                            loadError = null
                        )
                    }
                }

            } catch (exception: CancellationException) {
                throw exception

            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadError =
                            "Unable to load settings."
                    )
                }
            }
        }
    }

    fun setThemeMode(
        themeMode: ThemeMode
    ) {

        val state = _uiState.value

        if (
            !state.canChangeTheme ||
            state.themeMode == themeMode
        ) {
            return
        }

        _uiState.update {
            it.copy(
                isSaving = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {

            try {
                repository.setThemeMode(
                    themeMode
                )

                _uiState.update {
                    it.copy(
                        themeMode = themeMode,
                        isSaving = false
                    )
                }

            } catch (exception: CancellationException) {
                throw exception

            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage =
                            "Unable to save settings."
                    )
                }
            }
        }
    }

    fun retryLoading() {

        if (_uiState.value.loadError == null) {
            return
        }

        observeSettings()
    }

    fun dismissError() {

        _uiState.update {
            it.copy(
                errorMessage = null
            )
        }
    }
}

data class AccountUiState(val busy: Boolean = false, val message: String? = null)
