package com.example.game2048.domain.board

data class BoardValidationResult(
    val errors: Set<BoardValidationError>
) {
    val isValid: Boolean
        get() = errors.isEmpty()
}