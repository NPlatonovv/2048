package com.example.game2048.ui.boardeditor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.example.game2048.ui.components.ScreenHeader
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game2048.core.BoardDefinition
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import com.example.game2048.domain.board.BoardValidationError
import com.example.game2048.domain.board.CustomBoardValidator
import com.example.game2048.ui.boardeditor.components.HexagonalEditorGrid
import com.example.game2048.ui.boardeditor.components.SquareEditorGrid
import com.example.game2048.ui.components.BoardPreview

@Composable
fun BoardEditorScreen(
    uiState: BoardEditorUiState,
    onNameChanged: (String) -> Unit,
    onCellClick: (CellPosition) -> Unit,
    onClear: () -> Unit,
    onReset: () -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    onDismissError: () -> Unit,
    onGridTypeChanged: (GridType) -> Unit,
    modifier: Modifier = Modifier,
    onPresetSelected: (GridType, Set<CellPosition>) -> Unit
) {
    var showExitConfirmation by rememberSaveable {
        mutableStateOf(false)
    }

    var showPreview by rememberSaveable {
        mutableStateOf(false)
    }

    val requestBack: () -> Unit = {
        if (!uiState.isSaving && !uiState.isSaved) {
            if (uiState.hasUnsavedChanges) {
                showExitConfirmation = true
            } else {
                onBack()
            }
        }
    }

    BackHandler {
        requestBack()
    }

    if (uiState.isLoading || uiState.loadError != null) {
        EditorLoadingContent(
            isLoading = uiState.isLoading,
            errorMessage = uiState.loadError,
            onBack = onBack,
            modifier = modifier
        )

        return
    }

    val validation = uiState.validation

    val enabled =
        !uiState.isSaving && !uiState.isSaved

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .verticalScroll(
                    rememberScrollState()
                )
                .padding(16.dp),
            verticalArrangement =
                Arrangement.spacedBy(14.dp)
        ) {
            ScreenHeader(
                title = if (uiState.isEditing) "Edit Board" else "Create Board",
                onBack = requestBack,
                enabled = enabled,
                titleStyle = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = uiState.name,
                onValueChange = onNameChanged,
                enabled = enabled,
                singleLine = true,
                label = {
                    Text("Board name")
                },
                placeholder = {
                    Text("Enter board name")
                },
                isError =
                    BoardValidationError.NAME_TOO_LONG
                            in validation.errors,
                supportingText = {
                    Text(
                        "${uiState.name.trim().length} / " +
                                CustomBoardValidator.MAX_NAME_LENGTH
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("board_name")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.spacedBy(8.dp)
            ) {
                if (uiState.gridType == GridType.SQUARE) {
                    Button(
                        onClick = {
                            onGridTypeChanged(GridType.SQUARE)
                        },
                        enabled = enabled,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Square")
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            onGridTypeChanged(GridType.SQUARE)
                        },
                        enabled = enabled,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Square")
                    }
                }

                if (uiState.gridType == GridType.HEXAGONAL) {
                    Button(
                        onClick = {
                            onGridTypeChanged(GridType.HEXAGONAL)
                        },
                        enabled = enabled,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Hexagonal")
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            onGridTypeChanged(GridType.HEXAGONAL)
                        },
                        enabled = enabled,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Hexagonal")
                    }
                }
            }

            BoardPresetMenu(
                gridType = uiState.gridType,
                selectedCells = uiState.selectedCells,
                enabled = enabled,
                onApply = onPresetSelected
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.SpaceBetween,
                verticalAlignment =
                    Alignment.CenterVertically
            ) {
                Text(
                    text = "Selected cells",
                    style =
                        MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = "${uiState.cellCount} / " +
                            uiState.maxCells,
                    style =
                        MaterialTheme.typography.titleMedium,
                    color = if (
                        uiState.cellCount >
                        uiState.maxCells
                    ) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            }

            when (uiState.gridType) {
                GridType.SQUARE -> {
                    SquareEditorGrid(
                        selectedCells = uiState.selectedCells,
                        onCellClick = onCellClick,
                        enabled = enabled,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                GridType.HEXAGONAL -> {
                    HexagonalEditorGrid(
                        selectedCells = uiState.selectedCells,
                        onCellClick = onCellClick,
                        enabled = enabled,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Text(
                text = "Tap cells to add or remove them.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme
                    .onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            ValidationMessages(
                uiState = uiState
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onClear,
                    enabled = enabled &&
                            uiState.selectedCells.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Clear")
                }

                FilledTonalButton(
                    onClick = onReset,
                    enabled = enabled,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Reset")
                }
            }

            OutlinedButton(
                onClick = {
                    showPreview = true
                },
                enabled = enabled &&
                        uiState.isShapeValid,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Preview")
            }

            Button(
                onClick = onSave,
                enabled = uiState.canSave,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    when {
                        uiState.isSaving -> "Saving..."
                        uiState.isEditing -> "Save Changes"
                        else -> "Save Draft"
                    }
                )
            }
        }
    }

    if (showExitConfirmation) {
        AlertDialog(
            onDismissRequest = {
                showExitConfirmation = false
            },
            title = {
                Text("Discard changes?")
            },
            text = {
                Text(
                    "Your unsaved changes will be lost."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitConfirmation = false
                        onBack()
                    }
                ) {
                    Text("Discard")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showExitConfirmation = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showPreview && uiState.isShapeValid) {
        BoardPreviewDialog(
            gridType = uiState.gridType,
            cells = uiState.selectedCells,
            onDismiss = {
                showPreview = false
            }
        )
    }

    if (uiState.errorMessage != null) {
        AlertDialog(
            onDismissRequest = onDismissError,
            title = {
                Text("Unable to save board")
            },
            text = {
                Text(uiState.errorMessage)
            },
            confirmButton = {
                TextButton(
                    onClick = onDismissError
                ) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
private fun EditorLoadingContent(
    isLoading: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment =
                Alignment.CenterHorizontally,
            verticalArrangement =
                Arrangement.spacedBy(16.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator()

                Text("Loading board...")
            } else {
                Text(
                    text = errorMessage ?: "Unable to load board.",
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }

            TextButton(
                onClick = onBack
            ) {
                Text("Back")
            }
        }
    }
}

@Composable
private fun ValidationMessages(
    uiState: BoardEditorUiState
) {
    val errors = uiState.validation.errors

    Column(
        verticalArrangement =
            Arrangement.spacedBy(4.dp)
    ) {
        if (uiState.isShapeValid) {
            Text(
                text = "Board shape is valid",
                style =
                    MaterialTheme.typography.bodyMedium,
                color =
                    MaterialTheme.colorScheme.primary
            )
        }

        for (error in errors) {
            Text(
                text = validationErrorMessage(error, uiState.maxCells),
                style =
                    MaterialTheme.typography.bodySmall,
                color =
                    MaterialTheme.colorScheme.error
            )
        }
    }
}

private fun validationErrorMessage(
    error: BoardValidationError,
    maxCells: Int
): String {
    return when (error) {
        BoardValidationError.EMPTY_NAME ->
            "Enter a board name."

        BoardValidationError.NAME_TOO_LONG ->
            "Board name is too long."

        BoardValidationError.TOO_FEW_CELLS ->
            "At least ${CustomBoardValidator.MIN_CELLS} " +
                    "cells required."

        BoardValidationError.TOO_MANY_CELLS ->
            "Maximum ${maxCells} " +
                    "cells allowed."

        BoardValidationError.INVALID_CELL_POSITION ->
            "Cell is outside the editor grid."

        BoardValidationError.DISCONNECTED_CELLS ->
            "All cells must be connected."
    }
}

@Composable
private fun BoardPreviewDialog(
    gridType: GridType,
    cells: Set<CellPosition>,
    onDismiss: () -> Unit
) {
    val definition = remember(
        gridType,
        cells
    ) {
        BoardDefinition(
            gridType,
            cells
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Board Preview")
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment =
                    Alignment.CenterHorizontally,
                verticalArrangement =
                    Arrangement.spacedBy(12.dp)
            ) {
                BoardPreview(
                    board = definition,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "${cells.size} cells",
                    style =
                        MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun BoardPresetMenu(
    gridType: GridType,
    selectedCells: Set<CellPosition>,
    enabled: Boolean,
    onApply: (GridType, Set<CellPosition>) -> Unit
) {
    val presets = remember(gridType) {
        listOf("Empty Board" to emptySet<CellPosition>()) + when (gridType) {
            GridType.SQUARE -> (3..EditorGrid.SQUARE_SIZE).map { size ->
                "$size × $size" to EditorGrid.squarePreset(size)
            }
            GridType.HEXAGONAL -> (1..EditorGrid.HEXAGONAL_RADIUS).map { radius ->
                val cells = EditorGrid.hexagonalPreset(radius)
                "Radius $radius (${cells.size} cells)" to cells
            }
        }
    }
    var expanded by remember(gridType) { mutableStateOf(false) }
    var pending by remember(gridType, selectedCells) {
        mutableStateOf<Pair<String, Set<CellPosition>>?>(null)
    }
    val current = presets.firstOrNull { it.second == selectedCells }?.first ?: "Custom"
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { expanded = true },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().testTag("board_presets")
        ) {
            Text("Preset: $current ▾")
        }
        DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
            presets.forEach { preset ->
                DropdownMenuItem(
                    text = { Text(preset.first) },
                    onClick = {
                        expanded = false
                        if (preset.second != selectedCells) {
                            if (selectedCells.isEmpty()) onApply(gridType, preset.second)
                            else pending = preset
                        }
                    }
                )
            }
        }
    }
    pending?.let { preset ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Replace board shape?") },
            text = { Text("Apply ${preset.first}? The current selection of cells will be replaced.") },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    if (enabled) onApply(gridType, preset.second)
                }, enabled = enabled) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text("Cancel") }
            }
        )
    }
}
