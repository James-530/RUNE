package com.rune.companion.ui.home

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rune.companion.R
import com.rune.companion.ambient.AmbientController
import com.rune.companion.ambient.AmbientEngine
import com.rune.companion.behavior.RuneAwarenessCue
import com.rune.companion.behavior.RuneAwarenessDates
import com.rune.companion.behavior.RuneAwarenessEngine
import com.rune.companion.behavior.RuneAwarenessExpressions
import com.rune.companion.behavior.RuneBehaviorEvent
import com.rune.companion.behavior.RuneBehaviorEventType
import com.rune.companion.bond.BondController
import com.rune.companion.customization.CustomizationController
import com.rune.companion.dashboard.DailyOverview
import com.rune.companion.dashboard.DailyOverviewEngine
import com.rune.companion.dashboard.HomeGreetingEngine
import com.rune.companion.dashboard.PendingActivityType
import com.rune.companion.progression.ProgressionController
import com.rune.companion.quests.QuestController
import com.rune.companion.rituals.DailyRitualController
import com.rune.companion.ui.character.RuneCharacterBehaviorRules
import com.rune.companion.ui.character.RuneCharacterStage
import com.rune.companion.ui.character.rememberRuneBehaviorController
import com.rune.companion.ui.character.rememberRuneBehaviorState
import com.rune.companion.ui.character.rememberRuneCharacterAssets
import com.rune.companion.ui.character.rememberRuneLifecycleResumed
import com.rune.companion.ui.components.RuneBackdrop
import com.rune.companion.ui.components.RuneDialogueLine
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneSurface
import com.rune.companion.ui.theme.RuneTheme
import com.rune.companion.ui.theme.RuneViolet
import java.time.LocalDateTime
import kotlinx.coroutines.delay

