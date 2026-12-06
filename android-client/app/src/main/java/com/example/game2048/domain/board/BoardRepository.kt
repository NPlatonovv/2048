package com.example.game2048.domain.board

import kotlinx.coroutines.flow.Flow

interface BoardRepository {

    val boards: Flow<List<CustomBoard>>

    suspend fun findById(
        id: String
    ): CustomBoard?

    suspend fun createDraft(
        board: CustomBoard
    )

    suspend fun updateDraft(
        board: CustomBoard
    ): Boolean

    suspend fun deleteDraft(
        id: String
    ): Boolean

    suspend fun saveDraft(
        board: CustomBoard
    )
}