package com.example.game2048.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.game2048.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivitySmokeTest {

    @get:Rule
    val composeTestRule =
        createAndroidComposeRule<MainActivity>()

    @Test
    fun shouldLaunchApplicationWithPersistentRepository() {

        composeTestRule
            .onNodeWithText("New Game")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Boards")
            .assertIsDisplayed()
    }
}