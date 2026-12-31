package com.rune.companion.ui.rituals

import androidx.annotation.StringRes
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
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rune.companion.R
import com.rune.companion.behavior.RuneDialogue
import com.rune.companion.rituals.DailyRitualCompletionResult
import com.rune.companion.rituals.DailyRitualController
import com.rune.companion.rituals.DailyRitualId
import com.rune.companion.rituals.DailyRitualItem
import com.rune.companion.rituals.DailyRitualUiState
import com.rune.companion.rituals.dailyRitualDialogue
import com.rune.companion.ui.character.rememberRuneBehaviorController
import com.rune.companion.ui.character.rememberRuneBehaviorState
import com.rune.companion.ui.components.RuneDialogueLine
import com.rune.companion.ui.theme.RuneAbyss
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneSurface
import com.rune.companion.ui.theme.RuneViolet

@Composable
fun RuneDailyRitualsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by DailyRitualController.uiState.collectAsState()
    val behaviorController = rememberRuneBehaviorController()
    val behaviorState by rememberRuneBehaviorState(behaviorController)
    var reflectionOpen by remember { mutableStateOf(false) }
    var lastCompleted by remember { mutableStateOf<DailyRitualId?>(null) }

    LaunchedEffect(Unit) {
        DailyRitualController.refresh(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                DailyRitualController.refresh(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val completeRitual: (DailyRitualId) -> Unit = { ritualId ->
        val result = DailyRitualController.complete(
            context = context,
            ritualId = ritualId,
            onBehaviorEvent = { behaviorEvent ->
                behaviorController?.publishEvent(behaviorEvent) ?: false
            },
        )
        if (result == DailyRitualCompletionResult.COMPLETED) {
            lastCompleted = ritualId
            if (ritualId == DailyRitualId.DAILY_REFLECTION) {
                reflectionOpen = false
            }
        }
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
                text = stringResource(R.string.daily_rituals_title),
                style = MaterialTheme.typography.headlineMedium,
                color = RuneCyan,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.daily_rituals_subtitle),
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
            Spacer(Modifier.height(16.dp))

            val dialogue = behaviorState.activeDialogue
                ?: lastCompleted?.let { dailyRitualDialogue(it) }
                ?: if (uiState.allComplete) RuneDialogue.RitualAllComplete else null
            if (dialogue != null) {
                RuneDialogueLine(
                    dialogue = dialogue,
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            } else {
                Text(
                    text = stringResource(R.string.daily_rituals_quiet_prompt),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                )
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                TextButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.Start)
                        .heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
                ) {
                    Text(
                        text = stringResource(R.string.daily_rituals_back),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                if (!uiState.loaded) {
                    Text(
                        text = stringResource(R.string.daily_rituals_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = RuneSilver.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    RitualProgressCard(uiState = uiState, lastCompleted = lastCompleted)
                    if (uiState.allComplete) {
                        AllRitualsCompleteAcknowledgement()
                    }
                    val primaryRitualId = uiState.items
                        .firstOrNull { !it.completed }
                        ?.definition
                    uiState.items.forEach { item ->
                        RitualCard(
                            item = item,
                            isPrimaryAction = item.definition == primaryRitualId,
                            reflectionOpen = reflectionOpen &&
                                item.definition == DailyRitualId.DAILY_REFLECTION,
                            onComplete = { completeRitual(item.definition) },
                            onToggleReflection = { reflectionOpen = !reflectionOpen },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RitualProgressCard(
    uiState: DailyRitualUiState,
    lastCompleted: DailyRitualId?,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, RuneViolet.copy(alpha = 0.5f)),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(
                    R.string.daily_rituals_progress_format,
                    uiState.completedCount,
                    uiState.totalCount,
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = RuneCyan,
                modifier = Modifier.semantics { heading() },
            )
            val fraction = if (uiState.totalCount > 0) {
                (uiState.completedCount.toFloat() / uiState.totalCount.toFloat())
                    .coerceIn(0f, 1f)
            } else {
                0f
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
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
            lastCompleted?.let { ritualId ->
                Text(
                    text = stringResource(
                        R.string.daily_rituals_completed_ack_format,
                        stringResource(ritualTitleRes(ritualId)),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = RuneCyan.copy(alpha = 0.9f),
                )
            }
            Text(
                text = stringResource(R.string.daily_rituals_reward_note),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver.copy(alpha = 0.76f),
            )
        }
    }
}

@Composable
private fun AllRitualsCompleteAcknowledgement() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, RuneCyan.copy(alpha = 0.7f)),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.daily_rituals_all_complete_title),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = RuneCyan,
            )
            Text(
                text = stringResource(R.string.daily_rituals_all_complete_message),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver.copy(alpha = 0.9f),
            )
        }
    }
}

@Composable
private fun RitualCard(
    item: DailyRitualItem,
    isPrimaryAction: Boolean,
    reflectionOpen: Boolean,
    onComplete: () -> Unit,
    onToggleReflection: () -> Unit,
) {
    val ritualId = item.definition
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = 0.9f),
        border = BorderStroke(
            1.dp,
            if (item.completed) RuneCyan.copy(alpha = 0.7f) else RuneViolet.copy(alpha = 0.45f),
        ),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(ritualTitleRes(ritualId)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (item.completed) RuneCyan else RuneSilver,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                Text(
                    text = stringResource(
                        if (item.completed) {
                            R.string.daily_rituals_status_complete
                        } else {
                            R.string.daily_rituals_status_available
                        },
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (item.completed) RuneCyan else RuneSilver.copy(alpha = 0.78f),
                )
            }
            Text(
                text = stringResource(ritualDescriptionRes(ritualId)),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver.copy(alpha = 0.82f),
            )
            if (!item.completed) {
                if (ritualId == DailyRitualId.DAILY_REFLECTION && reflectionOpen) {
                    ReflectionPrompt(onComplete = onComplete, onCancel = onToggleReflection)
                } else {
                    val actionLabel = stringResource(ritualActionRes(ritualId))
                    val onClick = if (ritualId == DailyRitualId.DAILY_REFLECTION) {
                        onToggleReflection
                    } else {
                        onComplete
                    }
                    if (isPrimaryAction) {
                        Button(
                            onClick = onClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RuneCyan,
                                contentColor = RuneAbyss,
                            ),
                        ) {
                            Text(
                                text = actionLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    } else {
                        TextButton(
                            onClick = onClick,
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
                        ) {
                            Text(
                                text = actionLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReflectionPrompt(
    onComplete: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.daily_rituals_reflection_prompt),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = RuneSilver,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(
                R.string.daily_rituals_reflection_calm,
                R.string.daily_rituals_reflection_curious,
                R.string.daily_rituals_reflection_tired,
            ).forEach { labelRes ->
                TextButton(
                    onClick = onComplete,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
                ) {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
        TextButton(
            onClick = onCancel,
            modifier = Modifier.heightIn(min = 48.dp),
            colors = ButtonDefaults.textButtonColors(
                contentColor = RuneSilver.copy(alpha = 0.82f),
            ),
        ) {
            Text(
                text = stringResource(R.string.daily_rituals_reflection_cancel),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@StringRes
private fun ritualTitleRes(ritualId: DailyRitualId): Int = when (ritualId) {
    DailyRitualId.MORNING_GREETING -> R.string.daily_rituals_morning_title
    DailyRitualId.MOMENT_TOGETHER -> R.string.daily_rituals_moment_title
    DailyRitualId.DAILY_REFLECTION -> R.string.daily_rituals_reflection_title
}

@StringRes
private fun ritualDescriptionRes(ritualId: DailyRitualId): Int = when (ritualId) {
    DailyRitualId.MORNING_GREETING -> R.string.daily_rituals_morning_description
    DailyRitualId.MOMENT_TOGETHER -> R.string.daily_rituals_moment_description
    DailyRitualId.DAILY_REFLECTION -> R.string.daily_rituals_reflection_description
}

@StringRes
private fun ritualActionRes(ritualId: DailyRitualId): Int = when (ritualId) {
    DailyRitualId.MORNING_GREETING -> R.string.daily_rituals_morning_action
    DailyRitualId.MOMENT_TOGETHER -> R.string.daily_rituals_moment_action
    DailyRitualId.DAILY_REFLECTION -> R.string.daily_rituals_reflection_action
}
