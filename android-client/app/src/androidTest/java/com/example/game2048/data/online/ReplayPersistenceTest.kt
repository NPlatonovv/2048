package com.example.game2048.data.online

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.game2048.core.ReplayTrace
import com.example.game2048.core.GameStatus
import com.example.game2048.data.local.GameDatabase
import com.example.game2048.data.local.mapper.SavedGameMapper
import com.example.game2048.domain.board.BoardSnapshot
import com.example.game2048.domain.board.StandardBoard
import com.example.game2048.domain.game.SavedGame
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReplayPersistenceTest {
    @Test fun replaySurvivesSavingAndPreservesFutureSpawns() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, GameDatabase::class.java).build()
        try {
            val board = StandardBoard.findById("square-4")!!
            var replay = ReplayTrace.start(-1234L)
            val engine = ReplayTrace.newEngine(replay.seed())
            engine.startNewGame(board.definition)
            val direction = board.gridType.directions.first { engine.move(it) }
            replay = replay.append(ReplayTrace.moveCode(direction))
            assertEquals(GameStatus.ACTIVE, engine.state.status)
            val saved = SavedGame(BoardSnapshot.from(board), engine.state, engine.previousState, replay)
            db.savedGameDao().save(SavedGameMapper.toEntity(saved, 1))
            val restored = SavedGameMapper.toDomain(requireNotNull(db.savedGameDao().get()))
            assertEquals(replay, restored.replay)
            val reconstructed = requireNotNull(restored.replay).reconstruct(restored.board.definition)
            assertTrue(ReplayTrace.sameState(engine.state, reconstructed.state))
            assertTrue(ReplayTrace.sameState(engine.previousState, reconstructed.previousState))
            val next = board.gridType.directions.first { engine.move(it) }
            assertTrue(reconstructed.move(next))
            assertTrue(ReplayTrace.sameState(engine.state, reconstructed.state))
        } finally { db.close() }
    }
}
