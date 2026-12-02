package com.example.game2048.ui.boardeditor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import com.example.game2048.domain.board.BoardRepository
import com.example.game2048.domain.board.CustomBoard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BoardEditorViewModel(
    private val repository: BoardRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        BoardEditorUiState()
    )

    val uiState: StateFlow<BoardEditorUiState> =
        _uiState.asStateFlow()

    fun updateName(name: String) {
        _uiState.update { state ->
            if (state.isSaving || state.isSaved) {
                state
            } else {
                state.copy(
                    name = name,
                    errorMessage = null
                )
            }
        }
    }

    fun selectGridType(gridType: GridType) {
        _uiState.update { state ->

            if (
                state.isSaving ||
                state.isSaved ||
                state.gridType == gridType
            ) {
                return@update state
            }

            state.copy(
                gridType = gridType,
                selectedCells = state.inactiveCells,
                inactiveCells = state.selectedCells,
                errorMessage = null
            )
        }
    }

    fun toggleCell(position: CellPosition) {
        _uiState.update { state ->

            if (
                state.isSaving ||
                state.isSaved ||
                position !in state.availableCells
            ) {
                return@update state
            }

            val cells = if (
                position in state.selectedCells
            ) {
                state.selectedCells - position
            } else {
                state.selectedCells + position
            }

            state.copy(
                selectedCells = cells,
                errorMessage = null
            )
        }
    }

    fun clearBoard() {
        _uiState.update { state ->
            if (state.isSaving || state.isSaved) {
                state
            } else {
                state.copy(
                    selectedCells = emptySet(),
                    errorMessage = null
                )
            }
        }
    }

    fun resetBoard() {
        _uiState.update { state ->
            if (state.isSaving || state.isSaved) {
                state
            } else {
                state.copy(
                    selectedCells =
                        EditorGrid.initialCells(
                            state.gridType
                        ),
                    errorMessage = null
                )
            }
        }
    }

    fun saveDraft() {
        val state = _uiState.value

        if (!state.canSave) {
            return
        }

        _uiState.value = state.copy(
            isSaving = true,
            errorMessage = null
        )

        viewModelScope.launch {
            try {
                val board = CustomBoard.createDraft(
                    name = state.name,
                    gridType = state.gridType,
                    cells = state.selectedCells
                )

                repository.saveDraft(board)

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        isSaved = true
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage =
                            "Unable to save board. Please try again."
                    )
                }
            }
        }
    }

    fun dismissError() {
        _uiState.update {
            it.copy(errorMessage = null)
        }
    }
}