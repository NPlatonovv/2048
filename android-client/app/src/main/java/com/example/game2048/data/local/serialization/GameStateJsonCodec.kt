package com.example.game2048.data.local.serialization

import com.example.game2048.core.BoardDefinition
import com.example.game2048.core.CellPosition
import com.example.game2048.core.GameState
import com.example.game2048.core.GameStatus
import org.json.JSONArray
import org.json.JSONObject

object GameStateJsonCodec {

    private const val FORMAT_VERSION = 1

    fun encode(
        state: GameState
    ): String {

        val json = JSONObject()

        json.put(
            "version",
            FORMAT_VERSION
        )

        json.put(
            "score",
            state.score
        )

        json.put(
            "victoryAchieved",
            state.isVictoryAchieved
        )

        json.put(
            "status",
            state.status.name
        )

        val tiles = JSONArray()

        val sortedTiles =
            state.tiles.entries.sortedWith(
                compareBy<Map.Entry<CellPosition, Long>> {
                    it.key.x()
                }.thenBy {
                    it.key.y()
                }
            )

        for ((position, value) in sortedTiles) {

            val tile = JSONObject()

            tile.put(
                "x",
                position.x()
            )

            tile.put(
                "y",
                position.y()
            )

            tile.put(
                "value",
                value
            )

            tiles.put(tile)
        }

        json.put(
            "tiles",
            tiles
        )

        return json.toString()
    }

    fun decode(
        json: String,
        board: BoardDefinition
    ): GameState {

        val objectData = JSONObject(json)

        require(
            readLong(objectData, "version") ==
                    FORMAT_VERSION.toLong()
        ) {
            "Unsupported game state format"
        }

        val score = readLong(
            objectData,
            "score"
        )

        val victoryAchieved =
            objectData.get("victoryAchieved")

        require(victoryAchieved is Boolean) {
            "victoryAchieved must be a boolean"
        }

        val statusValue =
            objectData.get("status")

        require(statusValue is String) {
            "status must be a string"
        }

        val status = GameStatus.valueOf(
            statusValue
        )

        val tilesJson =
            objectData.getJSONArray("tiles")

        val tiles =
            mutableMapOf<CellPosition, Long>()

        for (index in 0 until tilesJson.length()) {

            val item = tilesJson.getJSONObject(
                index
            )

            val position = CellPosition(
                readInt(item, "x"),
                readInt(item, "y")
            )

            val value = readLong(
                item,
                "value"
            )

            require(position !in tiles) {
                "Duplicate tile position: $position"
            }

            tiles[position] = value
        }

        return GameState(
            board,
            tiles,
            score,
            victoryAchieved,
            status
        )
    }

    private fun readLong(
        json: JSONObject,
        key: String
    ): Long {

        return when (val value = json.get(key)) {

            is Int -> value.toLong()

            is Long -> value

            else -> throw IllegalArgumentException(
                "$key must be an integer"
            )
        }
    }

    private fun readInt(
        json: JSONObject,
        key: String
    ): Int {

        val value = readLong(
            json,
            key
        )

        require(
            value in
                    Int.MIN_VALUE.toLong()..
                    Int.MAX_VALUE.toLong()
        ) {
            "$key is out of integer range"
        }

        return value.toInt()
    }
}