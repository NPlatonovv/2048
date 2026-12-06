package com.example.game2048.domain.board

import com.example.game2048.core.BoardDefinition

class BoardSnapshot(
    override val id: String,
    override val title: String,
    override val definition: BoardDefinition
) : PlayableBoard {

    init {
        require(id.isNotBlank()) {
            "Board identifier cannot be blank"
        }

        require(title.isNotBlank()) {
            "Board title cannot be blank"
        }
    }

    companion object {

        fun from(
            board: PlayableBoard
        ): BoardSnapshot {

            return BoardSnapshot(
                id = board.id,
                title = board.title,
                definition = board.definition
            )
        }
    }
}