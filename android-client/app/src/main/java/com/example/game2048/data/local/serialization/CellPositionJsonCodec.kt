package com.example.game2048.data.local.serialization

import com.example.game2048.core.CellPosition
import org.json.JSONArray
import org.json.JSONObject

object CellPositionJsonCodec {

    fun encode(
        cells: Set<CellPosition>
    ): String {

        val array = JSONArray()

        val sortedCells = cells.sortedWith(
            compareBy<CellPosition> { it.x() }
                .thenBy { it.y() }
        )

        for (position in sortedCells) {

            val item = JSONObject()

            item.put("x", position.x())
            item.put("y", position.y())

            array.put(item)
        }

        return array.toString()
    }

    fun decode(
        json: String
    ): Set<CellPosition> {

        val array = JSONArray(json)

        val cells = mutableSetOf<CellPosition>()

        for (index in 0 until array.length()) {

            val item = array.getJSONObject(index)

            val position = CellPosition(
                readCoordinate(item, "x"),
                readCoordinate(item, "y")
            )

            require(cells.add(position)) {
                "Duplicate cell position: $position"
            }
        }

        return cells.toSet()
    }

    private fun readCoordinate(
        item: JSONObject,
        key: String
    ): Int {

        val value = item.get(key)

        val number = when (value) {
            is Int -> value.toLong()
            is Long -> value

            else -> throw IllegalArgumentException(
                "Coordinate $key must be an integer"
            )
        }

        require(
            number in
                    Int.MIN_VALUE.toLong()..
                    Int.MAX_VALUE.toLong()
        ) {
            "Coordinate $key is out of range"
        }

        return number.toInt()
    }
}