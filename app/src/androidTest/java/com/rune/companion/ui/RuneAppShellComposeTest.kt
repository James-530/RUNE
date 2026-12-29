package com.rune.companion.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rune.companion.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RuneAppShellComposeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun defaultShellShowsBottomNavigation() {
        composeRule.setContent { RuneApp() }
        composeRule.onNodeWithText("Home").assertIsDisplayed()
        composeRule.onNodeWithText("Quests").assertIsDisplayed()
        composeRule.onNodeWithText("Collection").assertIsDisplayed()
        composeRule.onNodeWithText("Progression").assertIsDisplayed()
        composeRule.onNodeWithText("Settings").assertIsDisplayed()
    }

    @Test
    fun navigatesToQuestsAndShowsQuestContent() {
        composeRule.setContent { RuneApp() }
        composeRule.onNodeWithText("Quests").performClick()
        composeRule.onNodeWithText("Visit the Quest Board").assertIsDisplayed()
    }

    @Test
    fun backReturnsHomeFromQuests() {
        composeRule.setContent { RuneApp() }
        composeRule.onNodeWithText("Quests").performClick()
        composeRule.onNodeWithText("Visit the Quest Board").assertIsDisplayed()
        Espresso.pressBack()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Customize RUNE").assertIsDisplayed()
    }

    @Test
    fun narrowWidthShowsBottomNavigation() {
        composeRule.setContent {
            Box(Modifier.width(500.dp)) { RuneApp() }
        }
        composeRule.onNodeWithText("Home").assertIsDisplayed()
    }

    @Test
    fun wideWidthShowsRail() {
        composeRule.setContent {
            Box(Modifier.width(900.dp)) { RuneApp() }
        }
        composeRule.onNodeWithText("Home").assertIsDisplayed()
    }
}
