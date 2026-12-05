package com.example.game2048.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.game2048.data.local.entity.LocalRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class LocalRecordDao {

    @Query(
        """
        SELECT * FROM local_records
        WHERE board_id = :boardId
          AND geometry_key = :geometryKey
        LIMIT 1
        """
    )
    abstract suspend fun find(
        boardId: String,
        geometryKey: String
    ): LocalRecordEntity?

    @Query(
        """
        SELECT * FROM local_records
        WHERE board_id = :boardId
          AND geometry_key = :geometryKey
        LIMIT 1
        """
    )
    abstract fun observe(
        boardId: String,
        geometryKey: String
    ): Flow<LocalRecordEntity?>

    @Query(
        """
        SELECT * FROM local_records
        ORDER BY best_score DESC,
                 achieved_at ASC,
                 board_id ASC,
                 geometry_key ASC
        """
    )
    abstract fun observeAll():
            Flow<List<LocalRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertIfAbsent(
        record: LocalRecordEntity
    ): Long

    @Query(
        """
        UPDATE local_records
        SET best_score = :score,
            achieved_at = :achievedAt
        WHERE board_id = :boardId
          AND geometry_key = :geometryKey
          AND best_score < :score
        """
    )
    protected abstract suspend fun updateIfGreater(
        boardId: String,
        geometryKey: String,
        score: Long,
        achievedAt: Long
    ): Int

    @Transaction
    open suspend fun recordBest(
        record: LocalRecordEntity
    ): Boolean {

        val inserted = insertIfAbsent(record)

        if (inserted != -1L) {
            return true
        }

        return updateIfGreater(
            boardId = record.boardId,
            geometryKey = record.geometryKey,
            score = record.bestScore,
            achievedAt = record.achievedAt
        ) == 1
    }
}