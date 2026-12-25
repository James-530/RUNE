package com.rune.companion.ui.navigation

enum class RuneSecondaryScreen {
    ACHIEVEMENTS,
    CUSTOMIZATION,
}

data class RuneAppNavigationState(
    val selectedDestination: RuneDestination = RuneDestination.Home,
    val showAchievements: Boolean = false,
    val showCustomization: Boolean = false,
) {
    val secondaryScreen: RuneSecondaryScreen?
        get() = when {
            showCustomization -> RuneSecondaryScreen.CUSTOMIZATION
            showAchievements -> RuneSecondaryScreen.ACHIEVEMENTS
            else -> null
        }

    val backEnabled: Boolean
        get() = showCustomization ||
            showAchievements ||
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
    )

    fun closeCustomization(): RuneAppNavigationState = copy(showCustomization = false)

    fun onBack(): RuneAppNavigationState? = when {
        showCustomization -> closeCustomization()
        showAchievements -> closeAchievements()
        selectedDestination != RuneDestination.Home ->
            copy(selectedDestination = RuneDestination.Home)
        else -> null
    }
}
