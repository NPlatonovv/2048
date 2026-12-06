package com.example.game2048.data.board

import androidx.room.withTransaction
import com.example.game2048.data.local.GameDatabase
import com.example.game2048.data.local.mapper.CustomBoardMapper
import com.example.game2048.data.local.serialization.CellPositionJsonCodec
import com.example.game2048.domain.board.BoardRepository
import com.example.game2048.domain.board.BoardStatus
import com.example.game2048.domain.board.CustomBoard
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomBoardRepository(
    private val database: GameDatabase,
    private val clock: () -> Long = {
        System.currentTimeMillis()
    }
) : BoardRepository {

    private val dao = database.customBoardDao()

    override val boards: Flow<List<CustomBoard>> =
        dao.observeAll().map { entities ->

            entities.map { entity ->
                CustomBoardMapper.toDomain(entity)
            }
        }

    override suspend fun findById(
        id: String
    ): CustomBoard? {

        return dao.findById(id)?.let { entity ->
            CustomBoardMapper.toDomain(entity)
        }
    }

    override suspend fun createDraft(
        board: CustomBoard
    ) {
        require(board.status == BoardStatus.DRAFT) {
            "Only draft boards can be created"
        }

        val now = clock()

        val entity = CustomBoardMapper.toEntity(
            board = board,
            createdAt = now,
            updatedAt = now
        )

        dao.insert(entity)
    }

    override suspend fun updateDraft(
        board: CustomBoard
    ): Boolean {

        require(board.status == BoardStatus.DRAFT) {
            "Only draft boards can be updated"
        }

        val updatedRows = dao.updateDraft(
            id = board.id,
            title = board.title,
            gridType = board.gridType.name,
            cellsJson = CellPositionJsonCodec.encode(
                board.definition.cells
            ),
            updatedAt = clock()
        )

        return updatedRows == 1
    }

    override suspend fun deleteDraft(
        id: String
    ): Boolean {

        return dao.deleteDraft(id) == 1
    }

    override suspend fun saveDraft(
        board: CustomBoard
    ) {
        require(board.status == BoardStatus.DRAFT)

        database.withTransaction {

            val existing = dao.findById(board.id)

            if (existing == null) {
                createDraft(board)
            } else {
                check(updateDraft(board)) {
                    "Board could not be updated"
                }
            }
        }
    }
}