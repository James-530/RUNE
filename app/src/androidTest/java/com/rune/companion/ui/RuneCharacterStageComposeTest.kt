package com.rune.companion.ui

import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rune.companion.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RuneCharacterStageComposeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeShowsCharacterStageInsteadOfFoundationFallback() {
        composeRule.setContent { RuneApp() }
        composeRule.onNodeWithText(
            "Foundation ready. Character not installed yet.",
        ).assertIsNotDisplayed()
        composeRule.onNodeWithText("Customize RUNE").assertIsDisplayed()
    }
}
