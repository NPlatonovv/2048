package com.example.game2048.ui.game.input

import com.example.game2048.core.Direction
import com.example.game2048.core.GridType
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class SwipeDirectionResolverTest {

    private val minDistance = 24f

    @Test
    fun shouldResolveSquareDirections() {
        assertSquare(100f, 0f, Direction.RIGHT)
        assertSquare(-100f, 0f, Direction.LEFT)
        assertSquare(0f, -100f, Direction.UP)
        assertSquare(0f, 100f, Direction.DOWN)
    }

    @Test
    fun shouldResolveDominantSquareAxis() {
        assertSquare(100f, 30f, Direction.RIGHT)
        assertSquare(-100f, 30f, Direction.LEFT)
        assertSquare(30f, -100f, Direction.UP)
        assertSquare(30f, 100f, Direction.DOWN)
    }

    @Test
    fun shouldPreferHorizontalAxisOnSquareDiagonal() {
        assertSquare(100f, 100f, Direction.RIGHT)
        assertSquare(-100f, -100f, Direction.LEFT)
    }

    @Test
    fun shouldResolveHexagonalDirections() {
        assertHexagonal(0.0, Direction.RIGHT)
        assertHexagonal(60.0, Direction.LOWER_RIGHT)
        assertHexagonal(120.0, Direction.LOWER_LEFT)
        assertHexagonal(180.0, Direction.LEFT)
        assertHexagonal(-120.0, Direction.UPPER_LEFT)
        assertHexagonal(-60.0, Direction.UPPER_RIGHT)
    }

    @Test
    fun shouldResolveHexagonalSectorBoundaries() {
        assertHexagonal(29.0, Direction.RIGHT)
        assertHexagonal(31.0, Direction.LOWER_RIGHT)

        assertHexagonal(89.0, Direction.LOWER_RIGHT)
        assertHexagonal(91.0, Direction.LOWER_LEFT)

        assertHexagonal(149.0, Direction.LOWER_LEFT)
        assertHexagonal(151.0, Direction.LEFT)

        assertHexagonal(-151.0, Direction.LEFT)
        assertHexagonal(-149.0, Direction.UPPER_LEFT)

        assertHexagonal(-91.0, Direction.UPPER_LEFT)
        assertHexagonal(-89.0, Direction.UPPER_RIGHT)

        assertHexagonal(-31.0, Direction.UPPER_RIGHT)
        assertHexagonal(-29.0, Direction.RIGHT)
    }

    @Test
    fun shouldIgnoreShortSquareSwipe() {
        val result = SwipeDirectionResolver.resolve(
            deltaX = 10f,
            deltaY = 5f,
            gridType = GridType.SQUARE,
            minDistance = minDistance
        )

        assertNull(result)
    }

    @Test
    fun shouldIgnoreShortHexagonalSwipe() {
        val result = SwipeDirectionResolver.resolve(
            deltaX = 5f,
            deltaY = 10f,
            gridType = GridType.HEXAGONAL,
            minDistance = minDistance
        )

        assertNull(result)
    }

    @Test
    fun shouldIgnoreTap() {
        val result = SwipeDirectionResolver.resolve(
            deltaX = 0f,
            deltaY = 0f,
            gridType = GridType.SQUARE,
            minDistance = minDistance
        )

        assertNull(result)
    }

    @Test
    fun shouldAcceptSwipeAtMinimumDistance() {
        assertSquare(
            minDistance,
            0f,
            Direction.RIGHT
        )
    }

    @Test
    fun shouldIgnoreInvalidDisplacement() {
        val result = SwipeDirectionResolver.resolve(
            deltaX = Float.NaN,
            deltaY = 100f,
            gridType = GridType.SQUARE,
            minDistance = minDistance
        )

        assertNull(result)
    }

    @Test
    fun shouldRejectInvalidMinimumDistance() {
        val invalidDistances = listOf(
            0f,
            -1f,
            Float.NaN,
            Float.POSITIVE_INFINITY
        )

        invalidDistances.forEach { distance ->
            assertThrows(
                IllegalArgumentException::class.java
            ) {
                SwipeDirectionResolver.resolve(
                    deltaX = 100f,
                    deltaY = 0f,
                    gridType = GridType.SQUARE,
                    minDistance = distance
                )
            }
        }
    }

    private fun assertSquare(
        deltaX: Float,
        deltaY: Float,
        expected: Direction
    ) {
        val actual = SwipeDirectionResolver.resolve(
            deltaX = deltaX,
            deltaY = deltaY,
            gridType = GridType.SQUARE,
            minDistance = minDistance
        )

        assertEquals(expected, actual)
    }

    private fun assertHexagonal(
        angleDegrees: Double,
        expected: Direction
    ) {
        val angle = Math.toRadians(angleDegrees)

        val deltaX = (
                cos(angle) * 100.0
                ).toFloat()

        val deltaY = (
                sin(angle) * 100.0
                ).toFloat()

        val actual = SwipeDirectionResolver.resolve(
            deltaX = deltaX,
            deltaY = deltaY,
            gridType = GridType.HEXAGONAL,
            minDistance = minDistance
        )

        assertEquals(expected, actual)
    }
}