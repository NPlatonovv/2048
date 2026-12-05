package com.example.game2048.data.local

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class LocalStorageSmokeTest {

    @Test
    fun shouldLoadRoomLibrary() {
        assertEquals(
            "androidx.room.Room",
            Room::class.java.name
        )
    }

    @Test
    fun shouldPersistPreferencesAfterReopening() =
        runBlocking {

            val context = InstrumentationRegistry
                .getInstrumentation()
                .targetContext

            val file = File(
                context.cacheDir,
                "storage_test_${UUID.randomUUID()}.preferences_pb"
            )

            val key = stringPreferencesKey("test_value")

            val firstJob = SupervisorJob()

            val secondJob = SupervisorJob()

            try {
                withTimeout(10000L) {

                    val firstStore =
                        PreferenceDataStoreFactory.create(
                            scope = CoroutineScope(
                                Dispatchers.IO + firstJob
                            ),
                            produceFile = {
                                file
                            }
                        )

                    firstStore.edit { preferences ->
                        preferences[key] = "2048"
                    }

                    assertEquals(
                        "2048",
                        firstStore.data.first()[key]
                    )

                    assertTrue(file.exists())

                    firstJob.cancelAndJoin()

                    val secondStore =
                        PreferenceDataStoreFactory.create(
                            scope = CoroutineScope(
                                Dispatchers.IO + secondJob
                            ),
                            produceFile = {
                                file
                            }
                        )

                    assertEquals(
                        "2048",
                        secondStore.data.first()[key]
                    )
                }
            } finally {
                firstJob.cancelAndJoin()
                secondJob.cancelAndJoin()

                file.delete()
            }
        }
}