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
        MutableStateFlow<List<CustomBoard>>(
            emptyList()
        )

    override val boards = _boards.asStateFlow()

    override suspend fun findById(
        id: String
    ): CustomBoard? = mutex.withLock {

        _boards.value.firstOrNull {
            it.id == id
        }
    }

    override suspend fun createDraft(
        board: CustomBoard
    ) {
        require(board.status == BoardStatus.DRAFT)

        mutex.withLock {
            check(
                _boards.value.none {
                    it.id == board.id
                }
            ) {
                "Board already exists"
            }

            _boards.value = _boards.value + board
        }
    }

    override suspend fun updateDraft(
        board: CustomBoard
    ): Boolean = mutex.withLock {

        require(board.status == BoardStatus.DRAFT)

        val existing = _boards.value.firstOrNull {
            it.id == board.id
        }

        if (existing == null || !existing.isEditable) {
            return@withLock false
        }

        _boards.value = _boards.value.map {
            if (it.id == board.id) {
                board
            } else {
                it
            }
        }

        true
    }

    override suspend fun saveDraft(
        board: CustomBoard
    ) {
        require(board.status == BoardStatus.DRAFT)

        mutex.withLock {
            val existing = _boards.value.firstOrNull {
                it.id == board.id
            }

            check(
                existing == null ||
                        existing.isEditable
            )

            _boards.value = if (existing == null) {
                _boards.value + board
            } else {
                _boards.value.map {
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

        val existing = _boards.value.firstOrNull {
            it.id == id
        }

        if (existing == null || !existing.isEditable) {
            return@withLock false
        }

        _boards.value = _boards.value.filter {
            it.id != id
        }

        true
    }
}