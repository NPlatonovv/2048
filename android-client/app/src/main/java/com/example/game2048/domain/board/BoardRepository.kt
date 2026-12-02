package com.example.game2048.domain.board

import kotlinx.coroutines.flow.Flow

interface BoardRepository {

    val boards: Flow<List<CustomBoard>>

    suspend fun findById(id: String): CustomBoard?

    suspend fun saveDraft(board: CustomBoard)

    suspend fun deleteDraft(id: String): Boolean
}