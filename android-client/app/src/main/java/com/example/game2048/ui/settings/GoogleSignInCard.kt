package com.example.game2048.ui.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.game2048.BuildConfig
import com.example.game2048.data.auth.AuthRepository
import com.example.game2048.data.auth.GoogleCredentialProvider
import com.example.game2048.data.auth.SessionManager
import com.example.game2048.data.auth.SessionState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

@Composable
internal fun GoogleSignInCard(sessions: SessionManager, state: SessionState) {
    val activity = LocalContext.current.findActivity()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val configured = BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank() && activity != null
    val active = (state as? SessionState.SignedIn)?.session
    LaunchedEffect(active) {
        if (active != null && !active.expiresAt.isAfter(java.time.Instant.now())) {
            try {
                sessions.accessSession(active)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                message = "Session renewal unavailable. Try again when online."
            }
        } else if (active != null) {
            message = null
        }
    }
    Button(
        onClick = {
            if (!busy && activity != null) {
                busy = true
                message = null
                scope.launch {
                    try {
                        val repository = AuthRepository.create()
                        val idToken = GoogleCredentialProvider().getIdToken(activity, BuildConfig.GOOGLE_WEB_CLIENT_ID)
                        val session = repository.login(idToken)
                        sessions.save(session)
                        message = null
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: GetCredentialCancellationException) {
                        message = "Sign-in cancelled."
                    } catch (_: GetCredentialException) {
                        message = "Google sign-in unavailable. Check your account and OAuth configuration."
                    } catch (e: HttpException) {
                        message = when (e.code()) {
                            401 -> "Google token rejected by server."
                            503 -> "Server authentication unavailable."
                            else -> "Server login failed (HTTP ${e.code()})."
                        }
                    } catch (_: IOException) {
                        message = "Cannot reach server. Check connection."
                    } catch (_: Exception) {
                        message = "Login failed. Check configuration and server response."
                    } finally {
                        busy = false
                    }
                }
            }
        },
        enabled = configured && !busy && state is SessionState.SignedOut,
        modifier = Modifier.fillMaxWidth()
    ) { Text(when {
        busy -> "Signing in..."
        state is SessionState.SignedIn -> "Signed in with Google"
        else -> "Sign in with Google"
    }) }
    if (!configured) Text("Google sign-in is not configured.")
    message?.let { Text(it) }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> if (baseContext === this) null else baseContext.findActivity()
    else -> null
}
