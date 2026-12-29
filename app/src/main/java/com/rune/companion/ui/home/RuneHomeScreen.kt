package com.rune.companion.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rune.companion.R
import com.rune.companion.behavior.RuneAwarenessCue
import com.rune.companion.behavior.RuneAwarenessDates
import com.rune.companion.behavior.RuneAwarenessEngine
import com.rune.companion.behavior.RuneAwarenessExpressions
import com.rune.companion.behavior.RuneBehaviorEvent
import com.rune.companion.behavior.RuneBehaviorEventType
import com.rune.companion.bond.BondController
import com.rune.companion.customization.CustomizationController
import com.rune.companion.quests.QuestController
import com.rune.companion.ui.character.RuneCharacterBehaviorRules
import com.rune.companion.ui.character.RuneCharacterStage
import com.rune.companion.ui.character.rememberRuneBehaviorController
import com.rune.companion.ui.character.rememberRuneBehaviorState
import com.rune.companion.ui.character.rememberRuneCharacterAssets
import com.rune.companion.ui.character.rememberRuneLifecycleResumed
import com.rune.companion.ui.components.RuneBackdrop
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneTheme
import com.rune.companion.ui.theme.RuneViolet
import java.time.LocalDateTime
import kotlinx.coroutines.delay

@Composable
fun RuneHomeScreen(
    modifier: Modifier = Modifier,
    onOpenCustomization: () -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val customizationState by CustomizationController.uiState.collectAsState()
    val behaviorController = rememberRuneBehaviorController()
    val behaviorState by rememberRuneBehaviorState(behaviorController)
    val characterAssets = rememberRuneCharacterAssets()
    val isResumed = rememberRuneLifecycleResumed()
    var interactionCount by remember { mutableIntStateOf(0) }
    var awarenessCue by remember { mutableStateOf<RuneAwarenessCue?>(null) }
    val activeReaction = behaviorState.activeReaction
    val pendingGreeting = behaviorState.pendingGreeting
    val idleMomentEligible = RuneCharacterBehaviorRules.isIdleMomentEligible(
        // HomeScreen leaves composition when another destination or secondary screen is shown.
        isVisible = true,
        isResumed = isResumed.value,
        hasCharacter = characterAssets.hasCharacter,
        hasActiveReaction = activeReaction != null,
        hasPendingGreeting = pendingGreeting != null,
    )

    LaunchedEffect(
        behaviorController,
        idleMomentEligible,
        interactionCount,
        activeReaction,
        pendingGreeting?.identity,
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

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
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
            )
        } else {
            FoundationContent(modifier = Modifier.fillMaxSize())
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RuneAwarenessLine(
                cue = awarenessCue,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
            RuneBondCard(modifier = Modifier.fillMaxWidth())
            TextButton(
                onClick = onOpenCustomization,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
            ) {
                Text(
                    text = stringResource(R.string.customization_home_entry),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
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
