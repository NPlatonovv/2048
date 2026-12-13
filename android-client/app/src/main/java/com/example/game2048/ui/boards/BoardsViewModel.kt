package com.example.game2048.ui.boards

import androidx.lifecycle.ViewModel
import com.example.game2048.data.auth.SessionManager
import com.example.game2048.data.auth.SessionState
import com.example.game2048.data.online.CachedBoard
import com.example.game2048.data.online.OnlineRepository
import com.example.game2048.data.online.RemoteBoard
import com.example.game2048.data.online.onlineError
import com.example.game2048.domain.board.BoardStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.flowOf
import androidx.lifecycle.viewModelScope
import com.example.game2048.data.board.InMemoryBoardRepository
import com.example.game2048.domain.board.BoardRepository
import com.example.game2048.domain.board.CustomBoard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BoardDeletionState(
    val pendingBoard: CustomBoard? = null,
    val isDeleting: Boolean = false,
    val errorMessage: String? = null
)

class BoardsViewModel(
    internal val repository: BoardRepository =
        InMemoryBoardRepository(),
    private val online: OnlineRepository? = null,
    private val sessions: SessionManager? = null
) : ViewModel() {

    private val selectedTab = MutableStateFlow(
        BoardsTab.MY_BOARDS
    )

    private val _deletionState = MutableStateFlow(
        BoardDeletionState()
    )

    val deletionState: StateFlow<BoardDeletionState> =
        _deletionState.asStateFlow()

    private data class NetworkState(
        val catalog: List<RemoteBoard> = emptyList(),
        val search: String = "",
        val nextPage: Int = 0,
        val hasMore: Boolean = false,
        val loaded: Boolean = false,
        val myBusy: Boolean = false,
        val browseBusy: Boolean = false,
        val actionBusy: Boolean = false,
        val message: String? = null
    )

    private val network = MutableStateFlow(NetworkState())
    private var myJob: Job? = null
    private var myGeneration = 0L

    val uiState: StateFlow<BoardsUiState> = combine(
        selectedTab,
        repository.boards,
        online?.cachedBoards ?: flowOf(emptyList<CachedBoard>()),
        sessions?.state ?: flowOf<SessionState>(SessionState.SignedOut()),
        network
    ) { tab, drafts, cached, session, net ->
        val playerId = (session as? SessionState.SignedIn)?.session?.playerId
        val owned = cached.filter { it.owned && it.remote.ownerId == playerId }
            .map { it.remote.board }
        val downloaded = cached.filter { it.downloaded }.map { it.remote.board }
        BoardsUiState(
            selectedTab = tab,
            myBoards = (drafts + owned).distinctBy { it.id },
            browseBoards = net.catalog.map { it.board },
            downloadedBoards = downloaded,
            catalogOwners = net.catalog.associate { it.board.id to it.ownerNickname },
            onlineAvailable = online != null,
            canManageOnline = playerId != null && online != null,
            myBusy = net.myBusy,
            browseBusy = net.browseBusy,
            actionBusy = net.actionBusy,
            onlineMessage = net.message,
            search = net.search,
            hasMore = net.hasMore,
            catalogLoaded = net.loaded
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, BoardsUiState())

    fun selectTab(tab: BoardsTab) {
        selectedTab.value = tab
        if (tab == BoardsTab.BROWSE_BOARDS && !network.value.loaded && !network.value.browseBusy && !network.value.actionBusy) {
            searchBoards(network.value.search)
        }
    }

    fun refreshMyBoards() {
        val remote = online ?: return
        val request = ++myGeneration
        myJob?.cancel()
        val player = sessions?.currentSession()?.playerId
        if (player == null) {
            network.update { it.copy(myBusy = false) }
            return
        }
        network.update { it.copy(myBusy = true, message = null) }
        myJob = viewModelScope.launch {
            try {
                remote.syncMine(player)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (request == myGeneration) network.update { it.copy(message = onlineError(e)) }
            } finally {
                if (request == myGeneration) network.update { it.copy(myBusy = false) }
            }
        }
    }

    fun searchBoards(search: String) {
        val remote = online ?: return
        val query = search.trim()
        if (query.length > 50 || query.any { it.isISOControl() }) {
            network.update { it.copy(message = "Search must be at most 50 characters.") }
            return
        }
        if (network.value.browseBusy || network.value.actionBusy) return
        network.update { it.copy(catalog = emptyList(), search = query, nextPage = 0,
            hasMore = false, loaded = false, message = null) }
        loadCatalog(remote, query, 0)
    }

    fun loadMore() {
        val remote = online ?: return
        val current = network.value
        if (!current.browseBusy && !current.actionBusy && current.hasMore) loadCatalog(remote, current.search, current.nextPage)
    }

    private fun loadCatalog(remote: OnlineRepository, query: String, page: Int) {
        network.update { it.copy(browseBusy = true, message = null) }
        viewModelScope.launch {
            try {
                val result = remote.browse(query, page)
                network.update {
                    it.copy(catalog = ((if (page == 0) emptyList() else it.catalog) + result.items)
                        .distinctBy { board -> board.board.id }, nextPage = page + 1,
                        hasMore = page + 1 < result.totalPages, loaded = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                network.update { it.copy(message = onlineError(e)) }
            } finally {
                network.update { it.copy(browseBusy = false) }
            }
        }
    }

    fun publish(board: CustomBoard) {
        val remote = online ?: return
        val player = sessions?.currentSession()?.playerId ?: return
        performAction {
            val result = remote.publish(board, player)
            network.update { state -> state.copy(catalog = state.catalog.filterNot { it.board.id == board.id }, loaded = false) }
            if (result.board.status == BoardStatus.HIDDEN) "Board already published but hidden. Use Publish again."
            else "Board published."
        }
    }

    fun hide(board: CustomBoard) {
        val remote = online ?: return
        val player = sessions?.currentSession()?.playerId ?: return
        performAction {
            remote.hide(board, player)
            network.update { state -> state.copy(catalog = state.catalog.filterNot { it.board.id == board.id }, loaded = false) }
            "Board hidden."
        }
    }

    fun download(board: CustomBoard) {
        val remote = online ?: return
        performAction {
            remote.download(board.id)
            "Board downloaded. You can play offline."
        }
    }

    fun removeDownload(board: CustomBoard) {
        val remote = online ?: return
        performAction {
            remote.removeDownload(board.id)
            "Download removed. Saved games and records are kept."
        }
    }

    private fun performAction(action: suspend () -> String) {
        if (network.value.actionBusy || network.value.myBusy || network.value.browseBusy) return
        network.update { it.copy(actionBusy = true, message = null) }
        viewModelScope.launch {
            try {
                val message = action()
                network.update { it.copy(message = message) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                network.update { it.copy(message = onlineError(e)) }
            } finally {
                network.update { it.copy(actionBusy = false) }
            }
        }
    }

    fun dismissOnlineMessage() = network.update { it.copy(message = null) }

    fun requestDelete(board: CustomBoard) {
        if (network.value.actionBusy) return
        _deletionState.update { state ->
            if (
                state.isDeleting ||
                state.pendingBoard != null ||
                !board.isEditable
            ) {
                state
            } else {
                BoardDeletionState(
                    pendingBoard = board
                )
            }
        }
    }

    fun cancelDelete() {
        _deletionState.update { state ->
            if (state.isDeleting) {
                state
            } else {
                BoardDeletionState()
            }
        }
    }

    fun confirmDelete() {
        val state = _deletionState.value

        val board = state.pendingBoard ?: return

        if (state.isDeleting) {
            return
        }

        _deletionState.value = state.copy(
            isDeleting = true,
            errorMessage = null
        )

        viewModelScope.launch {
            try {
                val deleted = repository.deleteDraft(
                    board.id
                )

                _deletionState.value = if (deleted) {
                    BoardDeletionState()
                } else {
                    BoardDeletionState(
                        errorMessage =
                            "Board could not be deleted."
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                _deletionState.value =
                    BoardDeletionState(
                        errorMessage =
                            "Unable to delete board. Please try again."
                    )
            }
        }
    }

    fun dismissDeletionError() {
        _deletionState.update {
            it.copy(errorMessage = null)
        }
    }
}