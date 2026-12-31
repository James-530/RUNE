package com.rune.companion.ui.collection

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rune.companion.R
import com.rune.companion.memory.EchoArchiveController
import com.rune.companion.memory.EchoArchiveEngine
import com.rune.companion.memory.MemoryArchive
import com.rune.companion.memory.MemoryCategory
import com.rune.companion.memory.MemoryEntry
import com.rune.companion.ui.character.RuneCharacterBehaviorRules
import com.rune.companion.ui.character.rememberRuneBehaviorController
import com.rune.companion.ui.character.rememberRuneBehaviorState
import com.rune.companion.ui.character.rememberRuneLifecycleResumed
import com.rune.companion.ui.components.RuneDialogueLine
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneSurface
import com.rune.companion.ui.theme.RuneViolet
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.FormatStyle

@Composable
fun RuneCollectionScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by EchoArchiveController.uiState.collectAsState()
    val behaviorController = rememberRuneBehaviorController()
    val behaviorState by rememberRuneBehaviorState(behaviorController)
    val isResumed = rememberRuneLifecycleResumed()
    val pendingGreeting = behaviorState.pendingGreeting
    var selectedCategory by remember { mutableStateOf<MemoryCategory?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                EchoArchiveController.refresh(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        EchoArchiveController.refresh(context)
    }

    LaunchedEffect(behaviorController, isResumed.value, pendingGreeting?.identity) {
        val controller = behaviorController ?: return@LaunchedEffect
        if (
            RuneCharacterBehaviorRules.shouldTriggerScreenReaction(
                isResumed = isResumed.value,
                hasPendingGreeting = pendingGreeting != null,
            )
        ) {
            controller.onCollectionOpened()
        }
    }

    val filteredArchive = remember(uiState.archive, selectedCategory) {
        EchoArchiveEngine.filterArchive(uiState.archive, selectedCategory)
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
            val dialogue = behaviorState.activeDialogue
            if (dialogue != null) {
                item(key = "dialogue") {
                    RuneDialogueLine(
                        dialogue = dialogue,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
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
                        totalMemories = uiState.archive.totalCount,
                        importantCount = uiState.archive.importantCount,
                        activeDays = uiState.archive.activeDays,
                    )
                }
                if (uiState.archive.totalCount == 0) {
                    item(key = "empty") {
                        ArchiveEmptyState(
                            titleRes = R.string.collection_empty_message,
                            hintRes = R.string.collection_empty_hint,
                        )
                    }
                } else {
                    item(key = "filters") {
                        CategoryFilterRow(
                            archive = uiState.archive,
                            selectedCategory = selectedCategory,
                            onSelect = { category -> selectedCategory = category },
                        )
                    }
                    if (filteredArchive.totalCount == 0) {
                        val category = selectedCategory
                        item(key = "category-empty-${category?.key ?: "all"}") {
                            ArchiveEmptyState(
                                titleRes = categoryEmptyTitleRes(category),
                                hintRes = categoryEmptyHintRes(category),
                            )
                        }
                    } else {
                        filteredArchive.days.forEach { day ->
                            item(key = "day-${day.date}") {
                                MemoryDayHeader(date = day.date)
                            }
                            items(
                                items = day.memories,
                                key = { memory -> "memory-${memory.id}" },
                            ) { memory ->
                                MemoryCard(memory = memory)
                            }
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
            text = stringResource(R.string.collection_title),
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
    totalMemories: Int,
    importantCount: Int,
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
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SummaryMetric(
                value = totalMemories,
                label = stringResource(R.string.collection_summary_memories_label),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            SummaryMetric(
                value = importantCount,
                label = stringResource(R.string.collection_summary_milestones_label),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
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
private fun CategoryFilterRow(
    archive: MemoryArchive,
    selectedCategory: MemoryCategory?,
    onSelect: (MemoryCategory?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryFilterChip(
            label = stringResource(R.string.collection_filter_all),
            count = archive.totalCount,
            selected = selectedCategory == null,
            onClick = { onSelect(null) },
        )
        MemoryCategory.entries.forEach { category ->
            CategoryFilterChip(
                label = stringResource(categoryLabelRes(category)),
                count = archive.countByCategory[category] ?: 0,
                selected = selectedCategory == category,
                onClick = { onSelect(category) },
            )
        }
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Surface(
        modifier = Modifier
            .clip(shape)
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = onClick,
            )
            .heightIn(min = 48.dp),
        shape = shape,
        color = if (selected) RuneCyan.copy(alpha = 0.18f) else RuneSurface.copy(alpha = 0.9f),
        border = BorderStroke(
            1.dp,
            if (selected) RuneCyan else RuneViolet.copy(alpha = 0.42f),
        ),
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) RuneCyan else RuneSilver,
                maxLines = 1,
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) RuneCyan.copy(alpha = 0.86f) else RuneSilver.copy(alpha = 0.66f),
            )
        }
    }
}

@Composable
private fun MemoryDayHeader(date: String) {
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
private fun MemoryCard(memory: MemoryEntry) {
    val important = memory.important
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = if (important) 0.97f else 0.9f),
        border = BorderStroke(
            1.dp,
            if (important) RuneCyan.copy(alpha = 0.78f) else RuneViolet.copy(alpha = 0.42f),
        ),
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = stringResource(categoryLabelRes(memory.category)),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (important) RuneCyan.copy(alpha = 0.92f) else RuneSilver.copy(alpha = 0.68f),
                    modifier = Modifier.weight(1f),
                )
                if (important) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.collection_milestone_badge),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = RuneCyan,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = memory.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (important) RuneCyan else RuneSilver,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = memory.description,
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver.copy(alpha = 0.84f),
            )
            memory.milestone?.let { milestone ->
                Spacer(Modifier.height(8.dp))
                Text(
                    text = milestone,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = RuneCyan.copy(alpha = 0.9f),
                )
            }
        }
    }
}

