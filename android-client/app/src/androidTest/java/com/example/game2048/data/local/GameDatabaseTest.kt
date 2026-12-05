package com.example.game2048.data.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.game2048.Game2048Application
import com.example.game2048.data.local.entity.CustomBoardEntity
import com.example.game2048.data.local.entity.LocalRecordEntity
import com.example.game2048.data.local.entity.SavedGameEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class GameDatabaseTest {

    @Test
    fun shouldUseRegisteredApplicationClass() {
        val context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        assertTrue(
            context.applicationContext
                    is Game2048Application
        )
    }

    @Test
    fun shouldProvideSingleDatabaseInstance() {
        val context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        val application =
            context.applicationContext as Game2048Application

        val first = application.container.database

        val second = application.container.database

        val third = GameDatabase.getInstance(context)

        assertSame(first, second)
        assertSame(first, third)
    }

    @Test
    fun shouldPersistDataAfterClosingAndReopeningDatabase() =
        runBlocking {

            val context = InstrumentationRegistry
                .getInstrumentation()
                .targetContext

            val databaseName =
                "game2048_test_${UUID.randomUUID()}.db"

            fun openDatabase(): GameDatabase {

                return Room.databaseBuilder(
                    context,
                    GameDatabase::class.java,
                    databaseName
                ).build()
            }

            val board = CustomBoardEntity(
                id = "custom-board-1",
                title = "My Board",
                gridType = "SQUARE",
                status = "DRAFT",
                cellsJson =
                    """[{"x":0,"y":0}]""",
                createdAt = 1000L,
                updatedAt = 1000L
            )

            val game = SavedGameEntity(
                boardId = board.id,
                boardSnapshotJson =
                    """{"title":"My Board"}""",
                currentStateJson =
                    """{"score":128}""",
                previousStateJson =
                    """{"score":64}""",
                updatedAt = 2000L
            )

            val record = LocalRecordEntity(
                boardId = board.id,
                geometryKey = "geometry-A",
                bestScore = 128L,
                achievedAt = 2000L
            )

            try {
                val first = openDatabase()

                try {
                    first.customBoardDao().insert(board)

                    first.savedGameDao().save(game)

                    first.localRecordDao()
                        .recordBest(record)

                } finally {
                    first.close()
                }

                val second = openDatabase()

                try {
                    assertEquals(
                        board,
                        second.customBoardDao()
                            .findById(board.id)
                    )

                    assertEquals(
                        game,
                        second.savedGameDao().get()
                    )

                    assertEquals(
                        record,
                        second.localRecordDao().find(
                            record.boardId,
                            record.geometryKey
                        )
                    )

                } finally {
                    second.close()
                }

            } finally {
                context.deleteDatabase(databaseName)
            }

            Unit
        }

    @Test
    fun shouldPreserveGameAndRecordAfterDraftDeletion() =
        runBlocking {

            val context = InstrumentationRegistry
                .getInstrumentation()
                .targetContext

            val database =
                Room.inMemoryDatabaseBuilder(
                    context,
                    GameDatabase::class.java
                ).build()

            val board = CustomBoardEntity(
                id = "custom-board-1",
                title = "My Board",
                gridType = "SQUARE",
                status = "DRAFT",
                cellsJson =
                    """[{"x":0,"y":0}]""",
                createdAt = 1000L,
                updatedAt = 1000L
            )

            val game = SavedGameEntity(
                boardId = board.id,
                boardSnapshotJson =
                    """{"title":"My Board"}""",
                currentStateJson =
                    """{"score":128}""",
                previousStateJson = null,
                updatedAt = 2000L
            )

            val record = LocalRecordEntity(
                boardId = board.id,
                geometryKey = "geometry-A",
                bestScore = 128L,
                achievedAt = 2000L
            )

            try {
                database.customBoardDao().insert(board)

                database.savedGameDao().save(game)

                database.localRecordDao()
                    .recordBest(record)

                assertEquals(
                    1,
                    database.customBoardDao()
                        .deleteDraft(board.id)
                )

                assertNull(
                    database.customBoardDao()
                        .findById(board.id)
                )

                assertEquals(
                    game,
                    database.savedGameDao().get()
                )

                assertEquals(
                    record,
                    database.localRecordDao().find(
                        record.boardId,
                        record.geometryKey
                    )
                )
            } finally {
                database.close()
            }
        }
}