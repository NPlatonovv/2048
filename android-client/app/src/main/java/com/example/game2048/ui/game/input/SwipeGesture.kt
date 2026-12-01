package com.example.game2048.ui.game.input

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.game2048.core.Direction
import com.example.game2048.core.GridType

@Composable
fun Modifier.swipeGesture(
    gridType: GridType,
    enabled: Boolean,
    onSwipe: (Direction) -> Unit
): Modifier {
    val currentOnSwipe by rememberUpdatedState(onSwipe)

    if (!enabled) {
        return this
    }

    return this.pointerInput(gridType, enabled) {
        val minDistance = 24.dp.toPx()

        awaitEachGesture {
            val down = awaitFirstDown(
                requireUnconsumed = true
            )

            val pointerId = down.id
            val startPosition = down.position

            down.consume()

            while (true) {
                val event = awaitPointerEvent()

                val change = event.changes.firstOrNull {
                    it.id == pointerId
                } ?: break

                val anotherPointerPressed =
                    event.changes.any {
                        it.id != pointerId && it.pressed
                    }

                if (anotherPointerPressed ||
                    change.isConsumed
                ) {
                    event.changes.forEach {
                        it.consume()
                    }

                    break
                }

                val displacement =
                    change.position - startPosition

                change.consume()

                if (!change.pressed) {
                    val direction =
                        SwipeDirectionResolver.resolve(
                            deltaX = displacement.x,
                            deltaY = displacement.y,
                            gridType = gridType,
                            minDistance = minDistance
                        )

                    direction?.let {
                        currentOnSwipe(it)
                    }

                    break
                }
            }
        }
    }
}