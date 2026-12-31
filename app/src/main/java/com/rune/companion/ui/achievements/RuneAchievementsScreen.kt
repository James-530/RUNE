package com.rune.companion.ui.achievements

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rune.companion.R
import com.rune.companion.achievements.AchievementCatalog
import com.rune.companion.achievements.AchievementController
import com.rune.companion.achievements.AchievementItem
import com.rune.companion.achievements.AchievementMetric
import com.rune.companion.ui.character.rememberRuneBehaviorController
import com.rune.companion.ui.character.rememberRuneBehaviorState
import com.rune.companion.ui.components.RuneDialogueLine
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneSurface
import com.rune.companion.ui.theme.RuneViolet

@Composable
fun RuneAchievementsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by AchievementController.uiState.collectAsState()
    val behaviorController = rememberRuneBehaviorController()
    val behaviorState by rememberRuneBehaviorState(behaviorController)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                AchievementController.refresh(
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
                text = stringResource(R.string.achievements_title),
                style = MaterialTheme.typography.headlineMedium,
                color = RuneCyan,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.achievements_subtitle),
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
                TextButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.Start)
                        .heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
                ) {
                    Text(
                        text = stringResource(R.string.achievements_back),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (!uiState.loaded) {
                    Text(
                        text = stringResource(R.string.achievements_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = RuneSilver.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    AchievementSummaryCard(
                        unlockedCount = uiState.unlockedCount,
                        totalCount = uiState.totalCount,
                    )
                    uiState.items.forEach { item ->
                        AchievementCard(item = item)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AchievementSummaryCard(
    unlockedCount: Int,
    totalCount: Int,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, RuneCyan.copy(alpha = 0.45f)),
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            Text(
                text = stringResource(
                    R.string.achievements_summary_format,
                    unlockedCount,
                    totalCount,
                ),
                style = MaterialTheme.typography.titleMedium,
                color = RuneSilver,
            )
            Spacer(Modifier.height(12.dp))
            AchievementProgressBar(
                current = unlockedCount,
                target = totalCount,
            )
        }
    }
}

@Composable
private fun AchievementCard(item: AchievementItem) {
    val unlocked = item.unlocked
    val borderColor = if (unlocked) {
        RuneCyan.copy(alpha = 0.7f)
    } else {
        RuneViolet.copy(alpha = 0.42f)
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = achievementTitle(item.definition.id),
                style = MaterialTheme.typography.titleMedium,
                color = RuneSilver,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(
                    if (unlocked) {
                        R.string.achievement_status_unlocked
                    } else {
                        R.string.achievement_status_locked
                    },
                ),
                style = MaterialTheme.typography.labelLarge,
                color = if (unlocked) RuneCyan else RuneSilver.copy(alpha = 0.68f),
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = achievementDescription(item.definition.id),
                style = MaterialTheme.typography.bodyMedium,
                color = RuneSilver.copy(alpha = 0.84f),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = achievementProgressText(item),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver.copy(alpha = 0.8f),
            )
            Spacer(Modifier.height(8.dp))
            AchievementProgressBar(
                current = item.current,
                target = item.definition.target,
            )
        }
    }
}

@Composable
private fun achievementProgressText(item: AchievementItem): String {
    val usesDays = item.definition.metric == AchievementMetric.DAILY_CHECK_IN_DAYS ||
        item.definition.metric == AchievementMetric.ACTIVE_QUEST_DAYS
    return if (usesDays) {
        stringResource(
            R.string.achievement_progress_days_format,
            item.current,
            item.definition.target,
        )
    } else {
        stringResource(
            R.string.achievement_progress_count_format,
            item.current,
            item.definition.target,
        )
    }
}

@Composable
private fun achievementTitle(id: String): String = when (id) {
    AchievementCatalog.FIRST_STEPS_ID -> stringResource(R.string.achievement_first_steps_title)
    AchievementCatalog.DEDICATED_ID -> stringResource(R.string.achievement_dedicated_title)
    AchievementCatalog.RISING_STAR_ID -> stringResource(R.string.achievement_rising_star_title)
    AchievementCatalog.QUEST_MASTER_ID -> stringResource(R.string.achievement_quest_master_title)
    AchievementCatalog.CONSISTENT_ID -> stringResource(R.string.achievement_consistent_title)
    else -> stringResource(R.string.achievement_unknown_title)
}

@Composable
private fun achievementDescription(id: String): String = when (id) {
    AchievementCatalog.FIRST_STEPS_ID -> stringResource(R.string.achievement_first_steps_description)
    AchievementCatalog.DEDICATED_ID -> stringResource(R.string.achievement_dedicated_description)
    AchievementCatalog.RISING_STAR_ID -> stringResource(R.string.achievement_rising_star_description)
    AchievementCatalog.QUEST_MASTER_ID -> stringResource(R.string.achievement_quest_master_description)
    AchievementCatalog.CONSISTENT_ID -> stringResource(R.string.achievement_consistent_description)
    else -> stringResource(R.string.achievement_unknown_description)
}

@Composable
private fun AchievementProgressBar(
    current: Int,
    target: Int,
) {
    val fraction = if (target > 0) {
        (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)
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
