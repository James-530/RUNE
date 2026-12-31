package com.rune.companion.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rune.companion.ui.achievements.RuneAchievementsScreen
import com.rune.companion.ui.collection.RuneCollectionScreen
import com.rune.companion.ui.components.RuneBackdrop
import com.rune.companion.ui.customization.RuneCustomizationScreen
import com.rune.companion.ui.home.RuneHomeScreen
import com.rune.companion.ui.rituals.RuneDailyRitualsScreen
import com.rune.companion.ui.navigation.RuneAppNavigationState
import com.rune.companion.ui.navigation.RuneDestination
import com.rune.companion.ui.navigation.RuneSecondaryScreen
import com.rune.companion.ui.progression.RuneProgressionScreen
import com.rune.companion.ui.quests.RuneQuestsScreen
import com.rune.companion.ui.settings.RuneQuickBallItemsScreen
import com.rune.companion.ui.settings.RuneSettingsScreen
import com.rune.companion.ui.theme.RuneAbyss
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneViolet

private val RailBreakpoint = 600.dp

@Composable
fun RuneApp() {
    var selectedDestination by rememberSaveable { mutableStateOf(RuneDestination.Home) }
    var showAchievements by rememberSaveable { mutableStateOf(false) }
    var showCustomization by rememberSaveable { mutableStateOf(false) }
    var showDailyRituals by rememberSaveable { mutableStateOf(false) }
    var showQuickBallItems by rememberSaveable { mutableStateOf(false) }
    val navigation = RuneAppNavigationState(
        selectedDestination = selectedDestination,
        showAchievements = showAchievements,
        showCustomization = showCustomization,
        showDailyRituals = showDailyRituals,
        showQuickBallItems = showQuickBallItems,
    )
    val applyNavigation: (RuneAppNavigationState) -> Unit = { next ->
        selectedDestination = next.selectedDestination
        showAchievements = next.showAchievements
        showCustomization = next.showCustomization
        showDailyRituals = next.showDailyRituals
        showQuickBallItems = next.showQuickBallItems
    }
    BackHandler(enabled = navigation.backEnabled) {
        navigation.onBack()?.let(applyNavigation)
    }

    RuneBackdrop(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            if (maxWidth < RailBreakpoint) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Transparent,
                    contentColor = RuneSilver,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        RuneNavigationBar(
                            selectedDestination = navigation.selectedDestination,
                            onDestinationSelected = { destination ->
                                applyNavigation(navigation.selectDestination(destination))
                            },
                        )
                    },
                ) { innerPadding ->
                    RuneDestinationContent(
                        navigation = navigation,
                        onOpenAchievements = {
                            applyNavigation(navigation.openAchievements())
                        },
                        onBackFromAchievements = {
                            applyNavigation(navigation.closeAchievements())
                        },
                        onOpenCustomization = {
                            applyNavigation(navigation.openCustomization())
                        },
                        onBackFromCustomization = {
                            applyNavigation(navigation.closeCustomization())
                        },
                        onOpenDailyRituals = {
                            applyNavigation(navigation.openDailyRituals())
                        },
                        onBackFromDailyRituals = {
                            applyNavigation(navigation.closeDailyRituals())
                        },
                        onOpenQuickBallItems = {
                            applyNavigation(navigation.openQuickBallItems())
                        },
                        onBackFromQuickBallItems = {
                            applyNavigation(navigation.closeQuickBallItems())
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    )
                }
            } else {
                Row(modifier = Modifier.fillMaxSize()) {
                    RuneNavigationRail(
                        selectedDestination = navigation.selectedDestination,
                        onDestinationSelected = { destination ->
                            applyNavigation(navigation.selectDestination(destination))
                        },
                    )
                    RuneDestinationContent(
                        navigation = navigation,
                        onOpenAchievements = {
                            applyNavigation(navigation.openAchievements())
                        },
                        onBackFromAchievements = {
                            applyNavigation(navigation.closeAchievements())
                        },
                        onOpenCustomization = {
                            applyNavigation(navigation.openCustomization())
                        },
                        onBackFromCustomization = {
                            applyNavigation(navigation.closeCustomization())
                        },
                        onOpenDailyRituals = {
                            applyNavigation(navigation.openDailyRituals())
                        },
                        onBackFromDailyRituals = {
                            applyNavigation(navigation.closeDailyRituals())
                        },
                        onOpenQuickBallItems = {
                            applyNavigation(navigation.openQuickBallItems())
                        },
                        onBackFromQuickBallItems = {
                            applyNavigation(navigation.closeQuickBallItems())
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(
                                    WindowInsetsSides.Top +
                                        WindowInsetsSides.End +
                                        WindowInsetsSides.Bottom,
                                ),
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun RuneDestinationContent(
    navigation: RuneAppNavigationState,
    onOpenAchievements: () -> Unit,
    onBackFromAchievements: () -> Unit,
    onOpenCustomization: () -> Unit,
    onBackFromCustomization: () -> Unit,
    onOpenDailyRituals: () -> Unit,
    onBackFromDailyRituals: () -> Unit,
    onOpenQuickBallItems: () -> Unit,
    onBackFromQuickBallItems: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (navigation.secondaryScreen) {
        RuneSecondaryScreen.CUSTOMIZATION -> {
            RuneCustomizationScreen(
                onBack = onBackFromCustomization,
                modifier = modifier,
            )
            return
        }

        RuneSecondaryScreen.DAILY_RITUALS -> {
            RuneDailyRitualsScreen(
                onBack = onBackFromDailyRituals,
                modifier = modifier,
            )
            return
        }

        RuneSecondaryScreen.ACHIEVEMENTS -> {
            RuneAchievementsScreen(
                onBack = onBackFromAchievements,
                modifier = modifier,
            )
            return
        }

        RuneSecondaryScreen.QUICK_BALL_ITEMS -> {
            RuneQuickBallItemsScreen(
                onBack = onBackFromQuickBallItems,
                modifier = modifier,
            )
            return
        }

        null -> Unit
    }
    when (navigation.selectedDestination) {
        RuneDestination.Home -> RuneHomeScreen(
            modifier = modifier,
            onOpenCustomization = onOpenCustomization,
            onOpenDailyRituals = onOpenDailyRituals,
        )
        RuneDestination.Quests -> RuneQuestsScreen(modifier = modifier)
        RuneDestination.Collection -> RuneCollectionScreen(modifier = modifier)
        RuneDestination.Progression -> RuneProgressionScreen(
            onOpenAchievements = onOpenAchievements,
            modifier = modifier,
        )
        RuneDestination.Settings -> RuneSettingsScreen(
            modifier = modifier,
            onOpenQuickBallItems = onOpenQuickBallItems,
        )
    }
}

@Composable
private fun RuneNavigationBar(
    selectedDestination: RuneDestination,
    onDestinationSelected: (RuneDestination) -> Unit,
) {
    NavigationBar(
        containerColor = RuneAbyss.copy(alpha = 0.94f),
        contentColor = RuneSilver,
    ) {
        RuneDestination.entries.forEach { destination ->
            val label = stringResource(destination.labelRes)
            val selected = destination == selectedDestination
            NavigationBarItem(
                selected = selected,
                onClick = { onDestinationSelected(destination) },
                icon = { RuneNavigationMarker(label = label) },
                label = { RuneNavigationLabel(label = label, selected = selected) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = RuneCyan,
                    selectedTextColor = RuneCyan,
                    indicatorColor = RuneViolet.copy(alpha = 0.28f),
                    unselectedIconColor = RuneSilver.copy(alpha = 0.72f),
                    unselectedTextColor = RuneSilver.copy(alpha = 0.72f),
                ),
            )
        }
    }
}

@Composable
private fun RuneNavigationRail(
    selectedDestination: RuneDestination,
    onDestinationSelected: (RuneDestination) -> Unit,
) {
    NavigationRail(
        containerColor = RuneAbyss.copy(alpha = 0.94f),
        contentColor = RuneSilver,
    ) {
        Spacer(Modifier.height(12.dp))
        RuneDestination.entries.forEach { destination ->
            val label = stringResource(destination.labelRes)
            val selected = destination == selectedDestination
            NavigationRailItem(
                selected = selected,
                onClick = { onDestinationSelected(destination) },
                icon = { RuneNavigationMarker(label = label) },
                label = { RuneNavigationLabel(label = label, selected = selected) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = RuneCyan,
                    selectedTextColor = RuneCyan,
                    indicatorColor = RuneViolet.copy(alpha = 0.28f),
                    unselectedIconColor = RuneSilver.copy(alpha = 0.72f),
                    unselectedTextColor = RuneSilver.copy(alpha = 0.72f),
                ),
            )
        }
    }
}

@Composable
private fun RuneNavigationMarker(label: String) {
    Text(
        text = label.take(1),
        style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 0.sp),
        fontWeight = FontWeight.Bold,
        modifier = Modifier.clearAndSetSemantics {},
    )
}

@Composable
private fun RuneNavigationLabel(
    label: String,
    selected: Boolean,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.1.sp),
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        maxLines = 1,
    )
}
