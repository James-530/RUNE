package com.rune.companion.ui.home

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rune.companion.R
import com.rune.companion.bond.BondController
import com.rune.companion.bond.BondProgress
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneSurface
import com.rune.companion.ui.theme.RuneViolet

@Composable
fun RuneBondCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val uiState by BondController.uiState.collectAsState()

    Column(
        modifier = modifier
            .widthIn(max = 480.dp)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!uiState.loaded) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = RuneSurface.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, RuneViolet.copy(alpha = 0.45f)),
                tonalElevation = 0.dp,
            ) {
                Text(
                    text = stringResource(R.string.bond_loading),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver.copy(alpha = 0.78f),
                    modifier = Modifier.padding(14.dp),
                )
            }
            return@Column
        }

        uiState.pendingMilestoneLevel?.let { level ->
            BondMilestoneBanner(
                level = level,
                onDismiss = { BondController.dismissMilestone(context) },
            )
        }
        BondSummaryCard(progress = uiState.progress)
    }
}

@Composable
private fun BondMilestoneBanner(
    level: Int,
    onDismiss: () -> Unit,
) {
    val title = stringResource(bondLevelTitleRes(level))
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, RuneCyan.copy(alpha = 0.7f)),
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.bond_milestone_message_format, title),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = RuneCyan,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(bondLevelDescriptionRes(level)),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver.copy(alpha = 0.9f),
                )
                Text(
                    text = stringResource(R.string.bond_milestone_reward_format),
                    style = MaterialTheme.typography.labelSmall,
                    color = RuneCyan.copy(alpha = 0.82f),
                )
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
            ) {
                Text(
                    text = stringResource(R.string.bond_milestone_dismiss),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun BondSummaryCard(progress: BondProgress) {
    val levelTitle = stringResource(bondLevelTitleRes(progress.level))
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, RuneViolet.copy(alpha = 0.5f)),
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        R.string.bond_level_format,
                        progress.level,
                        levelTitle,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = RuneCyan,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.bond_total_format, progress.totalPoints),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver.copy(alpha = 0.82f),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(bondLevelDescriptionRes(progress.level)),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver.copy(alpha = 0.88f),
            )
            val nextThreshold = progress.nextThreshold
            if (nextThreshold != null) {
                Spacer(Modifier.height(8.dp))
                BondProgressBar(progress = progress, nextThreshold = nextThreshold)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        R.string.bond_progress_next_format,
                        progress.pointsForNextLevel,
                        stringResource(bondLevelTitleRes(progress.level + 1)),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver.copy(alpha = 0.76f),
                )
            } else {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.bond_progress_max),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver.copy(alpha = 0.76f),
                )
            }
        }
    }
}

@Composable
private fun BondProgressBar(
    progress: BondProgress,
    nextThreshold: Long,
) {
    val levelSpan = (nextThreshold - progress.levelThreshold).coerceAtLeast(1L)
    val fraction = (progress.pointsIntoLevel.toDouble() / levelSpan.toDouble())
        .coerceIn(0.0, 1.0)
        .toFloat()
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
private fun bondLevelTitleRes(level: Int): Int = when (level) {
    1 -> R.string.bond_level_name_1
    2 -> R.string.bond_level_name_2
    3 -> R.string.bond_level_name_3
    4 -> R.string.bond_level_name_4
    else -> R.string.bond_level_name_5
}

@StringRes
private fun bondLevelDescriptionRes(level: Int): Int = when (level) {
    1 -> R.string.bond_level_desc_1
    2 -> R.string.bond_level_desc_2
    3 -> R.string.bond_level_desc_3
    4 -> R.string.bond_level_desc_4
    else -> R.string.bond_level_desc_5
}
