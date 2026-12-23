package com.rune.companion.ui.collection

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rune.companion.R
import com.rune.companion.collection.CollectionController
import com.rune.companion.collection.CollectionEcho
import com.rune.companion.quests.DailyQuestCatalog
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneSurface
import com.rune.companion.ui.theme.RuneViolet
import java.text.DateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.FormatStyle
import java.util.Date

@Composable
fun RuneCollectionScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by CollectionController.uiState.collectAsState()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                CollectionController.refresh(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        CollectionController.refresh(context)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = "header") {
                CollectionHeader()
            }
            if (!uiState.loaded) {
                item(key = "loading") {
                    Text(
                        text = stringResource(R.string.collection_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = RuneSilver.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                item(key = "summary") {
                    CollectionSummaryCard(
                        totalEchoes = uiState.archive.totalEchoes,
                        activeDays = uiState.archive.activeDays,
                    )
                }
                if (uiState.archive.totalEchoes == 0) {
                    item(key = "empty") {
                        CollectionEmptyState()
                    }
                } else {
                    uiState.archive.days.forEach { day ->
                        item(key = "day-${day.date}") {
                            CollectionDayHeader(date = day.date)
                        }
                        items(
                            items = day.echoes,
                            key = { echo -> "echo-${echo.date}-${echo.questId}" },
                        ) { echo ->
                            CollectionEchoCard(echo = echo)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionHeader() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.nav_collection),
            style = MaterialTheme.typography.headlineMedium,
            color = RuneCyan,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.collection_subtitle),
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
    }
}

@Composable
private fun CollectionSummaryCard(
    totalEchoes: Int,
    activeDays: Int,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, RuneCyan.copy(alpha = 0.45f)),
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SummaryMetric(
                value = totalEchoes,
                label = stringResource(R.string.collection_summary_echoes_label),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(16.dp))
            SummaryMetric(
                value = activeDays,
                label = stringResource(R.string.collection_summary_days_label),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SummaryMetric(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = RuneCyan,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = RuneSilver.copy(alpha = 0.78f),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CollectionDayHeader(date: String) {
    Text(
        text = formatDate(date),
        style = MaterialTheme.typography.titleMedium,
        color = RuneCyan,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .semantics { heading() },
    )
}

@Composable
private fun CollectionEchoCard(echo: CollectionEcho) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, RuneViolet.copy(alpha = 0.42f)),
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = stringResource(questTitleRes(echo.questId)),
                style = MaterialTheme.typography.titleMedium,
                color = RuneSilver,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.collection_echo_xp_format, echo.rewardXp),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = RuneCyan,
                )
                Text(
                    text = stringResource(
                        R.string.collection_echo_time_format,
                        formatClaimTime(echo.claimedAtEpochMillis),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver.copy(alpha = 0.72f),
                )
            }
        }
    }
}

@Composable
private fun CollectionEmptyState() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, RuneViolet.copy(alpha = 0.42f)),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.collection_empty_message),
                style = MaterialTheme.typography.titleMedium,
                color = RuneSilver,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.collection_empty_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = RuneSilver.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun formatDate(date: String): String = try {
    LocalDate.parse(date).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
} catch (_: DateTimeParseException) {
    date
}

private fun formatClaimTime(epochMillis: Long): String =
    DateFormat.getTimeInstance(DateFormat.SHORT)
        .format(Date(epochMillis.coerceAtLeast(0L)))

@StringRes
private fun questTitleRes(questId: String): Int = when (questId) {
    DailyQuestCatalog.DAILY_CHECK_IN_ID -> R.string.quest_daily_check_in_title
    DailyQuestCatalog.VISIT_QUESTS_ID -> R.string.quest_visit_board_title
    DailyQuestCatalog.QUICK_BALL_READY_ID -> R.string.quest_quick_ball_title
    else -> R.string.collection_unknown_quest_title
}
