package com.example.game2048.ui.settings

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.game2048.domain.settings.ThemeMode
import com.example.game2048.ui.theme.Game2048Theme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun shouldDisplaySettingsScreen() {

        launchScreen()

        composeTestRule
            .onNodeWithText("Settings")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Appearance")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Theme")
            .assertIsDisplayed()
    }

    @Test
    fun shouldDisplayAllThemeModes() {

        launchScreen()

        composeTestRule
            .onNodeWithTag("theme_system")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithTag("theme_light")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithTag("theme_dark")
            .assertIsDisplayed()
    }

    @Test
    fun shouldSelectSystemThemeByDefault() {

        launchScreen()

        composeTestRule
            .onNodeWithTag("theme_system")
            .assertIsSelected()

        composeTestRule
            .onNodeWithTag("theme_light")
            .assertIsNotSelected()

        composeTestRule
            .onNodeWithTag("theme_dark")
            .assertIsNotSelected()
    }

    @Test
    fun shouldDisplayPreviouslySelectedDarkTheme() {

        launchScreen(
            state = SettingsUiState(
                themeMode = ThemeMode.DARK,
                isLoading = false
            )
        )

        composeTestRule
            .onNodeWithTag("theme_dark")
            .assertIsSelected()
    }

    @Test
    fun shouldChangeThemeMode() {

        val state = mutableStateOf(
            SettingsUiState(
                isLoading = false
            )
        )

        composeTestRule.setContent {

            Game2048Theme(
                darkTheme = false
            ) {

                SettingsScreen(
                    uiState = state.value,
                    onThemeModeChanged = { mode ->

                        state.value = state.value.copy(
                            themeMode = mode
                        )
                    },
                    onBack = {},
                    onRetry = {},
                    onDismissError = {}
                )
            }
        }

        composeTestRule
            .onNodeWithTag("theme_dark")
            .performClick()
            .assertIsSelected()

        composeTestRule
            .onNodeWithTag("theme_system")
            .assertIsNotSelected()

        composeTestRule
            .onNodeWithTag("theme_light")
            .performClick()
            .assertIsSelected()

        composeTestRule
            .onNodeWithTag("theme_dark")
            .assertIsNotSelected()
    }

    @Test
    fun shouldDisableThemeSelectionWhileSaving() {

        launchScreen(
            state = SettingsUiState(
                isLoading = false,
                isSaving = true
            )
        )

        composeTestRule
            .onNodeWithTag("theme_system")
            .assertIsNotEnabled()

        composeTestRule
            .onNodeWithTag("theme_light")
            .assertIsNotEnabled()

        composeTestRule
            .onNodeWithTag("theme_dark")
            .assertIsNotEnabled()
    }

    @Test
    fun shouldDisplayGoogleAccount() {

        launchScreen()

        composeTestRule
            .onNodeWithText("Google Account")
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Not signed in")
            .assertIsDisplayed()
    }

    @Test
    fun shouldDisableGoogleSignInUntilImplemented() {

        launchScreen()

        composeTestRule
            .onNodeWithText("Sign in with Google")
            .performScrollTo()
            .assertIsNotEnabled()
    }

    @Test
    fun shouldDisplayNickname() {

        launchScreen()

        composeTestRule
            .onNodeWithText("Nickname")
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Not set")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun shouldDisableNicknameChanging() {

        launchScreen()

        composeTestRule
            .onNodeWithText("Change Nickname")
            .performScrollTo()
            .assertIsNotEnabled()
    }

    @Test
    fun shouldNotDisplayAnimationSettings() {

        launchScreen()

        composeTestRule
            .onNodeWithText(
                "Animations",
                ignoreCase = true
            )
            .assertDoesNotExist()
    }

    @Test
    fun shouldInvokeBackCallback() {

        var backInvoked = false

        launchScreen(
            onBack = {
                backInvoked = true
            }
        )

        composeTestRule
            .onNodeWithText("Back")
            .performClick()

        composeTestRule.runOnIdle {

            assertTrue(backInvoked)
        }
    }

    @Test
    fun shouldDisplayLoadingError() {

        launchScreen(
            state = SettingsUiState(
                isLoading = false,
                loadError =
                    "Unable to load settings."
            )
        )

        composeTestRule
            .onNodeWithText(
                "Unable to load settings."
            )
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Retry")
            .assertIsDisplayed()
    }

    @Test
    fun shouldInvokeRetryCallback() {

        var retryInvoked = false

        launchScreen(
            state = SettingsUiState(
                isLoading = false,
                loadError =
                    "Unable to load settings."
            ),
            onRetry = {
                retryInvoked = true
            }
        )

        composeTestRule
            .onNodeWithText("Retry")
            .performClick()

        composeTestRule.runOnIdle {

            assertTrue(retryInvoked)
        }
    }

    @Test
    fun shouldDisplaySavingErrorDialog() {

        launchScreen(
            state = SettingsUiState(
                isLoading = false,
                errorMessage =
                    "Unable to save settings."
            )
        )

        composeTestRule
            .onNodeWithText("Settings error")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText(
                "Unable to save settings."
            )
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("OK")
            .assertIsDisplayed()
    }

    @Test
    fun shouldDismissSavingErrorDialog() {

        val state = mutableStateOf(
            SettingsUiState(
                isLoading = false,
                errorMessage =
                    "Unable to save settings."
            )
        )

        composeTestRule.setContent {

            Game2048Theme(
                darkTheme = false
            ) {

                SettingsScreen(
                    uiState = state.value,
                    onThemeModeChanged = {},
                    onBack = {},
                    onRetry = {},
                    onDismissError = {

                        state.value =
                            state.value.copy(
                                errorMessage = null
                            )
                    }
                )
            }
        }

        composeTestRule
            .onNodeWithText("OK")
            .performClick()

        composeTestRule
            .onNodeWithText("Settings error")
            .assertDoesNotExist()
    }

    private fun launchScreen(
        state: SettingsUiState = SettingsUiState(
            isLoading = false
        ),
        onBack: () -> Unit = {},
        onRetry: () -> Unit = {}
    ) {

        composeTestRule.setContent {

            Game2048Theme(
                darkTheme = false
            ) {

                SettingsScreen(
                    uiState = state,
                    onThemeModeChanged = {},
                    onBack = onBack,
                    onRetry = onRetry,
                    onDismissError = {}
                )
            }
        }

        composeTestRule.waitForIdle()
    }
}