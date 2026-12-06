package com.example.game2048.domain.board

import com.example.game2048.core.BoardDefinition
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GridType
import java.util.UUID

class CustomBoard private constructor(
    override val id: String,
    override val title: String,
    override val definition: BoardDefinition,
    val status: BoardStatus
) : PlayableBoard {

    val isEditable: Boolean
        get() = status == BoardStatus.DRAFT

    fun edit(
        name: String,
        gridType: GridType,
        cells: Set<CellPosition>
    ): CustomBoard {

        check(isEditable) {
            "Only draft boards can be edited"
        }

        return createValidated(
            id = id,
            name = name,
            gridType = gridType,
            cells = cells,
            status = status
        )
    }

    companion object {

        fun createDraft(
            name: String,
            gridType: GridType,
            cells: Set<CellPosition>
        ): CustomBoard {

            return createValidated(
                id = UUID.randomUUID().toString(),
                name = name,
                gridType = gridType,
                cells = cells,
                status = BoardStatus.DRAFT
            )
        }

        fun restore(
            id: String,
            name: String,
            gridType: GridType,
            cells: Set<CellPosition>,
            status: BoardStatus
        ): CustomBoard {

            require(id.isNotBlank()) {
                "Board identifier cannot be blank"
            }

            return createValidated(
                id = id,
                name = name,
                gridType = gridType,
                cells = cells,
                status = status
            )
        }

        private fun createValidated(
            id: String,
            name: String,
            gridType: GridType,
            cells: Set<CellPosition>,
            status: BoardStatus
        ): CustomBoard {

            val cellSnapshot = cells.toSet()

            val validation =
                CustomBoardValidator.validate(
                    name = name,
                    gridType = gridType,
                    cells = cellSnapshot
                )

            require(validation.isValid) {
                "Invalid custom board: ${validation.errors}"
            }

            return CustomBoard(
                id = id,
                title = name.trim(),
                definition = BoardDefinition(
                    gridType,
                    cellSnapshot
                ),
                status = status
            )
        }
    }
}