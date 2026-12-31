package com.rune.companion.ui.quests

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rune.companion.R
import com.rune.companion.quests.DailyQuestProgressOverview
import com.rune.companion.quests.QuestClaimConfirmation
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneSurface
import com.rune.companion.ui.theme.RuneViolet

@Composable
fun RuneQuestOverviewCard(
    overview: DailyQuestProgressOverview,
    modifier: Modifier = Modifier,
) {
    val animatedFraction by animateFloatAsState(
        targetValue = overview.completionFraction,
        animationSpec = tween(durationMillis = 320),
        label = "questOverviewProgress",
    )
    val statusText = when {
        overview.allDailyQuestsClaimed ->
            stringResource(R.string.quest_overview_status_all_claimed)
        overview.allDailyQuestsCompleted ->
            stringResource(R.string.quest_overview_status_ready)
        overview.completedCount > 0 -> stringResource(
            R.string.quest_overview_status_in_progress,
            overview.remainingCount,
        )
        else -> stringResource(R.string.quest_overview_status_not_started)
    }
    val statusColor = if (overview.allDailyQuestsCompleted) {
        RuneCyan
    } else {
        RuneSilver.copy(alpha = 0.86f)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = 0.94f),
        border = BorderStroke(
            1.dp,
            if (overview.allDailyQuestsCompleted) {
                RuneCyan.copy(alpha = 0.65f)
            } else {
                RuneViolet.copy(alpha = 0.45f)
            },
        ),
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = stringResource(R.string.quest_overview_title),
                style = MaterialTheme.typography.titleMedium,
                color = RuneCyan,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = statusColor,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            Spacer(Modifier.height(10.dp))
            QuestProgressBar(progressFraction = animatedFraction)
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(
                    R.string.quest_overview_completed_format,
                    overview.completedCount,
                    overview.totalCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver,
            )
            Text(
                text = stringResource(
                    R.string.quest_overview_claimed_format,
                    overview.claimedCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver,
            )
            Text(
                text = stringResource(
                    R.string.quest_overview_ready_format,
                    overview.rewardReadyCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver,
            )
            Text(
                text = stringResource(
                    R.string.quest_overview_remaining_format,
                    overview.remainingCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver,
            )
            Text(
                text = stringResource(
                    R.string.quest_overview_xp_format,
                    overview.totalXpEarnedFromQuests,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver.copy(alpha = 0.8f),
            )
        }
    }
}

@Composable
fun RuneQuestClaimConfirmationCard(
    confirmation: QuestClaimConfirmation,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(questTitleRes(confirmation.questId))
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(16.dp),
        color = RuneSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, RuneCyan.copy(alpha = 0.65f)),
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = stringResource(
                    R.string.quest_claim_confirmation_title_format,
                    title,
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = RuneCyan,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(
                    R.string.quest_claim_confirmation_reward_format,
                    confirmation.rewardXp,
                    confirmation.rewardBond,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver,
            )
            if (confirmation.multipleClaimsToday) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        R.string.quest_claim_confirmation_multiple_format,
                        confirmation.claimedCountToday,
                        confirmation.totalQuestsToday,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver.copy(alpha = 0.82f),
                )
            }
            if (confirmation.allDailyQuestsClaimed) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.quest_claim_all_complete),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = RuneCyan,
                )
            }
        }
    }
}
