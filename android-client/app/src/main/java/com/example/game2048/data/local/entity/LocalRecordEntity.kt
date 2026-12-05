package com.example.game2048.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity(
    tableName = "local_records",
    primaryKeys = [
        "board_id",
        "geometry_key"
    ]
)
data class LocalRecordEntity(

    @ColumnInfo(name = "board_id")
    val boardId: String,

    @ColumnInfo(name = "geometry_key")
    val geometryKey: String,

    @ColumnInfo(name = "best_score")
    val bestScore: Long,

    @ColumnInfo(name = "achieved_at")
    val achievedAt: Long
) {
    init {
        require(bestScore >= 0L) {
            "Best score cannot be negative"
        }
    }
}