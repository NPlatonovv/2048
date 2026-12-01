package com.example.game2048.domain.board

import com.example.game2048.core.BoardDefinition
import com.example.game2048.core.BoardFactory
import com.example.game2048.core.GridType

enum class StandardBoard(
    val id: String,
    val title: String,
    val definition: BoardDefinition
) {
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
        "Hex 7",
        BoardFactory.hexagonal(1)
    ),

    HEX_19(
        "hex-19",
        "Hex 19",
        BoardFactory.hexagonal(2)
    ),

    HEX_37(
        "hex-37",
        "Hex 37",
        BoardFactory.hexagonal(3)
    );

    val gridType: GridType
        get() = definition.gridType

    val cellCount: Int
        get() = definition.cellCount

    companion object {
        fun findById(id: String): StandardBoard? {
            return entries.find { it.id == id }
        }
    }
}