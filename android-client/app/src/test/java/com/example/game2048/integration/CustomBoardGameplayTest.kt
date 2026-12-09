package com.example.game2048.integration

import com.example.game2048.core.BoardFactory
import com.example.game2048.core.CellPosition
import com.example.game2048.core.Direction
import com.example.game2048.core.GameEngine
import com.example.game2048.core.GameState
import com.example.game2048.core.GameStatus
import com.example.game2048.core.GridType
import com.example.game2048.core.TileSpawner
import com.example.game2048.domain.board.CustomBoard
import com.example.game2048.domain.board.CustomBoardValidator
import com.example.game2048.testing.RandomBoardGenerator
import com.example.game2048.ui.boardeditor.EditorGrid
import com.example.game2048.ui.game.GameViewModel
import org.junit.Assert.*
import org.junit.Test
import java.util.Random as JavaRandom
import kotlin.random.Random

class CustomBoardGameplayTest {

    companion object {

        private const val RANDOM_SEED = 2048

        private const val MIN_CELLS = 7

        private const val SIMULATION_STEPS = 200

        private const val GAMES_PER_SIZE = 3
    }

    @Test
    fun shouldGenerateValidSquareBoardsOfEverySize() {
        verifyGeneratedBoards(GridType.SQUARE)
    }

    @Test
    fun shouldGenerateValidHexagonalBoardsOfEverySize() {
        verifyGeneratedBoards(GridType.HEXAGONAL)
    }

    @Test
    fun shouldSimulateGamesOnRandomSquareBoards() {
        simulateRandomBoards(GridType.SQUARE)
    }

    @Test
    fun shouldSimulateGamesOnRandomHexagonalBoards() {
        simulateRandomBoards(GridType.HEXAGONAL)
    }

    @Test
    fun shouldPlayOnSquareBoardWithHole() {
        val board = CustomBoard.createDraft(
            name = "Square Ring",
            gridType = GridType.SQUARE,
            cells = BoardFactory.square(3).cells -
                    CellPosition(1, 1)
        )

        repeat(10) { index ->
            simulateGame(
                board = board,
                seed = RANDOM_SEED + index
            )
        }
    }

    @Test
    fun shouldPlayOnHexagonalBoardWithHole() {
        val board = CustomBoard.createDraft(
            name = "Hexagonal Ring",
            gridType = GridType.HEXAGONAL,
            cells = BoardFactory.hexagonal(2).cells -
                    CellPosition(0, 0)
        )

        repeat(10) { index ->
            simulateGame(
                board = board,
                seed = RANDOM_SEED + index
            )
        }
    }

    @Test
    fun shouldPlayOnNarrowSquareBoard() {
        val board = CustomBoard.createDraft(
            name = "Horizontal Line",
            gridType = GridType.SQUARE,
            cells = (0 until 7).map {
                CellPosition(it, 0)
            }.toSet()
        )

        simulateGame(
            board = board,
            seed = RANDOM_SEED
        )
    }

    @Test
    fun shouldPlayOnNarrowHexagonalBoard() {
        val board = CustomBoard.createDraft(
            name = "Hexagonal Line",
            gridType = GridType.HEXAGONAL,
            cells = (-3..3).map {
                CellPosition(it, -it)
            }.toSet()
        )

        simulateGame(
            board = board,
            seed = RANDOM_SEED
        )
    }

    @Test
    fun shouldDetectGameOverOnCustomSquareBoard() {
        val board = CustomBoard.createDraft(
            name = "Horizontal Line",
            gridType = GridType.SQUARE,
            cells = (0 until 7).map {
                CellPosition(it, 0)
            }.toSet()
        )

        val tiles = mapOf(
            CellPosition(0, 0) to 2L,
            CellPosition(1, 0) to 2L,
            CellPosition(2, 0) to 8L,
            CellPosition(3, 0) to 16L,
            CellPosition(4, 0) to 32L,
            CellPosition(5, 0) to 64L,
            CellPosition(6, 0) to 128L
        )

        val initialState = GameState(
            board.definition,
            tiles,
            0L,
            false,
            GameStatus.ACTIVE
        )

        val viewModel = createViewModel(
            RANDOM_SEED
        )

        viewModel.restoreGame(
            board,
            initialState
        )

        performMove(
            viewModel,
            Direction.LEFT
        )

        val state = viewModel.uiState.value

        assertEquals(
            GameStatus.GAME_OVER,
            state.status
        )

        assertEquals(4L, state.score)

        assertFalse(state.canMove)
        assertFalse(state.canContinue)

        assertEquals(
            7,
            state.gameState!!.occupiedCellCount
        )
    }

