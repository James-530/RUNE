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
import com.rune.companion.ui.home.RuneHomeScreen
import com.rune.companion.ui.navigation.RuneDestination
import com.rune.companion.ui.progression.RuneProgressionScreen
import com.rune.companion.ui.quests.RuneQuestsScreen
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
    BackHandler(enabled = showAchievements || selectedDestination != RuneDestination.Home) {
        if (showAchievements) {
            showAchievements = false
        } else {
            selectedDestination = RuneDestination.Home
        }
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
                            selectedDestination = selectedDestination,
                            onDestinationSelected = {
                                selectedDestination = it
                                showAchievements = false
                            },
                        )
                    },
                ) { innerPadding ->
                    RuneDestinationContent(
                        destination = selectedDestination,
                        showAchievements = showAchievements,
                        onOpenAchievements = { showAchievements = true },
                        onBackFromAchievements = { showAchievements = false },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    )
                }
            } else {
                Row(modifier = Modifier.fillMaxSize()) {
                    RuneNavigationRail(
                        selectedDestination = selectedDestination,
                        onDestinationSelected = {
                            selectedDestination = it
                            showAchievements = false
                        },
                    )
                    RuneDestinationContent(
                        destination = selectedDestination,
                        showAchievements = showAchievements,
                        onOpenAchievements = { showAchievements = true },
                        onBackFromAchievements = { showAchievements = false },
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
    destination: RuneDestination,
    showAchievements: Boolean,
    onOpenAchievements: () -> Unit,
    onBackFromAchievements: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (showAchievements) {
        RuneAchievementsScreen(
            onBack = onBackFromAchievements,
            modifier = modifier,
        )
        return
    }
    when (destination) {
        RuneDestination.Home -> RuneHomeScreen(modifier = modifier)
        RuneDestination.Quests -> RuneQuestsScreen(modifier = modifier)
        RuneDestination.Collection -> RuneCollectionScreen(modifier = modifier)
        RuneDestination.Progression -> RuneProgressionScreen(
            onOpenAchievements = onOpenAchievements,
            modifier = modifier,
        )
        RuneDestination.Settings -> RuneSettingsScreen(modifier = modifier)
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