@Composable
fun RuneHomeScreen(
    modifier: Modifier = Modifier,
    onOpenCustomization: () -> Unit = {},
    onOpenDailyRituals: () -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val customizationState by CustomizationController.uiState.collectAsState()
    val questState by QuestController.uiState.collectAsState()
    val ritualState by DailyRitualController.uiState.collectAsState()
    val bondState by BondController.uiState.collectAsState()
    val progressionState by ProgressionController.uiState.collectAsState()
    val ambientState by AmbientController.uiState.collectAsState()
    val ambientSettings = ambientState.settings
    val behaviorController = rememberRuneBehaviorController()
    val behaviorState by rememberRuneBehaviorState(behaviorController)
    val characterAssets = rememberRuneCharacterAssets()
    val isResumed = rememberRuneLifecycleResumed()
    var interactionCount by remember { mutableIntStateOf(0) }
    var awarenessCue by remember { mutableStateOf<RuneAwarenessCue?>(null) }
    var rotationSeed by remember { mutableIntStateOf(HomeGreetingEngine.currentRotationSeed()) }
    var menuVisible by rememberSaveable { mutableStateOf(true) }
    val activeReaction = behaviorState.activeReaction
    val activeDialogue = behaviorState.activeDialogue
    val pendingGreeting = behaviorState.pendingGreeting
    val idleMomentEligible = RuneCharacterBehaviorRules.isIdleMomentEligible(
        // HomeScreen leaves composition when another destination or secondary screen is shown.
        isVisible = true,
        isResumed = isResumed.value,
        hasCharacter = characterAssets.hasCharacter,
        hasActiveReaction = activeReaction != null,
        hasPendingGreeting = pendingGreeting != null,
        ambientEnabled = ambientSettings.enabled,
    )
    val overview = remember(questState, ritualState, bondState, progressionState) {
        DailyOverviewEngine.build(
            quests = questState,
            rituals = ritualState,
            bond = bondState,
            progression = progressionState,
        )
    }
    val greeting = remember(overview, rotationSeed) {
        HomeGreetingEngine.resolve(overview, rotationSeed)
    }

    LaunchedEffect(
        behaviorController,
        isResumed.value,
        pendingGreeting?.identity,
    ) {
        val controller = behaviorController ?: return@LaunchedEffect
        if (
            RuneCharacterBehaviorRules.shouldTriggerScreenReaction(
                isResumed = isResumed.value,
                hasPendingGreeting = pendingGreeting != null,
            )
        ) {
            controller.onHomeOpened()
        }
    }

    LaunchedEffect(
        behaviorController,
        idleMomentEligible,
        interactionCount,
        activeReaction,
        pendingGreeting?.identity,
        ambientSettings,
    ) {
        val controller = behaviorController ?: return@LaunchedEffect
        if (!idleMomentEligible) {
            controller.resetIdleMomentEligibility()
            return@LaunchedEffect
        }
        try {
            val remainingMs = controller.idleMomentDelayRemainingMs(isEligible = true)
                ?: return@LaunchedEffect
            if (remainingMs > 0L) delay(remainingMs)
            controller.publishIdleMoment(isEligible = true)
        } finally {
            controller.resetIdleMomentEligibility()
        }
    }

    LaunchedEffect(Unit) {
        AmbientController.refresh(context)
        QuestController.refresh(context)
        ProgressionController.refresh(
            context = context,
            onBehaviorEvent = { behaviorEvent ->
                behaviorController?.publishEvent(behaviorEvent) ?: false
            },
        )
        DailyRitualController.refresh(context)
        BondController.refresh(
            context = context,
            onBehaviorEvent = { behaviorEvent ->
                behaviorController?.publishEvent(behaviorEvent) ?: false
            },
        )
        CustomizationController.refresh(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                AmbientController.refresh(context)
                QuestController.refresh(context)
                rotationSeed = HomeGreetingEngine.currentRotationSeed()
                val now = LocalDateTime.now()
                awarenessCue = RuneAwarenessEngine.resolveCue(
                    localHour = now.hour,
                    calendarDaysAway = RuneAwarenessDates.calendarDaysAway(
                        previousVisitDate = BondController.previousVisitDate,
                        today = now.toLocalDate(),
                    ),
                    unclaimedQuestCount = QuestController.uiState.value.quests.count { !it.claimed },
                )
                awarenessCue?.let { cue ->
                    val expression = RuneAwarenessExpressions.expressionFor(cue.type)
                    if (
                        expression != null &&
                        behaviorController?.state?.value?.pendingGreeting == null
                    ) {
                        behaviorController?.publishEvent(
                            RuneBehaviorEvent(
                                type = RuneBehaviorEventType.AwarenessMoment,
                                identity = "awareness-${cue.type.name}-${now.toLocalDate()}",
                                expression = expression,
                            ),
                        )
                    }
                }
                ProgressionController.refresh(
                    context = context,
                    onBehaviorEvent = { behaviorEvent ->
                        behaviorController?.publishEvent(behaviorEvent) ?: false
                    },
                )
                DailyRitualController.refresh(context)
                BondController.refresh(
                    context = context,
                    onBehaviorEvent = { behaviorEvent ->
                        behaviorController?.publishEvent(behaviorEvent) ?: false
                    },
                )
                CustomizationController.refresh(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
    ) {
        if (characterAssets.hasCharacter) {
            RuneCharacterStage(
                body = characterAssets.body,
                renderMode = characterAssets.mode,
                modifier = Modifier.fillMaxSize(),
                idleFrames = characterAssets.idleFrames,
                equippedCosmetics = customizationState.equipped,
                onInteractionAccepted = {
                    interactionCount += 1
                    behaviorController?.resetIdleMomentEligibility()
                    behaviorController?.onRuneTapped()
                    BondController.recordInteraction(
                        context = context,
                        onBehaviorEvent = { behaviorEvent ->
                            behaviorController?.publishEvent(behaviorEvent) ?: false
                        },
                    )
                },
                behaviorState = behaviorState,
                onConsumeGreeting = { eligible ->
                    behaviorController?.consumePendingGreeting(eligible)
                },
                ambientMotionScale = if (isResumed.value) {
                    AmbientEngine.motionScale(ambientSettings)
                } else {
                    0f
                },
            )
        } else {
            FoundationContent(modifier = Modifier.fillMaxSize())
        }
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HomeMenuToggleButton(
                    menuVisible = menuVisible,
                    onToggle = { menuVisible = !menuVisible },
                )
            }
            if (menuVisible) {
                Spacer(Modifier.height(4.dp))
                DailyOverviewCard(overview = overview)
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when {
                activeDialogue != null -> {
                    RuneDialogueLine(
                        dialogue = activeDialogue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                HomeGreetingEngine.shouldPreferAwareness(awarenessCue) -> {
                    RuneAwarenessLine(
                        cue = awarenessCue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                overview.anyLoaded -> {
                    RuneDialogueLine(
                        dialogue = greeting.dialogue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            RuneBondCard(modifier = Modifier.fillMaxWidth())
            if (menuVisible) {
                HomeQuickNavigation(
                    onOpenDailyRituals = onOpenDailyRituals,
                    onOpenCustomization = onOpenCustomization,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun HomeMenuToggleButton(
    menuVisible: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(
        if (menuVisible) R.string.home_menu_hide else R.string.home_menu_show,
    )
    Surface(
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(24.dp),
        color = RuneSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, RuneCyan.copy(alpha = 0.55f)),
        tonalElevation = 0.dp,
    ) {
        TextButton(
            onClick = onToggle,
            modifier = Modifier.heightIn(min = 48.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DailyOverviewCard(
    overview: DailyOverview,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, RuneViolet.copy(alpha = 0.5f)),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.home_today_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = RuneCyan,
                    modifier = Modifier.semantics { heading() },
                )
                if (overview.anyLoaded) {
                    Text(
                        text = stringResource(
                            R.string.home_overview_progress_format,
                            overview.completedActivities,
                            overview.totalActivities,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = RuneSilver.copy(alpha = 0.82f),
                    )
                }
            }
            if (!overview.anyLoaded) {
                Text(
                    text = stringResource(R.string.home_overview_loading),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver.copy(alpha = 0.78f),
                )
            } else {
                HomeProgressBar(fraction = overview.overallFraction)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    OverviewMetric(
                        label = stringResource(R.string.home_overview_quests_label),
                        value = stringResource(
                            R.string.home_overview_count_format,
                            overview.questsCompleted,
                            overview.questsTotal,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    OverviewMetric(
                        label = stringResource(R.string.home_overview_rituals_label),
                        value = stringResource(
                            R.string.home_overview_count_format,
                            overview.ritualsCompleted,
                            overview.ritualsTotal,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    OverviewMetric(
                        label = stringResource(R.string.home_overview_bond_label),
                        value = stringResource(
                            R.string.home_overview_level_format,
                            overview.bondLevel,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    OverviewMetric(
                        label = stringResource(R.string.home_overview_player_label),
                        value = stringResource(
                            R.string.home_overview_level_format,
                            overview.playerLevel,
                        ),
                        caption = if (overview.progressionLoaded) {
                            stringResource(
                                R.string.home_overview_player_xp_format,
                                overview.xpIntoLevel,
                                overview.xpForNextLevel,
                            )
                        } else {
                            null
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (overview.pendingActivities.isNotEmpty()) {
                    val pendingParts = mutableListOf<String>()
                    for (activity in overview.pendingActivities) {
                        pendingParts += when (activity.type) {
                            PendingActivityType.LEVEL_UP_AVAILABLE -> {
                                stringResource(R.string.home_overview_pending_level_up)
                            }

                            PendingActivityType.QUEST_REWARDS_READY -> {
                                stringResource(
                                    R.string.home_overview_pending_quest_rewards,
                                    activity.count,
                                )
                            }

                            PendingActivityType.QUESTS_REMAINING -> {
                                stringResource(
                                    R.string.home_overview_pending_quests,
                                    activity.count,
                                )
                            }

                            PendingActivityType.RITUALS_REMAINING -> {
                                stringResource(
                                    R.string.home_overview_pending_rituals,
                                    activity.count,
                                )
                            }
                        }
                    }
                    val highlightPending = overview.levelUpAvailable ||
                        overview.questsReadyToClaim > 0
                    Text(
                        text = pendingParts.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (highlightPending) {
                            RuneCyan.copy(alpha = 0.9f)
                        } else {
                            RuneSilver.copy(alpha = 0.78f)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun OverviewMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = RuneSilver.copy(alpha = 0.7f),
            maxLines = 1,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = RuneCyan,
            maxLines = 1,
        )
        if (caption != null) {
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = RuneSilver.copy(alpha = 0.72f),
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun HomeProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(RuneViolet.copy(alpha = 0.25f))
            .clearAndSetSemantics {},
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(Brush.horizontalGradient(listOf(RuneViolet, RuneCyan))),
            )
        }
    }
}

@Composable
private fun HomeQuickNavigation(
    onOpenDailyRituals: () -> Unit,
    onOpenCustomization: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, RuneViolet.copy(alpha = 0.42f)),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            Text(
                text = stringResource(R.string.home_quick_nav_title),
                style = MaterialTheme.typography.labelSmall,
                color = RuneSilver.copy(alpha = 0.68f),
                modifier = Modifier
                    .padding(start = 8.dp, top = 4.dp)
                    .semantics { heading() },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuickNavButton(
                    labelRes = R.string.home_quick_rituals,
                    onClick = onOpenDailyRituals,
                    modifier = Modifier.weight(1f),
                )
                QuickNavButton(
                    labelRes = R.string.home_quick_customization,
                    onClick = onOpenCustomization,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun QuickNavButton(
    @StringRes labelRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun FoundationContent(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayLarge,
                color = RuneCyan,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.titleMedium,
                color = RuneSilver,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, RuneViolet, RuneCyan, Color.Transparent),
                        ),
                    ),
            )
            Spacer(Modifier.height(28.dp))
            Text(
                text = stringResource(R.string.foundation_status),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF060818, widthDp = 360, heightDp = 800)
@Composable
private fun RuneHomeScreenPreview() {
    RuneTheme {
        RuneBackdrop {
            RuneHomeScreen()
        }
    }
}
