package com.example.game2048.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.game2048.data.local.entity.OnlineBoardEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OnlineBoardDao {
    @Query("SELECT * FROM online_boards ORDER BY id")
    fun observeAll(): Flow<List<OnlineBoardEntity>>

    @Query("SELECT * FROM online_boards WHERE id = :id LIMIT 1")
    suspend fun find(id: String): OnlineBoardEntity?

    @Query("SELECT * FROM online_boards WHERE owner_id = :ownerId AND owned = 1")
    suspend fun ownedBy(ownerId: String): List<OnlineBoardEntity>

    @Upsert
    suspend fun upsert(board: OnlineBoardEntity)

    @Query("DELETE FROM online_boards WHERE id = :id")
    suspend fun delete(id: String)
}
