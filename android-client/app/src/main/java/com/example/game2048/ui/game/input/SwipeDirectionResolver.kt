package com.example.game2048.ui.game.input

import com.example.game2048.core.Direction
import com.example.game2048.core.GridType
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

object SwipeDirectionResolver {

    fun resolve(
        deltaX: Float,
        deltaY: Float,
        gridType: GridType,
        minDistance: Float
    ): Direction? {
        require(minDistance.isFinite() && minDistance > 0f)

        if (!deltaX.isFinite() || !deltaY.isFinite()) {
            return null
        }

        val distance = hypot(
            deltaX.toDouble(),
            deltaY.toDouble()
        )

        if (distance < minDistance) {
            return null
        }

        return when (gridType) {
            GridType.SQUARE -> resolveSquare(
                deltaX,
                deltaY
            )

            GridType.HEXAGONAL -> resolveHexagonal(
                deltaX,
                deltaY
            )
        }
    }

    private fun resolveSquare(
        deltaX: Float,
        deltaY: Float
    ): Direction {
        return if (abs(deltaX) >= abs(deltaY)) {
            if (deltaX > 0f) {
                Direction.RIGHT
            } else {
                Direction.LEFT
            }
        } else {
            if (deltaY > 0f) {
                Direction.DOWN
            } else {
                Direction.UP
            }
        }
    }

    private fun resolveHexagonal(
        deltaX: Float,
        deltaY: Float
    ): Direction {
        val angle = Math.toDegrees(
            atan2(
                deltaY.toDouble(),
                deltaX.toDouble()
            )
        )

        return when {
            angle >= -30.0 && angle < 30.0 ->
                Direction.RIGHT

            angle >= 30.0 && angle < 90.0 ->
                Direction.LOWER_RIGHT

            angle >= 90.0 && angle < 150.0 ->
                Direction.LOWER_LEFT

            angle >= 150.0 || angle < -150.0 ->
                Direction.LEFT

            angle >= -150.0 && angle < -90.0 ->
                Direction.UPPER_LEFT

            else ->
                Direction.UPPER_RIGHT
        }
    }
}