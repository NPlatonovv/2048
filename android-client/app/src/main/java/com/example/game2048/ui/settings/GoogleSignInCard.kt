package com.example.game2048.ui.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game2048.BuildConfig
import com.example.game2048.data.auth.SessionState
import com.example.game2048.data.auth.normalizeNickname

@Composable
internal fun GoogleSignInCard(state: SessionState, vm: SettingsViewModel) {
    val activity = LocalContext.current.findActivity()
    val account by vm.account.collectAsStateWithLifecycle()
    val active = (state as? SessionState.SignedIn)?.session
    LaunchedEffect(active?.playerId) {
        if (active != null) vm.refreshProfile()
    }
    Button(onClick = { activity?.let(vm::signIn) },
        enabled = activity != null && BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank() &&
            !account.busy && state is SessionState.SignedOut,
        modifier = Modifier.fillMaxWidth()) {
        Text(if (active != null) "Signed in with Google" else "Sign in with Google")
    }
    if (active != null) {
        OutlinedButton(onClick = vm::refreshProfile, enabled = !account.busy,
            modifier = Modifier.fillMaxWidth()) { Text("Refresh Profile") }
        var confirmLogout by remember(active.playerId) { mutableStateOf(false) }
        OutlinedButton(onClick = { confirmLogout = true }, enabled = activity != null && !account.busy,
            modifier = Modifier.fillMaxWidth()) { Text("Sign Out") }
        if (confirmLogout) AlertDialog(onDismissRequest = { confirmLogout = false },
            title = { Text("Sign out?") },
            text = { Text("Your local games and boards will be kept.") },
            confirmButton = { TextButton(onClick = { confirmLogout = false; activity?.let(vm::signOut) }) { Text("Sign Out") } },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Cancel") } })
    }
    if (account.busy) Text("Working...")
    account.message?.let { message ->
        Text(message)
        TextButton(onClick = vm::dismissAccountMessage) { Text("Dismiss") }
    }
}

@Composable
internal fun NicknameButton(state: SessionState, vm: SettingsViewModel?) {
    val active = (state as? SessionState.SignedIn)?.session
    val busy = if (vm != null) vm.account.collectAsStateWithLifecycle().value.busy else false
    var editing by remember(active?.playerId) { mutableStateOf(false) }
    OutlinedButton(onClick = { editing = true }, enabled = active != null && vm != null && !busy,
        modifier = Modifier.fillMaxWidth()) { Text("Change Nickname") }
    if (editing && active != null && vm != null) {
        var value by remember { mutableStateOf(active.nickname) }
        val valid = runCatching { normalizeNickname(value) }.isSuccess
        AlertDialog(onDismissRequest = { editing = false }, title = { Text("Change Nickname") },
            text = { OutlinedTextField(value = value, onValueChange = { value = it },
                singleLine = true, label = { Text("Nickname") }, isError = !valid,
                supportingText = { Text("1–50 characters") }) },
            confirmButton = { TextButton(onClick = { editing = false; vm.changeNickname(value) },
                enabled = valid && !busy) { Text("Save") } },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancel") } })
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> if (baseContext === this) null else baseContext.findActivity()
    else -> null
}
