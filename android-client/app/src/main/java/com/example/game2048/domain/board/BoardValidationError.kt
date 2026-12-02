package com.example.game2048.domain.board

enum class BoardValidationError {
    EMPTY_NAME,
    NAME_TOO_LONG,
    TOO_FEW_CELLS,
    TOO_MANY_CELLS,
    DISCONNECTED_CELLS
}