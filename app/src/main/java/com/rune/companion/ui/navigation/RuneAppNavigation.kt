package com.rune.companion.ui.navigation

enum class RuneSecondaryScreen {
    ACHIEVEMENTS,
    CUSTOMIZATION,
    DAILY_RITUALS,
    QUICK_BALL_ITEMS,
}

data class RuneAppNavigationState(
    val selectedDestination: RuneDestination = RuneDestination.Home,
    val showAchievements: Boolean = false,
    val showCustomization: Boolean = false,
    val showDailyRituals: Boolean = false,
    val showQuickBallItems: Boolean = false,
) {
    val secondaryScreen: RuneSecondaryScreen?
        get() = when {
            showCustomization -> RuneSecondaryScreen.CUSTOMIZATION
            showDailyRituals -> RuneSecondaryScreen.DAILY_RITUALS
            showAchievements -> RuneSecondaryScreen.ACHIEVEMENTS
            showQuickBallItems -> RuneSecondaryScreen.QUICK_BALL_ITEMS
            else -> null
        }

    val backEnabled: Boolean
        get() = showCustomization ||
            showDailyRituals ||
            showAchievements ||
            showQuickBallItems ||
            selectedDestination != RuneDestination.Home

    fun selectDestination(destination: RuneDestination): RuneAppNavigationState =
        RuneAppNavigationState(selectedDestination = destination)

    fun openAchievements(): RuneAppNavigationState = copy(
        showAchievements = true,
        showCustomization = false,
    )

    fun closeAchievements(): RuneAppNavigationState = copy(showAchievements = false)

    fun openCustomization(): RuneAppNavigationState = copy(
        showCustomization = true,
        showAchievements = false,
        showDailyRituals = false,
        showQuickBallItems = false,
    )

    fun closeCustomization(): RuneAppNavigationState = copy(showCustomization = false)

    fun openDailyRituals(): RuneAppNavigationState = copy(
        showDailyRituals = true,
        showAchievements = false,
        showCustomization = false,
        showQuickBallItems = false,
    )

    fun closeDailyRituals(): RuneAppNavigationState = copy(showDailyRituals = false)

    fun openQuickBallItems(): RuneAppNavigationState = copy(
        showQuickBallItems = true,
        showAchievements = false,
        showCustomization = false,
        showDailyRituals = false,
    )

    fun closeQuickBallItems(): RuneAppNavigationState = copy(showQuickBallItems = false)

    fun onBack(): RuneAppNavigationState? = when {
        showCustomization -> closeCustomization()
        showDailyRituals -> closeDailyRituals()
        showAchievements -> closeAchievements()
        showQuickBallItems -> closeQuickBallItems()
        selectedDestination != RuneDestination.Home ->
            copy(selectedDestination = RuneDestination.Home)
        else -> null
    }
}
