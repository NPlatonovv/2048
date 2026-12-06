package com.example.game2048.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.game2048.domain.settings.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DataStoreSettingsRepositoryTest {

    private lateinit var file: File

    private lateinit var job: Job

    private lateinit var dataStore:
            DataStore<Preferences>

    private lateinit var repository:
            DataStoreSettingsRepository

    @Before
    fun setUp() {

        val context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        file = File(
            context.cacheDir,
            "settings_test_${UUID.randomUUID()}.preferences_pb"
        )

        openDataStore()
    }

    @After
    fun tearDown() {

        runBlocking {
            job.cancelAndJoin()
        }

        file.delete()
    }

    @Test
    fun shouldReturnSystemThemeByDefault() =
        runBlocking {

            assertEquals(
                ThemeMode.SYSTEM,
                repository.settings.first().themeMode
            )
        }

    @Test
    fun shouldSaveLightTheme() =
        runBlocking {

            repository.setThemeMode(
                ThemeMode.LIGHT
            )

            assertEquals(
                ThemeMode.LIGHT,
                repository.settings.first().themeMode
            )
        }

    @Test
    fun shouldSaveDarkTheme() =
        runBlocking {

            repository.setThemeMode(
                ThemeMode.DARK
            )

            assertEquals(
                ThemeMode.DARK,
                repository.settings.first().themeMode
            )
        }

    @Test
    fun shouldRestoreSystemThemeAfterDarkTheme() =
        runBlocking {

            repository.setThemeMode(
                ThemeMode.DARK
            )

            repository.setThemeMode(
                ThemeMode.SYSTEM
            )

            assertEquals(
                ThemeMode.SYSTEM,
                repository.settings.first().themeMode
            )
        }

    @Test
    fun shouldStoreEnumName() =
        runBlocking {

            repository.setThemeMode(
                ThemeMode.DARK
            )

            val preferences =
                dataStore.data.first()

            assertEquals(
                "DARK",
                preferences[
                    stringPreferencesKey("theme_mode")
                ]
            )
        }

    @Test
    fun shouldHandleUnknownStoredTheme() =
        runBlocking {

            dataStore.edit { preferences ->

                preferences[
                    stringPreferencesKey("theme_mode")
                ] = "UNKNOWN"
            }

            assertEquals(
                ThemeMode.SYSTEM,
                repository.settings.first().themeMode
            )
        }

    @Test
    fun shouldObserveThemeChanges() =
        runBlocking {

            val observed = async {

                withTimeout(5000L) {

                    repository.settings.first {
                        it.themeMode == ThemeMode.DARK
                    }
                }
            }

            repository.setThemeMode(
                ThemeMode.DARK
            )

            assertEquals(
                ThemeMode.DARK,
                observed.await().themeMode
            )
        }

    @Test
    fun shouldPersistThemeAfterDataStoreReopening() =
        runBlocking {

            repository.setThemeMode(
                ThemeMode.DARK
            )

            job.cancelAndJoin()

            openDataStore()

            assertEquals(
                ThemeMode.DARK,
                repository.settings.first().themeMode
            )
        }

    private fun openDataStore() {

        job = SupervisorJob()

        dataStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(
                job + Dispatchers.IO
            ),
            produceFile = {
                file
            }
        )

        repository = DataStoreSettingsRepository(
            dataStore = dataStore
        )
    }
}