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
    fun dailyRituals_isSecondaryHomeScreenAndBackClosesIt() {
        val home = RuneAppNavigationState()
        val rituals = home.openDailyRituals()

        assertTrue(rituals.backEnabled)
        assertEquals(RuneDestination.Home, rituals.selectedDestination)
        assertEquals(RuneSecondaryScreen.DAILY_RITUALS, rituals.secondaryScreen)
        assertEquals(home, rituals.onBack())
        assertFalse(rituals.openCustomization().showDailyRituals)
        assertFalse(rituals.openQuickBallItems().showDailyRituals)
        assertTrue(rituals.openDailyRituals().showDailyRituals)
    }

    @Test
    fun quickNavigationDestinations_useExistingDestinationsAndBackReturnsHome() {
        val home = RuneAppNavigationState()
        val quickDestinations = listOf(
            RuneDestination.Quests,
            RuneDestination.Collection,
            RuneDestination.Progression,
        )

        for (destination in quickDestinations) {
            assertTrue(destination in RuneDestination.entries)
            val navigated = home.selectDestination(destination)

            assertEquals(destination, navigated.selectedDestination)
            assertNull(navigated.secondaryScreen)
            assertTrue(navigated.backEnabled)
            assertEquals(home, navigated.onBack())
        }
    }

    @Test
    fun quickNavigationFromSecondaryScreen_clearsSecondaryStateAndBackReturnsHome() {
        val home = RuneAppNavigationState()

        val fromRituals = home.openDailyRituals()
            .selectDestination(RuneDestination.Quests)
        assertEquals(RuneDestination.Quests, fromRituals.selectedDestination)
        assertFalse(fromRituals.showDailyRituals)
        assertNull(fromRituals.secondaryScreen)
        assertEquals(home, fromRituals.onBack())

        val fromCustomization = home.openCustomization()
            .selectDestination(RuneDestination.Collection)
        assertEquals(RuneDestination.Collection, fromCustomization.selectedDestination)
        assertFalse(fromCustomization.showCustomization)
        assertNull(fromCustomization.secondaryScreen)
        assertEquals(home, fromCustomization.onBack())
    }

    @Test
    fun secondaryQuickNavigationTargets_closeBackToHome() {
        val home = RuneAppNavigationState()

        assertEquals(home, home.openDailyRituals().onBack())
        assertEquals(home, home.openCustomization().onBack())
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
