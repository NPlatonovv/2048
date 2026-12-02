package com.example.game2048.data.board

import com.example.game2048.domain.board.BoardRepository
import com.example.game2048.domain.board.BoardStatus
import com.example.game2048.domain.board.CustomBoard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class InMemoryBoardRepository : BoardRepository {

    private val mutex = Mutex()

    private val _boards =
        MutableStateFlow<List<CustomBoard>>(emptyList())

    override val boards = _boards.asStateFlow()

    override suspend fun findById(
        id: String
    ): CustomBoard? = mutex.withLock {

        _boards.value.firstOrNull {
            it.id == id
        }
    }

    override suspend fun saveDraft(
        board: CustomBoard
    ) {
        require(board.status == BoardStatus.DRAFT) {
            "Only draft boards can be saved"
        }

        mutex.withLock {
            val currentBoards = _boards.value

            val existingBoard = currentBoards.firstOrNull {
                it.id == board.id
            }

            check(
                existingBoard == null ||
                        existingBoard.status == BoardStatus.DRAFT
            ) {
                "Published or hidden boards cannot be edited"
            }

            _boards.value = if (existingBoard == null) {
                currentBoards + board
            } else {
                currentBoards.map {
                    if (it.id == board.id) {
                        board
                    } else {
                        it
                    }
                }
            }
        }
    }

    override suspend fun deleteDraft(
        id: String
    ): Boolean = mutex.withLock {

        val board = _boards.value.firstOrNull {
            it.id == id
        } ?: return@withLock false

        if (board.status != BoardStatus.DRAFT) {
            return@withLock false
        }

        _boards.value = _boards.value.filterNot {
            it.id == id
        }

        true
    }
}