package com.example.game2048.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.game2048.domain.settings.AppSettings
import com.example.game2048.domain.settings.SettingsRepository
import com.example.game2048.domain.settings.ThemeMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsViewModelTest {

    @Test
    fun shouldLoadDefaultSettings() =
        withViewModel { viewModel, _ ->

            awaitLoaded(viewModel)

            assertEquals(
                ThemeMode.SYSTEM,
                viewModel.uiState.value.themeMode
            )

            assertTrue(
                viewModel.uiState.value.canChangeTheme
            )
        }

    @Test
    fun shouldLoadExistingSettings() =
        withViewModel(
            repository = TestRepository(
                initialTheme = ThemeMode.DARK
            )
        ) { viewModel, _ ->

            awaitLoaded(viewModel)

            assertEquals(
                ThemeMode.DARK,
                viewModel.uiState.value.themeMode
            )
        }

    @Test
    fun shouldSaveSelectedTheme() =
        withViewModel { viewModel, repository ->

            awaitLoaded(viewModel)

            viewModel.setThemeMode(
                ThemeMode.DARK
            )

            awaitTheme(
                viewModel,
                ThemeMode.DARK
            )

            assertEquals(
                ThemeMode.DARK,
                repository.currentSettings.themeMode
            )

            assertEquals(
                1,
                repository.writeCount
            )
        }

    @Test
    fun shouldNotSaveSameThemeAgain() =
        withViewModel { viewModel, repository ->

            awaitLoaded(viewModel)

            viewModel.setThemeMode(
                ThemeMode.SYSTEM
            )

            assertEquals(
                0,
                repository.writeCount
            )
        }

    @Test
    fun shouldObserveExternalThemeChanges() =
        withViewModel { viewModel, repository ->

            awaitLoaded(viewModel)

            repository.setThemeMode(
                ThemeMode.LIGHT
            )

            awaitTheme(
                viewModel,
                ThemeMode.LIGHT
            )
        }

    @Test
    fun shouldBlockThemeChangesDuringSaving() =
        withViewModel(
            repository = TestRepository(
                saveGate = CompletableDeferred()
            )
        ) { viewModel, repository ->

            awaitLoaded(viewModel)

            viewModel.setThemeMode(
                ThemeMode.DARK
            )

            assertTrue(
                viewModel.uiState.value.isSaving
            )

            assertFalse(
                viewModel.uiState.value.canChangeTheme
            )

            viewModel.setThemeMode(
                ThemeMode.LIGHT
            )

            repository.saveGate!!.complete(Unit)

            awaitTheme(
                viewModel,
                ThemeMode.DARK
            )

            assertEquals(
                1,
                repository.writeCount
            )
        }

    @Test
    fun shouldReportSaveFailure() =
        withViewModel(
            repository = TestRepository(
                failSave = true
            )
        ) { viewModel, repository ->

            awaitLoaded(viewModel)

            viewModel.setThemeMode(
                ThemeMode.DARK
            )

            withTimeout(5000L) {

                viewModel.uiState.first {
                    it.errorMessage != null
                }
            }

            assertEquals(
                ThemeMode.SYSTEM,
                viewModel.uiState.value.themeMode
            )

            assertFalse(
                viewModel.uiState.value.isSaving
            )

            assertEquals(
                ThemeMode.SYSTEM,
                repository.currentSettings.themeMode
            )
        }

    @Test
    fun shouldDismissSaveError() =
        withViewModel(
            repository = TestRepository(
                failSave = true
            )
        ) { viewModel, _ ->

            awaitLoaded(viewModel)

            viewModel.setThemeMode(
                ThemeMode.DARK
            )

            withTimeout(5000L) {

                viewModel.uiState.first {
                    it.errorMessage != null
                }
            }

            viewModel.dismissError()

            assertNull(
                viewModel.uiState.value.errorMessage
            )
        }

    @Test
    fun shouldReportLoadingFailure() =
        withViewModel(
            repository = TestRepository(
                failLoad = true
            )
        ) { viewModel, _ ->

            awaitLoaded(viewModel)

            assertNotNull(
                viewModel.uiState.value.loadError
            )

            assertFalse(
                viewModel.uiState.value.canChangeTheme
            )
        }

    @Test
    fun shouldLoadSettingsAfterRetry() =
        withViewModel(
            repository = TestRepository(
                initialTheme = ThemeMode.DARK,
                failLoad = true
            )
        ) { viewModel, repository ->

            awaitLoaded(viewModel)

            assertNotNull(
                viewModel.uiState.value.loadError
            )

            repository.failLoad = false

            viewModel.retryLoading()

            awaitTheme(
                viewModel,
                ThemeMode.DARK
            )

            assertNull(
                viewModel.uiState.value.loadError
            )

            assertTrue(
                viewModel.uiState.value.canChangeTheme
            )
        }

    private suspend fun awaitLoaded(
        viewModel: SettingsViewModel
    ) {

        withTimeout(5000L) {

            viewModel.uiState.first {
                !it.isLoading
            }
        }
    }

    private suspend fun awaitTheme(
        viewModel: SettingsViewModel,
        expected: ThemeMode
    ) {

        withTimeout(5000L) {

            viewModel.uiState.first {
                !it.isLoading &&
                        !it.isSaving &&
                        it.themeMode == expected
            }
        }
    }

    private fun withViewModel(
        repository: TestRepository = TestRepository(),
        block: suspend (
            SettingsViewModel,
            TestRepository
        ) -> Unit
    ): Unit = runBlocking {

        val store = ViewModelStore()

        try {

            withTimeout(10000L) {

                withContext(Dispatchers.Main) {

                    val factory =
                        object : ViewModelProvider.Factory {

                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(
                                modelClass: Class<T>
                            ): T {

                                return SettingsViewModel(
                                    repository
                                ) as T
                            }
                        }

                    val viewModel = ViewModelProvider(
                        store,
                        factory
                    )[SettingsViewModel::class.java]

                    block(
                        viewModel,
                        repository
                    )
                }
            }

        } finally {

            withContext(Dispatchers.Main) {
                store.clear()
            }
        }
    }

    private class TestRepository(
        initialTheme: ThemeMode = ThemeMode.SYSTEM,
        var failLoad: Boolean = false,
        var failSave: Boolean = false,
        val saveGate: CompletableDeferred<Unit>? = null
    ) : SettingsRepository {

        private val state =
            MutableStateFlow(
                AppSettings(initialTheme)
            )

        val currentSettings: AppSettings
            get() = state.value

        var writeCount: Int = 0
            private set

        override val settings: Flow<AppSettings> =
            flow {

                if (failLoad) {
                    throw IllegalStateException(
                        "Simulated loading failure"
                    )
                }

                emitAll(state)
            }

        override suspend fun setThemeMode(
            themeMode: ThemeMode
        ) {

            saveGate?.await()

            if (failSave) {
                throw IllegalStateException(
                    "Simulated saving failure"
                )
            }

            state.value = AppSettings(
                themeMode = themeMode
            )

            writeCount++
        }
    }
}