package com.example.game2048.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_game")
data class SavedGameEntity(

    @PrimaryKey
    val id: Int = SINGLE_GAME_ID,

    @ColumnInfo(name = "board_id")
    val boardId: String,

    @ColumnInfo(name = "board_snapshot_json")
    val boardSnapshotJson: String,

    @ColumnInfo(name = "current_state_json")
    val currentStateJson: String,

    @ColumnInfo(name = "previous_state_json")
    val previousStateJson: String?,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,

    @ColumnInfo(name = "replay_version")
    val replayVersion: Int? = null,

    @ColumnInfo(name = "replay_seed")
    val replaySeed: Long? = null,

    @ColumnInfo(name = "replay_actions")
    val replayActions: String? = null
) {
    init {
        require(id == SINGLE_GAME_ID) {
            "Only one saved game is supported"
        }
    }

    companion object {
        const val SINGLE_GAME_ID = 1
    }
}