    @Test
    fun shouldDetectVictoryOnCustomHexagonalBoard() {
        val board = CustomBoard.createDraft(
            name = "Honeycomb",
            gridType = GridType.HEXAGONAL,
            cells = BoardFactory.hexagonal(1).cells
        )

        val initialState = GameState(
            board.definition,
            mapOf(
                CellPosition(0, 0) to 1024L,
                CellPosition(1, 0) to 1024L
            ),
            0L,
            false,
            GameStatus.ACTIVE
        )

        val viewModel = createViewModel(
            RANDOM_SEED
        )

        viewModel.restoreGame(
            board,
            initialState
        )

        performMove(
            viewModel,
            Direction.LEFT
        )

        val state = viewModel.uiState.value

        assertEquals(
            GameStatus.VICTORY,
            state.status
        )

        assertEquals(2048L, state.score)
        assertEquals(2048L, state.bestScore)

        assertEquals(
            2048L,
            state.gameState!!.maxTileValue
        )

        assertTrue(
            state.gameState!!.isVictoryAchieved
        )

        assertFalse(state.canMove)

        viewModel.keepPlaying()

        assertEquals(
            GameStatus.ACTIVE,
            viewModel.uiState.value.status
        )

        assertTrue(
            viewModel.uiState.value.canMove
        )
    }

    @Test
    fun shouldRestoreStateAfterUndoOnRandomBoards() {
        val generator = RandomBoardGenerator(
            Random(RANDOM_SEED)
        )

        for (gridType in GridType.entries) {

            repeat(30) { index ->

                val board = generator.generate(
                    gridType = gridType,
                    cellCount = 7 + index
                )

                val viewModel = createViewModel(
                    RANDOM_SEED + index
                )

                viewModel.startNewGame(board)

                val before = viewModel
                    .uiState.value.gameState!!

                var successfulMove = false

                for (direction in gridType.directions) {

                    performMove(
                        viewModel,
                        direction
                    )

                    val after = viewModel
                        .uiState.value.gameState!!

                    if (after !== before) {
                        successfulMove = true
                        break
                    }
                }

                assertTrue(
                    "Expected at least one successful move",
                    successfulMove
                )

                val movedState = viewModel.uiState.value

                assertEquals(
                    GameStatus.ACTIVE,
                    movedState.status
                )

                assertTrue(movedState.canUndo)

                val bestBeforeUndo =
                    movedState.bestScore

                viewModel.undo()

                val restored = viewModel.uiState.value

                assertSame(
                    before,
                    restored.gameState
                )

                assertEquals(
                    bestBeforeUndo,
                    restored.bestScore
                )

                assertFalse(restored.canUndo)

                verifyState(
                    board,
                    restored.gameState!!
                )
            }
        }
    }

    private fun verifyGeneratedBoards(
        gridType: GridType
    ) {
        val generator = RandomBoardGenerator(
            Random(RANDOM_SEED)
        )

        for (cellCount in MIN_CELLS..CustomBoardValidator.maxCells(gridType)) {

            val board = generator.generate(
                gridType,
                cellCount
            )

            assertEquals(
                cellCount,
                board.cellCount
            )

            assertEquals(
                gridType,
                board.gridType
            )

            assertTrue(
                EditorGrid.availableCells(gridType)
                    .containsAll(
                        board.definition.cells
                    )
            )

            val validation =
                CustomBoardValidator.validate(
                    name = board.title,
                    gridType = board.gridType,
                    cells = board.definition.cells
                )

            assertTrue(
                validation.errors.toString(),
                validation.isValid
            )
        }
    }

    private fun simulateRandomBoards(
        gridType: GridType
    ) {
        val generator = RandomBoardGenerator(
            Random(RANDOM_SEED)
        )

        for (cellCount in MIN_CELLS..CustomBoardValidator.maxCells(gridType)) {

            repeat(GAMES_PER_SIZE) { gameIndex ->

                val seed =
                    RANDOM_SEED +
                            cellCount * GAMES_PER_SIZE +
                            gameIndex

                val board = generator.generate(
                    gridType = gridType,
                    cellCount = cellCount
                )

                try {
                    simulateGame(
                        board = board,
                        seed = seed
                    )
                } catch (error: AssertionError) {
                    throw AssertionError(
                        "Simulation failed: " +
                                "gridType=$gridType, " +
                                "cellCount=$cellCount, " +
                                "seed=$seed, " +
                                "cells=${board.definition.cells}",
                        error
                    )
                }
            }
        }
    }

