package com.example.assignment.test


import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.assignment.locationtracker.ui.MainActivity
import org.junit.Rule
import org.junit.Test

class MainActivityTest {

    // 1. Use createAndroidComposeRule instead of ActivityScenarioRule
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun checkUIElementsDisplayed() {
        // 2. Find nodes by text instead of ID

        // Check Title
        composeTestRule.onNodeWithText("Location Tracker").assertIsDisplayed()

        // Check Buttons
        composeTestRule.onNodeWithText("Start Tracking").assertIsDisplayed()
        composeTestRule.onNodeWithText("Stop Tracking").assertIsDisplayed()

        // Check Pending Count (Default state is 0)
        composeTestRule.onNodeWithText("Pending Logs: 0").assertIsDisplayed()
    }

    @Test
    fun startButtonIsEnabled() {
        // 3. Assert enabled state
        composeTestRule.onNodeWithText("Start Tracking").assertIsEnabled()
    }

    @Test
    fun stopButtonIsDisabledInitially() {
        // 4. Assert disabled state (Stop is disabled when not tracking)
        composeTestRule.onNodeWithText("Stop Tracking").assertIsNotEnabled()
    }
}