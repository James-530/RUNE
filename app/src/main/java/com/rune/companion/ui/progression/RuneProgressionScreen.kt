package com.rune.companion.ui.progression

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rune.companion.R
import com.rune.companion.progression.LevelProgress
import com.rune.companion.progression.LevelUpEvent
import com.rune.companion.progression.ProgressionController
import com.rune.companion.ui.character.RuneCharacterBehaviorRules
import com.rune.companion.ui.character.rememberRuneBehaviorController
import com.rune.companion.ui.character.rememberRuneBehaviorState
import com.rune.companion.ui.character.rememberRuneLifecycleResumed
import com.rune.companion.ui.components.RuneDialogueLine
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneSurface
import com.rune.companion.ui.theme.RuneViolet

@Composable
fun RuneProgressionScreen(
    onOpenAchievements: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by ProgressionController.uiState.collectAsState()
    val behaviorController = rememberRuneBehaviorController()
    val behaviorState by rememberRuneBehaviorState(behaviorController)
    val isResumed = rememberRuneLifecycleResumed()
    val pendingGreeting = behaviorState.pendingGreeting

    DisposableEffect(lifecycleOwner, behaviorController) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                ProgressionController.refresh(
                    context = context,
                    onBehaviorEvent = { behaviorEvent ->
                        behaviorController?.publishEvent(behaviorEvent) ?: false
                    },
                )
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(behaviorController, isResumed.value, pendingGreeting?.identity) {
        val controller = behaviorController ?: return@LaunchedEffect
        if (
            RuneCharacterBehaviorRules.shouldTriggerScreenReaction(
                isResumed = isResumed.value,
                hasPendingGreeting = pendingGreeting != null,
            )
        ) {
            controller.onProgressionVisited()
        }
    }

    LaunchedEffect(Unit) {
        ProgressionController.refresh(
            context = context,
            onBehaviorEvent = { behaviorEvent ->
                behaviorController?.publishEvent(behaviorEvent) ?: false
            },
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.nav_progression),
                style = MaterialTheme.typography.headlineMedium,
                color = RuneCyan,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.progression_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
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
            Spacer(Modifier.height(24.dp))
            RuneDialogueLine(
                dialogue = behaviorState.activeDialogue,
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
            )
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (!uiState.loaded) {
                    Text(
                        text = stringResource(R.string.progression_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = RuneSilver.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    uiState.pendingLevelUp?.let { levelUp ->
                        LevelUpBanner(
                            levelUp = levelUp,
                            onDismiss = { ProgressionController.dismissLevelUp(context) },
                        )
                    }
                    ProgressionLevelCard(progress = uiState.progress)
                    TextButton(
                        onClick = onOpenAchievements,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
                    ) {
                        Text(
                            text = stringResource(R.string.progression_view_achievements),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(
                        text = stringResource(R.string.progression_footer_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = RuneSilver.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun LevelUpBanner(
    levelUp: LevelUpEvent,
    onDismiss: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, RuneCyan.copy(alpha = 0.7f)),
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = stringResource(R.string.progression_level_up_title),
                style = MaterialTheme.typography.titleMedium,
                color = RuneCyan,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(
                    R.string.progression_level_up_message_format,
                    levelUp.newLevel,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = RuneSilver.copy(alpha = 0.9f),
            )
            Spacer(Modifier.height(4.dp))
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.End)
                    .heightIn(min = 48.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
            ) {
                Text(
                    text = stringResource(R.string.progression_dismiss),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun ProgressionLevelCard(progress: LevelProgress) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, RuneViolet.copy(alpha = 0.5f)),
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            Text(
                text = stringResource(R.string.progression_level_label),
                style = MaterialTheme.typography.titleMedium,
                color = RuneSilver.copy(alpha = 0.72f),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = progress.level.toString(),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 56.sp,
                    lineHeight = 60.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                ),
                color = RuneCyan,
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = stringResource(R.string.progression_total_xp_label),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver.copy(alpha = 0.78f),
                )
                Text(
                    text = progress.totalXp.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = RuneSilver,
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = stringResource(
                    R.string.progression_progress_format,
                    progress.xpIntoLevel,
                    progress.xpForNextLevel,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver,
            )
            Spacer(Modifier.height(8.dp))
            LevelProgressBar(
                xpIntoLevel = progress.xpIntoLevel,
                xpForNextLevel = progress.xpForNextLevel,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(
                    R.string.progression_next_level_format,
                    (progress.xpForNextLevel - progress.xpIntoLevel).coerceAtLeast(0L),
                    progress.level + 1,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver.copy(alpha = 0.72f),
            )
        }
    }
}

@Composable
private fun LevelProgressBar(
    xpIntoLevel: Long,
    xpForNextLevel: Long,
) {
    val fraction = if (xpForNextLevel > 0L) {
        (xpIntoLevel.toDouble() / xpForNextLevel.toDouble())
            .coerceIn(0.0, 1.0)
            .toFloat()
    } else {
        0f
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(RuneViolet.copy(alpha = 0.25f))
            .clearAndSetSemantics {},
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(Brush.horizontalGradient(listOf(RuneViolet, RuneCyan))),
            )
        }
    }
}