    private fun simulateGame(
        board: CustomBoard,
        seed: Int
    ) {
        val random = Random(seed)

        val viewModel = createViewModel(seed)

        viewModel.startNewGame(board)

        val initialState = viewModel
            .uiState.value.gameState!!

        assertEquals(0L, initialState.score)

        assertEquals(
            2,
            initialState.occupiedCellCount
        )

        assertEquals(
            GameStatus.ACTIVE,
            initialState.status
        )

        verifyState(board, initialState)

        repeat(SIMULATION_STEPS) {

            val uiState = viewModel.uiState.value

            val before = uiState.gameState!!

            when (before.status) {

                GameStatus.VICTORY -> {
                    viewModel.keepPlaying()
                    return@repeat
                }

                GameStatus.GAME_OVER,
                GameStatus.FINISHED -> {
                    return
                }

                GameStatus.ACTIVE -> Unit
            }

            val direction =
                board.gridType.directions.random(
                    random
                )

            performMove(
                viewModel,
                direction
            )

            val updatedUiState =
                viewModel.uiState.value

            val after =
                updatedUiState.gameState!!

            verifyState(board, after)

            assertNull(
                updatedUiState.errorMessage
            )

            assertFalse(
                updatedUiState.isAnimating
            )

            assertTrue(
                updatedUiState.bestScore >= after.score
            )

            assertTrue(
                updatedUiState.bestScore >=
                        uiState.bestScore
            )

            if (before === after) {

                assertEquals(
                    before.tiles,
                    after.tiles
                )

                assertEquals(
                    before.score,
                    after.score
                )

            } else {

                assertTrue(
                    after.score >= before.score
                )

                val beforeSum =
                    before.tiles.values.sum()

                val afterSum =
                    after.tiles.values.sum()

                val spawnedValue =
                    afterSum - beforeSum

                assertTrue(
                    "Unexpected spawned value: $spawnedValue",
                    spawnedValue == 2L ||
                            spawnedValue == 4L
                )

                assertTrue(
                    after.occupiedCellCount <=
                            before.occupiedCellCount + 1
                )
            }
        }
    }

    private fun verifyState(
        board: CustomBoard,
        state: GameState
    ) {
        assertEquals(
            board.gridType,
            state.board.gridType
        )

        assertEquals(
            board.definition.cells,
            state.board.cells
        )

        assertTrue(
            state.score >= 0L
        )

        assertTrue(
            state.occupiedCellCount in
                    2..board.cellCount
        )

        assertEquals(
            board.cellCount,
            state.occupiedCellCount +
                    state.emptyCellCount
        )

        assertEquals(
            state.tiles.size,
            state.occupiedCellCount
        )

        assertTrue(
            state.tiles.keys.all {
                board.definition.contains(it)
            }
        )

        assertTrue(
            state.tiles.values.all {
                isValidTileValue(it)
            }
        )

        if (state.maxTileValue >= 2048L) {
            assertTrue(state.isVictoryAchieved)
        }

        when (state.status) {

            GameStatus.ACTIVE -> {
                assertTrue(
                    hasAvailableMoves(state)
                )
            }

            GameStatus.VICTORY,
            GameStatus.FINISHED -> {
                assertTrue(
                    state.isVictoryAchieved
                )
            }

            GameStatus.GAME_OVER -> {
                assertFalse(
                    hasAvailableMoves(state)
                )
            }
        }
    }

    private fun hasAvailableMoves(
        state: GameState
    ): Boolean {

        for ((position, value) in state.tiles) {

            for (direction in
            state.board.gridType.directions
            ) {

                val neighbor =
                    position.move(direction)

                if (!state.board.contains(neighbor)) {
                    continue
                }

                val neighborValue =
                    state.getTileValue(neighbor)

                if (
                    neighborValue == 0L ||
                    neighborValue == value
                ) {
                    return true
                }
            }
        }

        return false
    }

    private fun isValidTileValue(
        value: Long
    ): Boolean {
        return value >= 2L &&
                (value and (value - 1L)) == 0L
    }

    private fun performMove(
        viewModel: GameViewModel,
        direction: Direction
    ) {
        viewModel.move(direction)

        viewModel.uiState.value.animation?.let {
            viewModel.completeAnimation(it)
        }
    }

    private fun createViewModel(
        seed: Int
    ): GameViewModel {

        val engine = GameEngine(
            TileSpawner(
                JavaRandom(seed.toLong())
            )
        )

        return GameViewModel(engine)
    }
}