package com.example.game2048.data.online

import com.example.game2048.core.BoardFactory
import com.example.game2048.core.GridType
import com.example.game2048.domain.board.BoardStatus
import com.example.game2048.domain.board.CustomBoard
import com.example.game2048.domain.board.StandardBoard
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class OnlineModelsTest {
    private val id = "550e8400-e29b-41d4-a716-446655440000"
    private val owner = UUID.fromString("550e8400-e29b-41d4-a716-446655440001")
    private val cells = BoardFactory.square(3).cells.map { CellDto(it.x(), it.y()) }
    private val dto = BoardDto(id, "Community", "SQUARE", "CUSTOM", "PUBLISHED",
        owner.toString(), "Owner", cells.size, cells)

    @Test fun mapsCustomGeometryAndOwner() {
        val remote = dto.toRemoteBoard()
        assertEquals(id, remote.board.id)
        assertEquals(owner, remote.ownerId)
        assertEquals(BoardStatus.PUBLISHED, remote.board.status)
        assertEquals(BoardFactory.square(3).cells, remote.board.definition.cells)
    }

    @Test fun rejectsDuplicateAndMissingCells() {
        assertThrows(IllegalArgumentException::class.java) {
            dto.copy(cells = cells.dropLast(1) + cells.first()).toRemoteBoard()
        }
        assertThrows(IllegalArgumentException::class.java) {
            dto.copy(cells = cells.dropLast(1) + CellDto(null, 0)).toRemoteBoard()
        }
    }

    @Test fun rejectsInvalidCoordinatesAndOwner() {
        assertThrows(IllegalArgumentException::class.java) {
            dto.copy(cells = cells.dropLast(1) + CellDto(99, 99)).toRemoteBoard()
        }
        assertThrows(IllegalArgumentException::class.java) {
            dto.copy(ownerId = null).toRemoteBoard()
        }
    }

    @Test fun verifiesStandardGeometry() {
        val standard = BoardDto("square-3", "3 × 3", "SQUARE", "STANDARD", "PUBLISHED", null, null, 9, cells)
        assertEquals(StandardBoard.SQUARE_3, standard.toStandardBoard())
        assertThrows(IllegalArgumentException::class.java) { standard.copy(id = "square-4").toStandardBoard() }
    }

    @Test fun validatesCatalogPaginationAndPublishedStatus() {
        val page = BoardPageDto(listOf(dto), 0, 20, 1, 1)
        assertEquals(1, page.toCatalogPage(0, 20).items.size)
        assertThrows(IllegalArgumentException::class.java) { page.toCatalogPage(1, 20) }
        assertThrows(IllegalArgumentException::class.java) {
            page.copy(items = listOf(dto.copy(status = "HIDDEN"))).toCatalogPage(0, 20)
        }
    }

    @Test fun publishUsesStableIdAndDeterministicCoordinates() {
        val draft = CustomBoard.restore(id, "Community", GridType.SQUARE, BoardFactory.square(3).cells, BoardStatus.DRAFT)
        val request = draft.toPublishDto()
        assertEquals(id, request.id)
        assertEquals("Community", request.name)
        assertEquals(cells.toSet(), request.cells.toSet())
        assertTrue(sameDraft(draft, dto.toRemoteBoard().board))
        assertFalse(sameGeometry(draft, StandardBoard.SQUARE_3))
    }

    @Test fun mapsEmptyGuestRanking() {
        val rank = LeaderboardDto(id, emptyList(), null, 0).toRanking(id, null)
        assertEquals(0L, rank.totalPlayers)
        assertNull(rank.currentPlayerEntry)
        assertTrue(rank.topEntries.isEmpty())
    }

    @Test fun mapsPersonalRankOutsideTopTen() {
        val rows = (1..10).map { i -> LeaderboardEntryDto(i.toLong(), UUID(0, i.toLong()).toString(),
            "Player $i", 1000L - i, "2026-01-01T00:00:00Z") }
        val personal = LeaderboardEntryDto(11, owner.toString(), "Owner", 10, "2026-01-01T00:00:00Z")
        val rank = LeaderboardDto(id, rows, personal, 11).toRanking(id, owner)
        assertEquals(10, rank.topEntries.size)
        assertEquals(11L, rank.currentPlayerEntry?.position)
    }

    @Test fun rejectsRankingForAnotherBoardOrViewer() {
        val entry = LeaderboardEntryDto(1, owner.toString(), "Owner", 10, "2026-01-01T00:00:00Z")
        val response = LeaderboardDto(id, listOf(entry), entry, 1)
        assertEquals(owner, response.toRanking(id, owner).currentPlayerEntry?.playerId)
        assertThrows(IllegalArgumentException::class.java) { response.toRanking("square-4", owner) }
        assertThrows(IllegalArgumentException::class.java) { response.toRanking(id, UUID.randomUUID()) }
        assertThrows(IllegalArgumentException::class.java) { response.toRanking(id, null) }
    }
}
