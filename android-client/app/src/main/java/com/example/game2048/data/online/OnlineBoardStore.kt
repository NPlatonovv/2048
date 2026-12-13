package com.example.game2048.data.online

import androidx.room.withTransaction
import com.example.game2048.data.local.GameDatabase
import com.example.game2048.data.local.entity.OnlineBoardEntity
import com.example.game2048.data.local.mapper.CustomBoardMapper
import com.example.game2048.data.local.serialization.BoardSnapshotJsonCodec
import com.example.game2048.domain.board.BoardSnapshot
import com.example.game2048.domain.board.BoardStatus
import com.example.game2048.domain.board.CustomBoard
import kotlinx.coroutines.flow.map
import java.util.UUID

internal class OnlineBoardStore(private val db: GameDatabase) {
    private val dao = db.onlineBoardDao()
    val boards = dao.observeAll().map { rows -> rows.mapNotNull { row ->
        runCatching { row.toCachedBoard() }.getOrNull()
    } }

    suspend fun synchronize(owner: UUID, boards: List<RemoteBoard>) = db.withTransaction {
        require(boards.all { it.ownerId == owner } && boards.map { it.board.id }.distinct().size == boards.size)
        val ids = boards.map { it.board.id }.toSet()
        for (row in dao.ownedBy(owner.toString())) {
            if (row.id !in ids) {
                if (row.downloaded) dao.upsert(row.copy(owned = false)) else dao.delete(row.id)
            }
        }
        for (board in boards) saveOwnedLocked(board)
    }

    suspend fun saveOwned(board: RemoteBoard) = db.withTransaction { saveOwnedLocked(board) }

    private suspend fun saveOwnedLocked(remote: RemoteBoard) {
        val previous = dao.find(remote.board.id)
        require(previous == null || previous.ownerId == remote.ownerId.toString())
        dao.upsert(remote.toEntity(true, previous?.downloaded == true))
        val drafts = db.customBoardDao()
        val draft = drafts.findById(remote.board.id)?.let(CustomBoardMapper::toDomain)
        if (draft != null && draft.isEditable && sameDraft(draft, remote.board)) drafts.deleteDraft(draft.id)
    }

    suspend fun saveDownload(remote: RemoteBoard) = db.withTransaction {
        require(remote.board.status == BoardStatus.PUBLISHED)
        val previous = dao.find(remote.board.id)
        require(previous == null || previous.ownerId == remote.ownerId.toString())
        dao.upsert(remote.toEntity(previous?.owned == true, true))
    }

    suspend fun removeDownload(id: String) = db.withTransaction {
        val row = dao.find(id) ?: return@withTransaction
        if (row.owned) dao.upsert(row.copy(downloaded = false)) else dao.delete(id)
    }
}

internal fun RemoteBoard.toEntity(owned: Boolean, downloaded: Boolean) = OnlineBoardEntity(
    id = board.id, ownerId = ownerId.toString(), ownerNickname = ownerNickname,
    snapshotJson = BoardSnapshotJsonCodec.encode(BoardSnapshot.from(board)),
    status = board.status.name, owned = owned, downloaded = downloaded
)

internal fun OnlineBoardEntity.toCachedBoard(): CachedBoard {
    val snapshot = BoardSnapshotJsonCodec.decode(snapshotJson)
    require(snapshot.id == id)
    val boardStatus = BoardStatus.valueOf(status)
    require(boardStatus != BoardStatus.DRAFT)
    val custom = CustomBoard.restore(id, snapshot.title, snapshot.gridType, snapshot.definition.cells, boardStatus)
    return CachedBoard(RemoteBoard(custom, canonicalUuid(ownerId), ownerNickname), owned, downloaded)
}
