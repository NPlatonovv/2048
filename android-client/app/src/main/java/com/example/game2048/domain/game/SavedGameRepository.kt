package com.example.game2048.domain.game

interface SavedGameRepository {

    suspend fun load(): SavedGame?

    suspend fun save(
        game: SavedGame
    )

    suspend fun clear()
}