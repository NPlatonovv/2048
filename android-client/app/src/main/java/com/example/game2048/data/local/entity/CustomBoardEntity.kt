package com.example.game2048.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "custom_boards")
data class CustomBoardEntity(

    @PrimaryKey
    val id: String,

    val title: String,

    @ColumnInfo(name = "grid_type")
    val gridType: String,

    val status: String,

    @ColumnInfo(name = "cells_json")
    val cellsJson: String,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)