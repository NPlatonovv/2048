package com.example.game2048.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.game2048.data.local.dao.CustomBoardDao
import com.example.game2048.data.local.dao.LocalRecordDao
import com.example.game2048.data.local.dao.SavedGameDao
import com.example.game2048.data.local.entity.CustomBoardEntity
import com.example.game2048.data.local.entity.LocalRecordEntity
import com.example.game2048.data.local.entity.SavedGameEntity

@Database(
    entities = [
        CustomBoardEntity::class,
        SavedGameEntity::class,
        LocalRecordEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class GameDatabase : RoomDatabase() {

    abstract fun customBoardDao(): CustomBoardDao

    abstract fun savedGameDao(): SavedGameDao

    abstract fun localRecordDao(): LocalRecordDao

    companion object {

        const val DATABASE_NAME = "game2048.db"

        @Volatile
        private var instance: GameDatabase? = null

        fun getInstance(
            context: Context
        ): GameDatabase {

            return instance ?: synchronized(this) {

                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GameDatabase::class.java,
                    DATABASE_NAME
                ).build().also {
                    instance = it
                }
            }
        }
    }
}