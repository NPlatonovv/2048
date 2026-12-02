package com.example.game2048.domain.board

import com.example.game2048.core.BoardDefinition
import com.example.game2048.core.BoardFactory

enum class StandardBoard(
    override val id: String,
    override val title: String,
    override val definition: BoardDefinition
) : PlayableBoard {

    SQUARE_3(
        "square-3",
        "3 × 3",
        BoardFactory.square(3)
    ),

    SQUARE_4(
        "square-4",
        "4 × 4",
        BoardFactory.square(4)
    ),

    SQUARE_5(
        "square-5",
        "5 × 5",
        BoardFactory.square(5)
    ),

    SQUARE_6(
        "square-6",
        "6 × 6",
        BoardFactory.square(6)
    ),

    HEX_7(
        "hex-7",
        "7 cells",
        BoardFactory.hexagonal(1)
    ),

    HEX_19(
        "hex-19",
        "19 cells",
        BoardFactory.hexagonal(2)
    ),

    HEX_37(
        "hex-37",
        "37 cells",
        BoardFactory.hexagonal(3)
    );

    companion object {

        fun findById(id: String): StandardBoard? {
            return entries.firstOrNull {
                it.id == id
            }
        }
    }
}