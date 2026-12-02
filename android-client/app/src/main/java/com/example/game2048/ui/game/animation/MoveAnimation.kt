package com.example.game2048.ui.game.animation

import com.example.game2048.core.CellPosition
import com.example.game2048.core.GameState
import com.example.game2048.core.MoveResult
import com.example.game2048.core.TileMotion

class MoveAnimation(
    result: MoveResult,
    state: GameState
) {
    val motions: List<TileMotion> = result.motions

    val mergedCells: Set<CellPosition> =
        motions.groupingBy {
            it.to()
        }.eachCount()
            .filterValues {
                it > 1
            }.keys

    val spawnedCell: CellPosition? =
        state.tiles.keys.singleOrNull {
            !result.tiles.containsKey(it)
        }
}