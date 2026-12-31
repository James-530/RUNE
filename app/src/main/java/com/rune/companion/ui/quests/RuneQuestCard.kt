package com.rune.companion.ui.quests

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rune.companion.R
import com.rune.companion.quests.DailyQuestCatalog
import com.rune.companion.quests.QuestPresentationItem
import com.rune.companion.quests.QuestPresentationStatus
import com.rune.companion.ui.theme.RuneAbyss
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneSurface
import com.rune.companion.ui.theme.RuneViolet

@Composable
fun RuneQuestCard(
    quest: QuestPresentationItem,
    onClaim: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val item = quest.quest
    val title = stringResource(questTitleRes(item.definition.id))
    val description = stringResource(questDescriptionRes(item.definition.id))
    val isRewardReady = quest.status == QuestPresentationStatus.REWARD_READY
    val isClaimed = quest.status == QuestPresentationStatus.CLAIMED
    val statusText = when (quest.status) {
        QuestPresentationStatus.CLAIMED -> stringResource(R.string.quest_status_claimed)
        QuestPresentationStatus.REWARD_READY -> stringResource(R.string.quest_status_completed)
        QuestPresentationStatus.IN_PROGRESS -> stringResource(R.string.quest_status_in_progress)
        QuestPresentationStatus.NOT_STARTED -> stringResource(R.string.quest_status_not_started)
    }
    val borderColor = when (quest.status) {
        QuestPresentationStatus.REWARD_READY -> RuneCyan.copy(alpha = 0.78f)
        QuestPresentationStatus.CLAIMED -> RuneViolet.copy(alpha = 0.3f)
        QuestPresentationStatus.IN_PROGRESS -> RuneCyan.copy(alpha = 0.36f)
        QuestPresentationStatus.NOT_STARTED -> RuneViolet.copy(alpha = 0.45f)
    }
    val badgeColor = when (quest.status) {
        QuestPresentationStatus.REWARD_READY -> RuneCyan
        QuestPresentationStatus.CLAIMED -> RuneViolet.copy(alpha = 0.32f)
        QuestPresentationStatus.IN_PROGRESS -> RuneCyan.copy(alpha = 0.18f)
        QuestPresentationStatus.NOT_STARTED -> RuneViolet.copy(alpha = 0.2f)
    }
    val badgeContentColor = when (quest.status) {
        QuestPresentationStatus.REWARD_READY -> RuneAbyss
        QuestPresentationStatus.CLAIMED -> RuneSilver.copy(alpha = 0.88f)
        QuestPresentationStatus.IN_PROGRESS -> RuneCyan
        QuestPresentationStatus.NOT_STARTED -> RuneSilver.copy(alpha = 0.86f)
    }
    val animatedFraction by animateFloatAsState(
        targetValue = quest.progressFraction,
        animationSpec = tween(durationMillis = 320),
        label = "questProgress",
    )
    val pulse = remember { Animatable(1f) }
    var wasCompleted by remember { mutableStateOf(item.completed) }
    var wasClaimed by remember { mutableStateOf(item.claimed) }
    LaunchedEffect(item.completed, item.claimed) {
        val becameCompleted = item.completed && !wasCompleted
        val becameClaimed = item.claimed && !wasClaimed
        wasCompleted = item.completed
        wasClaimed = item.claimed
        if (becameCompleted || becameClaimed) {
            pulse.snapTo(1f)
            pulse.animateTo(1.025f, tween(durationMillis = 120))
            pulse.animateTo(1f, tween(durationMillis = 220))
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pulse.value
                scaleY = pulse.value
            },
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = if (isClaimed) 0.72f else 0.92f),
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isClaimed) RuneSilver.copy(alpha = 0.84f) else RuneCyan,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeColor,
                    border = if (isClaimed) {
                        BorderStroke(1.dp, RuneViolet.copy(alpha = 0.55f))
                    } else {
                        null
                    },
                    tonalElevation = 0.dp,
                ) {
                    Text(
                        text = statusText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeContentColor,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = RuneSilver.copy(alpha = if (isClaimed) 0.62f else 0.82f),
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(
                        R.string.quest_progress_format,
                        quest.progress,
                        quest.target,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(
                        R.string.quest_reward_both_format,
                        quest.rewardXp,
                        quest.rewardBond,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver.copy(alpha = 0.82f),
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(8.dp))
            QuestProgressBar(progressFraction = animatedFraction)
            if (isRewardReady) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onClaim,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RuneCyan,
                        contentColor = RuneAbyss,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.quest_claim_reward),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
internal fun QuestProgressBar(
    progressFraction: Float,
    modifier: Modifier = Modifier,
) {
    val fraction = progressFraction.coerceIn(0f, 1f)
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
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(Brush.horizontalGradient(listOf(RuneViolet, RuneCyan))),
            )
        }
    }
}

@StringRes
internal fun questTitleRes(questId: String): Int = when (questId) {
    DailyQuestCatalog.DAILY_CHECK_IN_ID -> R.string.quest_daily_check_in_title
    DailyQuestCatalog.VISIT_QUESTS_ID -> R.string.quest_visit_board_title
    DailyQuestCatalog.QUICK_BALL_READY_ID -> R.string.quest_quick_ball_title
    else -> R.string.quest_unknown_title
}

@StringRes
internal fun questDescriptionRes(questId: String): Int = when (questId) {
    DailyQuestCatalog.DAILY_CHECK_IN_ID -> R.string.quest_daily_check_in_description
    DailyQuestCatalog.VISIT_QUESTS_ID -> R.string.quest_visit_board_description
    DailyQuestCatalog.QUICK_BALL_READY_ID -> R.string.quest_quick_ball_description
    else -> R.string.quest_unknown_description
}
