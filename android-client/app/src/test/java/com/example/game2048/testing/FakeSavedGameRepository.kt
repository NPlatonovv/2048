package com.example.game2048.testing

import com.example.game2048.domain.game.SavedGame
import com.example.game2048.domain.game.SavedGameRepository
import kotlinx.coroutines.delay

class FakeSavedGameRepository(
    private val saveDelayMillis: Long = 0L
) : SavedGameRepository {

    var savedGame: SavedGame? = null
        private set

    var saveCount: Int = 0
        private set

    var clearCount: Int = 0
        private set

    var shouldFailNextSave: Boolean = false

    private val _operations =
        mutableListOf<String>()

    val operations: List<String>
        get() = _operations.toList()

    override suspend fun load(): SavedGame? {
        return savedGame
    }

    override suspend fun save(
        game: SavedGame
    ) {
        if (saveDelayMillis > 0L) {
            delay(saveDelayMillis)
        }

        if (shouldFailNextSave) {
            shouldFailNextSave = false

            throw IllegalStateException(
                "Simulated storage failure"
            )
        }

        savedGame = game

        saveCount++

        _operations.add(
            "SAVE:${game.currentState.score}"
        )
    }

    override suspend fun clear() {

        savedGame = null

        clearCount++

        _operations.add("CLEAR")
    }
}