package com.example.game2048.data.online

import com.example.game2048.data.auth.AuthRepository
import com.example.game2048.core.ReplayTrace
import com.example.game2048.data.auth.SessionManager
import com.example.game2048.data.local.GameDatabase
import com.example.game2048.domain.board.BoardStatus
import com.example.game2048.domain.board.CustomBoard
import com.example.game2048.domain.board.PlayableBoard
import com.example.game2048.domain.board.StandardBoard
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

class OnlineRepository internal constructor(
    private val store: OnlineBoardStore,
    private val sessions: SessionManager,
    private val publicApiProvider: () -> OnlineApi,
    private val privateApiProvider: () -> OnlineApi
) {
    private val writes = Mutex()
    val cachedBoards = store.boards

    private fun requirePlayer(player: UUID) {
        if (sessions.currentSession()?.playerId != player) throw IOException("Account changed or sign-in required")
    }

    suspend fun standardBoards(): List<StandardBoard> {
        val boards = publicApiProvider().standard().map { it.toStandardBoard() }
        require(boards.toSet() == StandardBoard.entries.toSet() && boards.size == StandardBoard.entries.size)
        return boards
    }

    suspend fun browse(search: String, page: Int): CatalogPage {
        val query = search.trim()
        require(query.length <= 50 && query.none { it.isISOControl() } && page >= 0)
        return publicApiProvider().browse(query, page, PAGE_SIZE).toCatalogPage(page, PAGE_SIZE)
    }

    suspend fun syncMine(player: UUID) = writes.withLock {
        requirePlayer(player)
        val boards = privateApiProvider().mine(player).map { it.toRemoteBoard() }
        requirePlayer(player)
        store.synchronize(player, boards)
    }

    suspend fun publish(board: CustomBoard, player: UUID): RemoteBoard = writes.withLock {
        requirePlayer(player)
        val response = if (board.status == BoardStatus.DRAFT) {
            privateApiProvider().publish(board.toPublishDto(), player)
        } else {
            require(board.status == BoardStatus.HIDDEN)
            privateApiProvider().republish(board.id, player)
        }.toRemoteBoard()
        require(response.ownerId == player && sameDraft(board, response.board))
        // A replay of the initial publish may return HIDDEN; the server remains authoritative.
        if (board.status == BoardStatus.HIDDEN) require(response.board.status == BoardStatus.PUBLISHED)
        store.saveOwned(response)
        response
    }

    suspend fun hide(board: CustomBoard, player: UUID): RemoteBoard = writes.withLock {
        requirePlayer(player)
        require(board.status == BoardStatus.PUBLISHED)
        val response = privateApiProvider().hide(board.id, player).toRemoteBoard()
        require(response.ownerId == player && sameDraft(board, response.board) && response.board.status == BoardStatus.HIDDEN)
        store.saveOwned(response)
        response
    }

    suspend fun download(id: String): RemoteBoard = writes.withLock {
        canonicalUuid(id)
        val remote = publicApiProvider().board(id).toRemoteBoard()
        require(remote.board.id == id && remote.board.status == BoardStatus.PUBLISHED)
        store.saveDownload(remote)
        remote
    }

    suspend fun removeDownload(id: String) = writes.withLock { store.removeDownload(id) }

    suspend fun ranking(id: String, viewer: UUID?): Ranking {
        if (viewer != null) requirePlayer(viewer)
        val api = if (viewer == null) publicApiProvider() else privateApiProvider()
        val ranking = api.leaderboard(id, viewer).toRanking(id, viewer)
        if (viewer != null) requirePlayer(viewer)
        return ranking
    }

    suspend fun submit(board: PlayableBoard, score: Long, player: UUID, replay: ReplayTrace? = null): Ranking {
        require(score >= 0)
        requirePlayer(player)
        val api = privateApiProvider()
        val dto = api.board(board.id, player)
        val remote: PlayableBoard = if (StandardBoard.findById(board.id) != null) dto.toStandardBoard()
            else dto.toRemoteBoard().board.also { require(it.status == BoardStatus.PUBLISHED) }
        require(sameGeometry(board, remote)) { "Board geometry has changed" }
        requirePlayer(player)
        return api.submit(board.id, ScoreDto(score, replay?.let { ScoreProofDto(it.version(), it.seed().toString(), it.actions()) }), player).toRanking(board.id, player)
            .also { requirePlayer(player) }
    }

    companion object {
        const val PAGE_SIZE = 20

        internal fun create(database: GameDatabase, sessions: SessionManager,
                            authenticated: () -> OkHttpClient): OnlineRepository {
            val publicApi by lazy {
                val client = OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(20, TimeUnit.SECONDS).callTimeout(30, TimeUnit.SECONDS)
                    .followRedirects(false).followSslRedirects(false).build()
                createApi(client)
            }
            val privateApi by lazy { createApi(authenticated()) }
            return OnlineRepository(OnlineBoardStore(database), sessions, { publicApi }, { privateApi })
        }

        private fun createApi(client: OkHttpClient): OnlineApi = Retrofit.Builder()
            .baseUrl(AuthRepository.validatedBaseUrl()).client(client)
            .addConverterFactory(GsonConverterFactory.create()).build().create(OnlineApi::class.java)
    }
}

internal fun onlineError(error: Exception): String = when (error) {
    is HttpException -> when (error.code()) {
        400 -> "Request rejected. Check board data."
        401 -> "Sign in again to continue."
        403 -> "You do not have permission for this action."
        404 -> "Board is no longer available."
        409 -> "Board state has changed. Refresh and try again."
        429 -> "Too many requests. Try again later."
        in 500..599 -> "Server unavailable. Try again later."
        else -> "Request failed (HTTP ${error.code()})."
    }
    is IOException -> "Unable to connect or authorize. Check your connection and account."
    else -> "Unable to complete operation. Check the data and try again."
}
