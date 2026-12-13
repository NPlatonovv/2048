package com.example.game2048.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "online_boards", indices = [Index(value = ["owner_id", "owned"])])
data class OnlineBoardEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "owner_id") val ownerId: String,
    @ColumnInfo(name = "owner_nickname") val ownerNickname: String,
    @ColumnInfo(name = "snapshot_json") val snapshotJson: String,
    val status: String,
    val owned: Boolean,
    val downloaded: Boolean
)
