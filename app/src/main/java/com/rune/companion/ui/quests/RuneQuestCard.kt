package com.rune.companion.ui.quests

import androidx.annotation.StringRes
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rune.companion.R
import com.rune.companion.quests.DailyQuestCatalog
import com.rune.companion.quests.DailyQuestItem
import com.rune.companion.ui.theme.RuneAbyss
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneSurface
import com.rune.companion.ui.theme.RuneViolet

@Composable
fun RuneQuestCard(
    quest: DailyQuestItem,
    onClaim: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(questTitleRes(quest.definition.id))
    val description = stringResource(questDescriptionRes(quest.definition.id))
    val statusText = when {
        quest.claimed -> stringResource(R.string.quest_status_claimed)
        quest.completed -> stringResource(R.string.quest_status_completed)
        quest.progress > 0 -> stringResource(R.string.quest_status_in_progress)
        else -> stringResource(R.string.quest_status_not_started)
    }
    val statusColor = if (quest.completed) RuneCyan else RuneSilver.copy(alpha = 0.72f)
    val borderColor = if (quest.completed) {
        RuneCyan.copy(alpha = 0.5f)
    } else {
        RuneViolet.copy(alpha = 0.45f)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = RuneCyan,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (quest.completed) FontWeight.SemiBold else FontWeight.Normal,
                color = statusColor,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = RuneSilver.copy(alpha = 0.82f),
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(
                        R.string.quest_progress_format,
                        quest.progress,
                        quest.definition.target,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver,
                )
                Text(
                    text = stringResource(
                        R.string.quest_reward_format,
                        quest.definition.rewardXp,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver.copy(alpha = 0.78f),
                )
            }
            Spacer(Modifier.height(8.dp))
            QuestProgressBar(
                progress = quest.progress,
                target = quest.definition.target,
            )
            if (quest.completed && !quest.claimed) {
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
private fun QuestProgressBar(
    progress: Int,
    target: Int,
) {
    val fraction = if (target > 0) {
        (progress.toFloat() / target).coerceIn(0f, 1f)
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
}

@StringRes
private fun questTitleRes(questId: String): Int = when (questId) {
    DailyQuestCatalog.DAILY_CHECK_IN_ID -> R.string.quest_daily_check_in_title
    DailyQuestCatalog.VISIT_QUESTS_ID -> R.string.quest_visit_board_title
    DailyQuestCatalog.QUICK_BALL_READY_ID -> R.string.quest_quick_ball_title
    else -> R.string.quest_unknown_title
}

@StringRes
private fun questDescriptionRes(questId: String): Int = when (questId) {
    DailyQuestCatalog.DAILY_CHECK_IN_ID -> R.string.quest_daily_check_in_description
    DailyQuestCatalog.VISIT_QUESTS_ID -> R.string.quest_visit_board_description
    DailyQuestCatalog.QUICK_BALL_READY_ID -> R.string.quest_quick_ball_description
    else -> R.string.quest_unknown_description
}
