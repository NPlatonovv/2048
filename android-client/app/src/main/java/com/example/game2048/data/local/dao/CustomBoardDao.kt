package com.example.game2048.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.game2048.data.local.entity.CustomBoardEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomBoardDao {

    @Query(
        """
        SELECT * FROM custom_boards
        ORDER BY created_at ASC, id ASC
        """
    )
    fun observeAll(): Flow<List<CustomBoardEntity>>

    @Query(
        """
        SELECT * FROM custom_boards
        WHERE id = :id
        LIMIT 1
        """
    )
    suspend fun findById(
        id: String
    ): CustomBoardEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(
        board: CustomBoardEntity
    )

    @Query(
        """
        UPDATE custom_boards
        SET title = :title,
            grid_type = :gridType,
            cells_json = :cellsJson,
            updated_at = :updatedAt
        WHERE id = :id
          AND status = 'DRAFT'
        """
    )
    suspend fun updateDraft(
        id: String,
        title: String,
        gridType: String,
        cellsJson: String,
        updatedAt: Long
    ): Int

    @Query(
        """
        DELETE FROM custom_boards
        WHERE id = :id
          AND status = 'DRAFT'
        """
    )
    suspend fun deleteDraft(
        id: String
    ): Int
}