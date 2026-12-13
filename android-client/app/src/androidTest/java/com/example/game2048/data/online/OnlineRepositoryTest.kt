package com.example.game2048.data.online

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.game2048.core.BoardFactory
import com.example.game2048.core.GameEngine
import com.example.game2048.core.GridType
import com.example.game2048.data.auth.AuthSession
import com.example.game2048.data.auth.SessionManager
import com.example.game2048.data.auth.SessionStore
import com.example.game2048.data.board.RoomBoardRepository
import com.example.game2048.data.local.GameDatabase
import com.example.game2048.domain.board.BoardStatus
import com.example.game2048.domain.board.CustomBoard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class OnlineRepositoryTest {
    private val owner = UUID.randomUUID()
    private val other = UUID.randomUUID()
    private val draft = CustomBoard.createDraft("Local shape", GridType.SQUARE, BoardFactory.square(3).cells)
    private fun dto(board: CustomBoard = draft, status: String = "PUBLISHED", player: UUID = owner) =
        BoardDto(board.id, board.title, board.gridType.name, "CUSTOM", status, player.toString(), "Owner",
            board.cellCount, board.definition.cells.map { CellDto(it.x(), it.y()) })

    private inner class FakeApi : OnlineApi {
        var response = dto()
        var mine = listOf(response)
        var submissions = 0
        var requestedPage = -1
        override suspend fun standard() = emptyList<BoardDto>()
        override suspend fun mine(player: UUID): List<BoardDto> = mine
        override suspend fun browse(search: String, page: Int, size: Int): BoardPageDto {
            requestedPage = page
            return BoardPageDto(listOf(response), page, size, 1, 1)
        }
        override suspend fun board(id: String, player: UUID?): BoardDto = response
        override suspend fun publish(body: PublishBoardDto, player: UUID): BoardDto {
            assertEquals(owner, player)
            assertEquals(draft.id, body.id)
            return response
        }
        override suspend fun hide(id: String, player: UUID): BoardDto { response = response.copy(status = "HIDDEN"); return response }
        override suspend fun republish(id: String, player: UUID): BoardDto { response = response.copy(status = "PUBLISHED"); return response }
        override suspend fun leaderboard(id: String, player: UUID?): LeaderboardDto = LeaderboardDto(id, emptyList(), null, 0)
        override suspend fun submit(id: String, body: ScoreDto, player: UUID): LeaderboardDto {
            submissions++
            val row = LeaderboardEntryDto(1, player.toString(), "Owner", body.score, "2026-01-01T00:00:00Z")
            return LeaderboardDto(id, listOf(row), row, 1)
        }
    }

    private suspend fun scenario(block: suspend (GameDatabase, OnlineRepository, FakeApi, SessionManager) -> Unit) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, GameDatabase::class.java).build()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val store = object : SessionStore {
            private var active: AuthSession? = null
            override fun load() = active
            override fun save(session: AuthSession) { active = session }
            override fun clear() { active = null }
        }
        val sessions = SessionManager(store, scope)
        val api = FakeApi()
        val remote = OnlineRepository(OnlineBoardStore(db), sessions, { api }, { api })
        try {
            sessions.save(AuthSession("access", Instant.now().plusSeconds(3600), owner, "Owner"))
            block(db, remote, api, sessions)
        } finally {
            scope.cancel()
            db.close()
        }
    }

    @Test fun publishesDraftAndPersistsServerStatus() = runBlocking {
        scenario { db, remote, _, _ ->
            RoomBoardRepository(db).createDraft(draft)
            val published = remote.publish(draft, owner).board
            assertEquals(BoardStatus.PUBLISHED, published.status)
            assertNull(db.customBoardDao().findById(draft.id))
            assertTrue(remote.cachedBoards.first().single().owned)
            assertEquals(BoardStatus.HIDDEN, remote.hide(published, owner).board.status)
            val hidden = remote.cachedBoards.first().single().remote.board
            assertEquals(BoardStatus.PUBLISHED, remote.publish(hidden, owner).board.status)
        }
    }

    @Test fun syncReconcilesUnchangedDraftButKeepsEditedDraft() = runBlocking {
        scenario { db, remote, api, _ ->
            val repository = RoomBoardRepository(db)
            repository.createDraft(draft)
            val edited = draft.edit("Edited locally", GridType.SQUARE, BoardFactory.square(4).cells)
            repository.updateDraft(edited)
            remote.syncMine(owner)
            assertEquals("Edited locally", repository.findById(draft.id)?.title)
            repository.updateDraft(draft)
            remote.syncMine(owner)
            assertNull(repository.findById(draft.id))
            api.mine = emptyList()
            remote.syncMine(owner)
            assertTrue(remote.cachedBoards.first().isEmpty())
        }
    }

    @Test fun guestDownloadsAndPlaysWithoutSession() = runBlocking {
        scenario { _, remote, api, sessions ->
            sessions.clear()
            val page = remote.browse("Local", 0)
            assertEquals(0, api.requestedPage)
            remote.download(page.items.single().board.id)
            val cached = remote.cachedBoards.first().single()
            assertFalse(cached.owned)
            assertTrue(cached.downloaded)
            assertEquals(draft.definition.cells, cached.remote.board.definition.cells)
            val game = GameEngine().startNewGame(cached.remote.board.definition)
            assertEquals(2, game.tiles.size)
            remote.removeDownload(draft.id)
            assertTrue(remote.cachedBoards.first().isEmpty())
        }
    }

    @Test fun downloadedBoardSurvivesDatabaseReopen() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "download_${UUID.randomUUID()}.db"
        fun open() = Room.databaseBuilder(context, GameDatabase::class.java, name).build()
        try {
            val first = open()
            try {
                OnlineBoardStore(first).saveDownload(dto().toRemoteBoard())
            } finally { first.close() }
            val second = open()
            try {
                val cached = OnlineBoardStore(second).boards.first().single()
                assertTrue(cached.downloaded)
                assertEquals(draft.id, cached.remote.board.id)
                assertEquals(draft.definition.cells, cached.remote.board.definition.cells)
                assertEquals(2, GameEngine().startNewGame(cached.remote.board.definition).tiles.size)
            } finally { second.close() }
        } finally { context.deleteDatabase(name) }
        Unit
    }

    @Test fun preservesDownloadedCopyWhenOwnedCatalogChanges() = runBlocking {
        scenario { _, remote, api, _ ->
            remote.syncMine(owner)
            remote.download(draft.id)
            api.mine = emptyList()
            remote.syncMine(owner)
            val cached = remote.cachedBoards.first().single()
            assertFalse(cached.owned)
            assertTrue(cached.downloaded)
        }
    }

    @Test fun rejectsWrongOwnerAndAccountChanges() = runBlocking {
        scenario { _, remote, api, sessions ->
            api.mine = listOf(dto(player = other))
            assertTrue(runCatching { remote.syncMine(owner) }.isFailure)
            assertTrue(remote.cachedBoards.first().isEmpty())
            sessions.save(AuthSession("other-access", Instant.now().plusSeconds(3600), other, "Other"))
            assertTrue(runCatching { remote.publish(draft, owner) }.isFailure)
        }
    }

    @Test fun verifiesPublishedGeometryBeforeScoreSubmission() = runBlocking {
        scenario { _, remote, api, _ ->
            api.response = dto(draft.edit("Local shape", GridType.SQUARE, BoardFactory.square(4).cells))
            assertTrue(runCatching { remote.submit(draft, 128, owner) }.isFailure)
            assertEquals(0, api.submissions)
            api.response = dto(status = "HIDDEN")
            assertTrue(runCatching { remote.submit(draft, 128, owner) }.isFailure)
            assertEquals(0, api.submissions)
            api.response = dto()
            assertEquals(128L, remote.submit(draft, 128, owner).currentPlayerEntry?.bestScore)
            assertEquals(1, api.submissions)
        }
    }
}
