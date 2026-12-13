package com.example.game2048.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.game2048.data.local.dao.OnlineBoardDao
import com.example.game2048.data.local.entity.OnlineBoardEntity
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
        LocalRecordEntity::class,
        OnlineBoardEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class GameDatabase : RoomDatabase() {

    abstract fun customBoardDao(): CustomBoardDao

    abstract fun savedGameDao(): SavedGameDao

    abstract fun localRecordDao(): LocalRecordDao

    abstract fun onlineBoardDao(): OnlineBoardDao

    companion object {

        const val DATABASE_NAME = "game2048.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS online_boards (
                        id TEXT NOT NULL PRIMARY KEY,
                        owner_id TEXT NOT NULL,
                        owner_nickname TEXT NOT NULL,
                        snapshot_json TEXT NOT NULL,
                        status TEXT NOT NULL,
                        owned INTEGER NOT NULL,
                        downloaded INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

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
                ).addMigrations(MIGRATION_1_2).build().also {
                    instance = it
                }
            }
        }
    }
}