package com.rune.companion.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuneAppNavigationTest {
    @Test
    fun existingDestinations_remainUnchanged() {
        assertEquals(
            listOf(
                RuneDestination.Home,
                RuneDestination.Quests,
                RuneDestination.Collection,
                RuneDestination.Progression,
                RuneDestination.Settings,
            ),
            RuneDestination.entries,
        )
    }

    @Test
    fun openingCustomization_isSecondaryHomeScreenAndBackClosesIt() {
        val home = RuneAppNavigationState()
        assertFalse(home.backEnabled)
        assertNull(home.secondaryScreen)

        val customization = home.openCustomization()

        assertTrue(customization.backEnabled)
        assertEquals(RuneDestination.Home, customization.selectedDestination)
        assertEquals(RuneSecondaryScreen.CUSTOMIZATION, customization.secondaryScreen)
        val closed = customization.onBack()
        assertEquals(home, closed)
        assertNull(closed?.secondaryScreen)
        assertFalse(closed?.backEnabled ?: true)
    }

    @Test
    fun achievementsNavigation_remainsUnchanged() {
        val home = RuneAppNavigationState()

        val achievements = home.openAchievements()

        assertTrue(achievements.backEnabled)
        assertEquals(RuneSecondaryScreen.ACHIEVEMENTS, achievements.secondaryScreen)
        assertEquals(home, achievements.onBack())
        assertNull(achievements.onBack()?.secondaryScreen)
    }

    @Test
    fun secondaryScreens_areMutuallyExclusive() {
        val customization = RuneAppNavigationState().openCustomization()
        val achievements = customization.openAchievements()
        assertTrue(achievements.showAchievements)
        assertFalse(achievements.showCustomization)
        assertEquals(RuneSecondaryScreen.ACHIEVEMENTS, achievements.secondaryScreen)

        val customizationAgain = achievements.openCustomization()
        assertTrue(customizationAgain.showCustomization)
        assertFalse(customizationAgain.showAchievements)
        assertEquals(
            RuneSecondaryScreen.CUSTOMIZATION,
            customizationAgain.secondaryScreen,
        )
    }

    @Test
    fun selectingDestination_clearsSecondaryScreensAndKeepsNavigation() {
        val customization = RuneAppNavigationState().openCustomization()

        val quests = customization.selectDestination(RuneDestination.Quests)

        assertEquals(RuneDestination.Quests, quests.selectedDestination)
        assertFalse(quests.showCustomization)
        assertFalse(quests.showAchievements)
        assertNull(quests.secondaryScreen)
        assertEquals(quests, quests.selectDestination(RuneDestination.Quests))
    }

    @Test
    fun quickBallItemsNavigation_isSecondarySettingsScreenAndBackClosesIt() {
        val settings = RuneAppNavigationState(selectedDestination = RuneDestination.Settings)
        val items = settings.openQuickBallItems()

        assertTrue(items.backEnabled)
        assertEquals(RuneDestination.Settings, items.selectedDestination)
        assertEquals(RuneSecondaryScreen.QUICK_BALL_ITEMS, items.secondaryScreen)
        assertEquals(settings, items.onBack())
        assertFalse(items.closeQuickBallItems().showQuickBallItems)
    }

    @Test
    fun quickBallItems_isMutuallyExclusiveWithOtherSecondaryScreens() {
        val items = RuneAppNavigationState().openQuickBallItems()
        val customization = items.openCustomization()

        assertFalse(customization.showQuickBallItems)
        assertEquals(RuneSecondaryScreen.CUSTOMIZATION, customization.secondaryScreen)
        assertFalse(items.selectDestination(RuneDestination.Settings).showQuickBallItems)
    }

    @Test
    fun backFromNonHomeDestination_returnsHome() {
        val progression = RuneAppNavigationState(
            selectedDestination = RuneDestination.Progression,
        )

        assertTrue(progression.backEnabled)
        val closed = progression.onBack()

        assertEquals(RuneDestination.Home, closed?.selectedDestination)
        assertFalse(closed?.backEnabled ?: true)
    }
}