@Composable
private fun ArchiveEmptyState(
    @StringRes titleRes: Int,
    @StringRes hintRes: Int,
) {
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
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleMedium,
                color = RuneSilver,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(hintRes),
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

@StringRes
private fun categoryLabelRes(category: MemoryCategory): Int = when (category) {
    MemoryCategory.COMPANION_MOMENTS -> R.string.collection_category_companion
    MemoryCategory.BOND_MILESTONES -> R.string.collection_category_bond
    MemoryCategory.ACHIEVEMENTS -> R.string.collection_category_achievements
    MemoryCategory.QUEST_MEMORIES -> R.string.collection_category_quests
    MemoryCategory.DAILY_RITUALS -> R.string.collection_category_rituals
}

@StringRes
private fun categoryEmptyTitleRes(category: MemoryCategory?): Int = when (category) {
    MemoryCategory.COMPANION_MOMENTS -> R.string.collection_empty_companion_title
    MemoryCategory.BOND_MILESTONES -> R.string.collection_empty_bond_title
    MemoryCategory.ACHIEVEMENTS -> R.string.collection_empty_achievements_title
    MemoryCategory.QUEST_MEMORIES -> R.string.collection_empty_quests_title
    MemoryCategory.DAILY_RITUALS -> R.string.collection_empty_rituals_title
    null -> R.string.collection_empty_message
}

@StringRes
private fun categoryEmptyHintRes(category: MemoryCategory?): Int = when (category) {
    MemoryCategory.COMPANION_MOMENTS -> R.string.collection_empty_companion_hint
    MemoryCategory.BOND_MILESTONES -> R.string.collection_empty_bond_hint
    MemoryCategory.ACHIEVEMENTS -> R.string.collection_empty_achievements_hint
    MemoryCategory.QUEST_MEMORIES -> R.string.collection_empty_quests_hint
    MemoryCategory.DAILY_RITUALS -> R.string.collection_empty_rituals_hint
    null -> R.string.collection_empty_hint
}
