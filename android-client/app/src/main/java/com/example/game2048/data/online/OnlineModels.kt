package com.example.game2048.data.online

import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import com.example.game2048.domain.board.BoardStatus
import com.example.game2048.domain.board.CustomBoard
import com.example.game2048.domain.board.PlayableBoard
import com.example.game2048.domain.board.StandardBoard
import java.time.Instant
import java.util.UUID

class RemoteBoard(val board: CustomBoard, val ownerId: UUID, val ownerNickname: String)
class CatalogPage(val items: List<RemoteBoard>, val page: Int, val totalPages: Int, val totalElements: Long)
class CachedBoard(val remote: RemoteBoard, val owned: Boolean, val downloaded: Boolean)
data class RankingEntry(val position: Long, val playerId: UUID, val nickname: String,
                        val bestScore: Long, val achievedAt: Instant)
data class Ranking(val boardId: String, val topEntries: List<RankingEntry>,
                   val currentPlayerEntry: RankingEntry?, val totalPlayers: Long)

internal fun canonicalUuid(value: String?): UUID = UUID.fromString(requireNotNull(value)).also {
    require(it.toString() == value)
}

internal fun boardCells(dto: BoardDto): Set<CellPosition> {
    val count = requireNotNull(dto.cellCount)
    val cells = requireNotNull(dto.cells)
    require(count in 7..81 && cells.size == count)
    val positions = cells.map { cell ->
        val actual = requireNotNull(cell)
        CellPosition(requireNotNull(actual.x), requireNotNull(actual.y))
    }.toSet()
    require(positions.size == count)
    return positions
}

internal fun BoardDto.toRemoteBoard(): RemoteBoard {
    require(boardType == "CUSTOM")
    val boardId = canonicalUuid(id).toString()
    val title = requireNotNull(name)
    require(title.isNotBlank() && title.length <= 50 && title.none { it.isISOControl() })
    val grid = GridType.valueOf(requireNotNull(gridType))
    val boardStatus = BoardStatus.valueOf(requireNotNull(status))
    require(boardStatus != BoardStatus.DRAFT)
    val owner = canonicalUuid(ownerId)
    val nickname = requireNotNull(ownerNickname)
    require(nickname.isNotBlank() && nickname.length <= 50 && nickname.none { it.isISOControl() })
    return RemoteBoard(CustomBoard.restore(boardId, title, grid, boardCells(this), boardStatus), owner, nickname)
}

internal fun BoardDto.toStandardBoard(): StandardBoard {
    require(boardType == "STANDARD" && status == "PUBLISHED" && ownerId == null)
    val board = requireNotNull(StandardBoard.findById(requireNotNull(id)))
    require(board.gridType.name == gridType && board.definition.cells == boardCells(this))
    return board
}

internal fun BoardPageDto.toCatalogPage(expectedPage: Int, expectedSize: Int): CatalogPage {
    val actualPage = requireNotNull(page)
    val pages = requireNotNull(totalPages)
    val total = requireNotNull(totalElements)
    val boards = requireNotNull(items).map { requireNotNull(it).toRemoteBoard() }
    require(actualPage == expectedPage && size == expectedSize && pages >= 0 && total >= 0)
    require(boards.size <= expectedSize && boards.map { it.board.id }.distinct().size == boards.size)
    require(boards.all { it.board.status == BoardStatus.PUBLISHED })
    return CatalogPage(boards, actualPage, pages, total)
}

internal fun sameGeometry(first: PlayableBoard, second: PlayableBoard): Boolean =
    first.id == second.id && first.gridType == second.gridType && first.definition.cells == second.definition.cells

internal fun sameDraft(draft: CustomBoard, remote: CustomBoard): Boolean =
    sameGeometry(draft, remote) && draft.title == remote.title

internal fun CustomBoard.toPublishDto(): PublishBoardDto {
    require(status == BoardStatus.DRAFT && canonicalUuid(id).toString() == id)
    require(title.none { it.isISOControl() })
    return PublishBoardDto(id, title, gridType.name, definition.cells
        .sortedWith(compareBy<CellPosition> { it.x() }.thenBy { it.y() })
        .map { CellDto(it.x(), it.y()) })
}

private fun LeaderboardEntryDto.toEntry(): RankingEntry {
    val rank = requireNotNull(position)
    val score = requireNotNull(bestScore)
    val name = requireNotNull(nickname)
    require(rank > 0 && score >= 0 && name.isNotBlank() && name.length <= 50 && name.none { it.isISOControl() })
    return RankingEntry(rank, canonicalUuid(playerId), name, score, Instant.parse(requireNotNull(achievedAt)))
}

internal fun LeaderboardDto.toRanking(id: String, viewer: UUID?): Ranking {
    require(boardId == id)
    val total = requireNotNull(totalPlayers)
    val entries = requireNotNull(topEntries).map { requireNotNull(it).toEntry() }
    require(total >= 0 && entries.size.toLong() == minOf(total, 10L))
    require(entries.map { it.position } == (1L..entries.size.toLong()).toList())
    require(entries.map { it.playerId }.distinct().size == entries.size)
    require(entries.zipWithNext().all { (a, b) -> a.bestScore >= b.bestScore })
    val current = currentPlayerEntry?.toEntry()
    require(current == null || (viewer == current.playerId && current.position <= total))
    val inTop = entries.firstOrNull { it.playerId == viewer }
    require(inTop == null || current == inTop)
    require(current == null || current.position > entries.size || entries[current.position.toInt() - 1] == current)
    return Ranking(id, entries, current, total)
}
