package com.example.game2048.data.game

import com.example.game2048.data.local.dao.LocalRecordDao
import com.example.game2048.data.local.entity.LocalRecordEntity
import com.example.game2048.data.local.serialization.BoardGeometryKeyCodec
import com.example.game2048.domain.board.BoardRecordKey
import com.example.game2048.domain.game.LocalRecordRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class RoomLocalRecordRepository(
    private val dao: LocalRecordDao
) : LocalRecordRepository {

    override suspend fun getBestScore(
        key: BoardRecordKey
    ): Long {

        return dao.find(
            boardId = key.boardId,
            geometryKey = BoardGeometryKeyCodec.encode(key)
        )?.bestScore ?: 0L
    }

    override fun observeBestScore(
        key: BoardRecordKey
    ): Flow<Long> {

        return dao.observe(
            boardId = key.boardId,
            geometryKey = BoardGeometryKeyCodec.encode(key)
        ).map { record ->
            record?.bestScore ?: 0L
        }.distinctUntilChanged()
    }

    override suspend fun recordBest(
        key: BoardRecordKey,
        score: Long,
        achievedAt: Long
    ): Boolean {

        require(score >= 0L) {
            "Score cannot be negative"
        }

        if (score == 0L) {
            return false
        }

        val record = LocalRecordEntity(
            boardId = key.boardId,
            geometryKey = BoardGeometryKeyCodec.encode(key),
            bestScore = score,
            achievedAt = achievedAt
        )

        return dao.recordBest(record)
    }
}