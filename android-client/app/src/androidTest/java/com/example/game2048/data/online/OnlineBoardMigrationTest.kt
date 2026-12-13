package com.example.game2048.data.online

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.game2048.data.local.GameDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class OnlineBoardMigrationTest {
    @Test fun migrationPreservesDraftGameAndLocalRecord() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "migration_${UUID.randomUUID()}.db"
        try {
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { raw ->
                raw.execSQL("""CREATE TABLE IF NOT EXISTS `custom_boards` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `grid_type` TEXT NOT NULL, `status` TEXT NOT NULL, `cells_json` TEXT NOT NULL, `created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, PRIMARY KEY(`id`))""")
                raw.execSQL("""CREATE TABLE IF NOT EXISTS `saved_game` (`id` INTEGER NOT NULL, `board_id` TEXT NOT NULL, `board_snapshot_json` TEXT NOT NULL, `current_state_json` TEXT NOT NULL, `previous_state_json` TEXT, `updated_at` INTEGER NOT NULL, PRIMARY KEY(`id`))""")
                raw.execSQL("""CREATE TABLE IF NOT EXISTS `local_records` (`board_id` TEXT NOT NULL, `geometry_key` TEXT NOT NULL, `best_score` INTEGER NOT NULL, `achieved_at` INTEGER NOT NULL, PRIMARY KEY(`board_id`, `geometry_key`))""")
                raw.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
                raw.execSQL("INSERT INTO room_master_table (id,identity_hash) VALUES(42,'963c788c866f43e1638fb1f0f08d0dcd')")
                raw.execSQL("INSERT INTO custom_boards VALUES('draft-id','My draft','SQUARE','DRAFT','[]',1,1)")
                raw.execSQL("INSERT INTO saved_game VALUES(1,'draft-id','{}','{}',NULL,2)")
                raw.execSQL("INSERT INTO local_records VALUES('draft-id','geometry',512,3)")
                raw.version = 1
            }
            val db = Room.databaseBuilder(context, GameDatabase::class.java, name)
                .addMigrations(GameDatabase.MIGRATION_1_2, GameDatabase.MIGRATION_2_3).build()
            try {
                assertEquals("My draft", db.customBoardDao().findById("draft-id")?.title)
                assertEquals("draft-id", db.savedGameDao().get()?.boardId)
                assertNull(db.savedGameDao().get()?.replayVersion)
                assertNull(db.savedGameDao().get()?.replayActions)
                assertEquals(512L, db.localRecordDao().find("draft-id", "geometry")?.bestScore)
                assertTrue(db.onlineBoardDao().observeAll().first().isEmpty())
            } finally { db.close() }
        } finally { context.deleteDatabase(name) }
        Unit
    }
}
