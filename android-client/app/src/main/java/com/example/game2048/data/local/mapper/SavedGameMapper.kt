package com.example.game2048.data.local.mapper

import com.example.game2048.data.local.entity.SavedGameEntity
import com.example.game2048.data.local.serialization.BoardSnapshotJsonCodec
import com.example.game2048.data.local.serialization.GameStateJsonCodec
import com.example.game2048.domain.game.SavedGame
import com.example.game2048.core.ReplayTrace

object SavedGameMapper {

    fun toEntity(
        game: SavedGame,
        updatedAt: Long
    ): SavedGameEntity {

        return SavedGameEntity(
            boardId = game.board.id,

            boardSnapshotJson =
                BoardSnapshotJsonCodec.encode(
                    game.board
                ),

            currentStateJson =
                GameStateJsonCodec.encode(
                    game.currentState
                ),

            previousStateJson =
                game.previousState?.let {
                    GameStateJsonCodec.encode(it)
                },

            updatedAt = updatedAt,
            replayVersion = game.replay?.version(),
            replaySeed = game.replay?.seed(),
            replayActions = game.replay?.actions()
        )
    }

    fun toDomain(
        entity: SavedGameEntity
    ): SavedGame {

        val board =
            BoardSnapshotJsonCodec.decode(
                entity.boardSnapshotJson
            )

        require(
            board.id == entity.boardId
        ) {
            "Saved game board identifier mismatch"
        }

        val currentState =
            GameStateJsonCodec.decode(
                json = entity.currentStateJson,
                board = board.definition
            )

        val previousState =
            entity.previousStateJson?.let {
                GameStateJsonCodec.decode(
                    json = it,
                    board = board.definition
                )
            }

        val replay = runCatching {
            ReplayTrace(requireNotNull(entity.replayVersion), requireNotNull(entity.replaySeed), requireNotNull(entity.replayActions))
        }.getOrNull()

        return SavedGame(
            board = board,
            currentState = currentState,
            previousState = previousState,
            replay = replay
        )
    }
}