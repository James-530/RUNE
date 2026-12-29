package com.rune.companion.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rune.companion.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RuneCustomizationScreenComposeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun customizationShowsDefaultOnlyOptions() {
        composeRule.setContent { RuneApp() }
        composeRule.onNodeWithText("Customize RUNE").performClick()
        composeRule.onNodeWithText("Default Outfit").assertIsDisplayed()
        composeRule.onNodeWithText("No Head Accessory").assertIsDisplayed()
        composeRule.onNodeWithText("No Effect").assertIsDisplayed()
        composeRule.onNodeWithText("Outfits").assertIsDisplayed()
        composeRule.onNodeWithText("Head").assertIsDisplayed()
        composeRule.onNodeWithText("Effects").assertIsDisplayed()
    }
}
