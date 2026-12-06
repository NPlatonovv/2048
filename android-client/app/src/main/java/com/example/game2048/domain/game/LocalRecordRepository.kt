package com.example.game2048.domain.game

import com.example.game2048.domain.board.BoardRecordKey
import kotlinx.coroutines.flow.Flow

interface LocalRecordRepository {

    suspend fun getBestScore(
        key: BoardRecordKey
    ): Long

    fun observeBestScore(
        key: BoardRecordKey
    ): Flow<Long>

    suspend fun recordBest(
        key: BoardRecordKey,
        score: Long,
        achievedAt: Long
    ): Boolean
}