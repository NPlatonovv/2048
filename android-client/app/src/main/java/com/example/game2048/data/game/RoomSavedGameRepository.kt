package com.example.game2048.data.game

import com.example.game2048.data.local.dao.SavedGameDao
import com.example.game2048.data.local.mapper.SavedGameMapper
import com.example.game2048.domain.game.SavedGame
import com.example.game2048.domain.game.SavedGameRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RoomSavedGameRepository(
    private val dao: SavedGameDao,
    private val clock: () -> Long = {
        System.currentTimeMillis()
    },
    private val dispatcher: CoroutineDispatcher =
        Dispatchers.Default
) : SavedGameRepository {

    override suspend fun load(): SavedGame? {

        val entity = dao.get()
            ?: return null

        return withContext(dispatcher) {
            SavedGameMapper.toDomain(entity)
        }
    }

    override suspend fun save(
        game: SavedGame
    ) {

        val entity = withContext(dispatcher) {
            SavedGameMapper.toEntity(
                game = game,
                updatedAt = clock()
            )
        }

        dao.save(entity)
    }

    override suspend fun clear() {
        dao.clear()
    }
}