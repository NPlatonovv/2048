package com.example.game2048.ui.boards.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.DialogProperties

@Composable
fun DeleteBoardDialog(
    boardName: String,
    isDeleting: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (!isDeleting) {
                onCancel()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = !isDeleting,
            dismissOnClickOutside = !isDeleting
        ),
        title = {
            Text("Delete board?")
        },
        text = {
            Text(
                "Delete \"$boardName\"? " +
                        "This action cannot be undone."
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !isDeleting,
                modifier = Modifier.testTag(
                    "confirm_delete_board"
                )
            ) {
                Text(
                    text = if (isDeleting) {
                        "Deleting..."
                    } else {
                        "Delete"
                    },
                    color = if (isDeleting) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCancel,
                enabled = !isDeleting
            ) {
                Text("Cancel")
            }
        }
    )
}