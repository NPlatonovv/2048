package com.example.game2048.data.local.serialization

import com.example.game2048.core.BoardDefinition
import com.example.game2048.core.GridType
import com.example.game2048.domain.board.BoardSnapshot
import com.example.game2048.domain.board.CustomBoardValidator
import org.json.JSONArray
import org.json.JSONObject

object BoardSnapshotJsonCodec {

    private const val FORMAT_VERSION = 1

    fun encode(
        board: BoardSnapshot
    ): String {

        val json = JSONObject()

        json.put(
            "version",
            FORMAT_VERSION
        )

        json.put(
            "id",
            board.id
        )

        json.put(
            "title",
            board.title
        )

        json.put(
            "gridType",
            board.gridType.name
        )

        json.put(
            "cells",
            JSONArray(
                CellPositionJsonCodec.encode(
                    board.definition.cells
                )
            )
        )

        return json.toString()
    }

    fun decode(
        json: String
    ): BoardSnapshot {

        val objectData = JSONObject(json)

        require(
            objectData.get("version") == FORMAT_VERSION
        ) {
            "Unsupported board snapshot format"
        }

        val id = readString(
            objectData,
            "id"
        )

        val title = readString(
            objectData,
            "title"
        )

        val gridType = GridType.valueOf(
            readString(
                objectData,
                "gridType"
            )
        )

        val cells = CellPositionJsonCodec.decode(
            objectData.getJSONArray("cells")
                .toString()
        )

        require(
            CustomBoardValidator.isValidCellCount(gridType, cells.size)
        ) {
            "Invalid board cell count"
        }

        require(CustomBoardValidator.hasValidCellPositions(gridType, cells)) {
            "Invalid board cell positions"
        }

        return BoardSnapshot(
            id = id,
            title = title,
            definition = BoardDefinition(
                gridType,
                cells
            )
        )
    }

    private fun readString(
        json: JSONObject,
        key: String
    ): String {

        val value = json.get(key)

        require(value is String) {
            "$key must be a string"
        }

        return value
    }
}