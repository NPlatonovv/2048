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
    private val repository: BoardRepository,
    draftId: String? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        BoardEditorUiState(
            isLoading = draftId != null
        )
    )

    val uiState: StateFlow<BoardEditorUiState> =
        _uiState.asStateFlow()

    init {
        if (draftId != null) {
            loadDraft(draftId)
        }
    }

    private fun loadDraft(id: String) {
        viewModelScope.launch {
            try {
                val board = repository.findById(id)

                if (board == null) {
                    setLoadError("Board not found.")
                    return@launch
                }

                if (!board.isEditable) {
                    setLoadError(
                        "This board cannot be edited."
                    )
                    return@launch
                }

                val workspace =
                    EditorGrid.availableCells(
                        board.gridType
                    )

                if (!workspace.containsAll(
                        board.definition.cells
                    )
                ) {
                    setLoadError(
                        "Board does not fit the editor workspace."
                    )
                    return@launch
                }

                _uiState.value =
                    BoardEditorUiState.fromDraft(board)

            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                setLoadError(
                    "Unable to load board."
                )
            }
        }
    }

    private fun setLoadError(message: String) {
        _uiState.update {
            it.copy(
                isLoading = false,
                loadError = message
            )
        }
    }

    private fun canModify(
        state: BoardEditorUiState
    ): Boolean {
        return !state.isLoading &&
                state.loadError == null &&
                !state.isSaving &&
                !state.isSaved
    }

    fun updateName(name: String) {
        _uiState.update { state ->
            if (!canModify(state)) {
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
                !canModify(state) ||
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
                !canModify(state) ||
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

    fun applyPreset(gridType: GridType, cells: Set<CellPosition>) {
        _uiState.update { state ->
            if (!canModify(state) || state.gridType != gridType ||
                !state.availableCells.containsAll(cells)) {
                state
            } else {
                state.copy(selectedCells = cells.toSet(), errorMessage = null)
            }
        }
    }

    fun clearBoard() {
        _uiState.update { state ->
            if (!canModify(state)) {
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
            if (!canModify(state)) {
                state
            } else {
                state.copy(
                    selectedCells = state.initialCellsFor(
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
                val original = state.originalBoard

                if (original == null) {

                    val board = CustomBoard.createDraft(
                        name = state.name,
                        gridType = state.gridType,
                        cells = state.selectedCells
                    )

                    repository.createDraft(board)

                } else {

                    val updatedBoard = original.edit(
                        name = state.name,
                        gridType = state.gridType,
                        cells = state.selectedCells
                    )

                    check(
                        repository.updateDraft(updatedBoard)
                    ) {
                        "Draft is no longer available"
                    }
                }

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