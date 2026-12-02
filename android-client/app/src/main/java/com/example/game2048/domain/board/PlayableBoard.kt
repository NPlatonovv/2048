package com.example.game2048.domain.board

import com.example.game2048.core.BoardDefinition
import com.example.game2048.core.GridType

interface PlayableBoard {

    val id: String

    val title: String

    val definition: BoardDefinition

    val gridType: GridType
        get() = definition.gridType

    val cellCount: Int
        get() = definition.cellCount
}