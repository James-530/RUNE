package com.rune.companion.ui.navigation

enum class RuneSecondaryScreen {
    ACHIEVEMENTS,
    CUSTOMIZATION,
    QUICK_BALL_ITEMS,
}

data class RuneAppNavigationState(
    val selectedDestination: RuneDestination = RuneDestination.Home,
    val showAchievements: Boolean = false,
    val showCustomization: Boolean = false,
    val showQuickBallItems: Boolean = false,
) {
    val secondaryScreen: RuneSecondaryScreen?
        get() = when {
            showCustomization -> RuneSecondaryScreen.CUSTOMIZATION
            showAchievements -> RuneSecondaryScreen.ACHIEVEMENTS
            showQuickBallItems -> RuneSecondaryScreen.QUICK_BALL_ITEMS
            else -> null
        }

    val backEnabled: Boolean
        get() = showCustomization ||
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
        showQuickBallItems = false,
    )

    fun closeCustomization(): RuneAppNavigationState = copy(showCustomization = false)

    fun openQuickBallItems(): RuneAppNavigationState = copy(
        showQuickBallItems = true,
        showAchievements = false,
        showCustomization = false,
    )

    fun closeQuickBallItems(): RuneAppNavigationState = copy(showQuickBallItems = false)

    fun onBack(): RuneAppNavigationState? = when {
        showCustomization -> closeCustomization()
        showAchievements -> closeAchievements()
        showQuickBallItems -> closeQuickBallItems()
        selectedDestination != RuneDestination.Home ->
            copy(selectedDestination = RuneDestination.Home)
        else -> null
    }
}
