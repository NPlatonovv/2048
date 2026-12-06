package com.example.game2048.data.local.serialization

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.game2048.core.BoardDefinition
import com.example.game2048.core.BoardFactory
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GameState
import com.example.game2048.core.GameStatus
import com.example.game2048.core.GridType
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GameStateJsonCodecTest {

    private val board =
        BoardFactory.square(4)

    @Test
    fun shouldRestoreActiveGameState() {
        val original = createState()

        val restored = roundTrip(original)

        assertStatesEqual(original, restored)
    }

    @Test
    fun shouldRestoreHexagonalGameState() {
        val hexagonal =
            BoardFactory.hexagonal(2)

        val original = GameState(
            hexagonal,
            mapOf(
                CellPosition(-2, 0) to 16L,
                CellPosition(1, -1) to 32L
            ),
            128L,
            false,
            GameStatus.ACTIVE
        )

        assertStatesEqual(
            original,
            roundTrip(original)
        )
    }

    @Test
    fun shouldRestoreGameOnBoardWithHole() {
        val custom = BoardDefinition(
            GridType.SQUARE,
            BoardFactory.square(3).cells -
                    CellPosition(1, 1)
        )

        val original = GameState(
            custom,
            mapOf(
                CellPosition(0, 1) to 4L,
                CellPosition(2, 1) to 8L
            ),
            32L,
            false,
            GameStatus.ACTIVE
        )

        assertStatesEqual(
            original,
            roundTrip(original)
        )
    }

    @Test
    fun shouldPreserveVictoryStatus() {
        val original = GameState(
            board,
            mapOf(
                CellPosition(0, 0) to 2048L,
                CellPosition(1, 0) to 2L
            ),
            2048L,
            true,
            GameStatus.VICTORY
        )

        val restored = roundTrip(original)

        assertStatesEqual(original, restored)

        assertTrue(
            restored.isVictoryAchieved
        )
    }

    @Test
    fun shouldPreserveVictoryFlagAfterKeepPlaying() {
        val original = GameState(
            board,
            mapOf(
                CellPosition(0, 0) to 4096L,
                CellPosition(1, 0) to 2L
            ),
            8192L,
            true,
            GameStatus.ACTIVE
        )

        assertStatesEqual(
            original,
            roundTrip(original)
        )
    }

    @Test
    fun shouldPreserveLargeLongValues() {
        val original = GameState(
            board,
            mapOf(
                CellPosition(0, 0) to (1L shl 54),
                CellPosition(1, 0) to 2L
            ),
            Long.MAX_VALUE - 100L,
            true,
            GameStatus.ACTIVE
        )

        assertStatesEqual(
            original,
            roundTrip(original)
        )
    }

    @Test
    fun shouldRejectNegativeScore() {
        val json = createJson()

        json.put("score", -1L)

        assertInvalid(json)
    }

    @Test
    fun shouldRejectInvalidTileValue() {
        val json = createJson()

        json.getJSONArray("tiles")
            .getJSONObject(0)
            .put("value", 3L)

        assertInvalid(json)
    }

    @Test
    fun shouldRejectTileOutsideBoard() {
        val json = createJson()

        json.getJSONArray("tiles")
            .getJSONObject(0)
            .put("x", 100)

        assertInvalid(json)
    }

    @Test
    fun shouldRejectDuplicateTilePositions() {
        val json = createJson()

        val tiles = json.getJSONArray("tiles")

        tiles.put(
            tiles.getJSONObject(0)
        )

        assertInvalid(json)
    }

    @Test
    fun shouldRejectUnknownGameStatus() {
        val json = createJson()

        json.put("status", "UNKNOWN")

        assertInvalid(json)
    }

    @Test
    fun shouldRejectUnsupportedVersion() {
        val json = createJson()

        json.put("version", 999)

        assertInvalid(json)
    }

    @Test
    fun shouldRejectScoreStoredAsString() {
        val json = createJson()

        json.put("score", "128")

        assertInvalid(json)
    }

    @Test
    fun shouldRejectFractionalTileValue() {
        val json = createJson()

        json.getJSONArray("tiles")
            .getJSONObject(0)
            .put("value", 2.5)

        assertInvalid(json)
    }

    @Test
    fun shouldRejectInvalidVictoryFlag() {
        val json = createJson()

        json.put(
            "victoryAchieved",
            "false"
        )

        assertInvalid(json)
    }

    private fun createState(): GameState {

        return GameState(
            board,
            mapOf(
                CellPosition(0, 0) to 4L,
                CellPosition(1, 0) to 8L,
                CellPosition(3, 3) to 2L
            ),
            12L,
            false,
            GameStatus.ACTIVE
        )
    }

    private fun createJson(): JSONObject {

        return JSONObject(
            GameStateJsonCodec.encode(
                createState()
            )
        )
    }

    private fun roundTrip(
        state: GameState
    ): GameState {

        return GameStateJsonCodec.decode(
            json = GameStateJsonCodec.encode(state),
            board = state.board
        )
    }

    private fun assertInvalid(
        json: JSONObject
    ) {
        assertThrows(
            IllegalArgumentException::class.java
        ) {
            GameStateJsonCodec.decode(
                json = json.toString(),
                board = board
            )
        }
    }

    private fun assertStatesEqual(
        expected: GameState,
        actual: GameState
    ) {
        assertEquals(expected.score, actual.score)
        assertEquals(expected.status, actual.status)
        assertEquals(expected.tiles, actual.tiles)

        assertEquals(
            expected.isVictoryAchieved,
            actual.isVictoryAchieved
        )

        assertEquals(
            expected.board.gridType,
            actual.board.gridType
        )

        assertEquals(
            expected.board.cells,
            actual.board.cells
        )
    }
}