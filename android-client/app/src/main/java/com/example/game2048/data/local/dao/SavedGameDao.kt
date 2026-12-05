package com.example.game2048.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.game2048.data.local.entity.SavedGameEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedGameDao {

    @Query(
        """
        SELECT * FROM saved_game
        WHERE id = 1
        LIMIT 1
        """
    )
    fun observe(): Flow<SavedGameEntity?>

    @Query(
        """
        SELECT * FROM saved_game
        WHERE id = 1
        LIMIT 1
        """
    )
    suspend fun get(): SavedGameEntity?

    @Upsert
    suspend fun save(
        game: SavedGameEntity
    )

    @Query(
        """
        DELETE FROM saved_game
        WHERE id = 1
        """
    )
    suspend fun clear(): Int
}