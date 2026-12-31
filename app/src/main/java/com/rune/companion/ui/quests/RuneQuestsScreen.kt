package com.rune.companion.ui.quests

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rune.companion.R
import com.rune.companion.behavior.RuneBehaviorEvent
import com.rune.companion.bond.BondController
import com.rune.companion.progression.ProgressionController
import com.rune.companion.quickball.QuickBallController
import com.rune.companion.quests.ClaimResult
import com.rune.companion.quests.QuestClaimConfirmation
import com.rune.companion.quests.QuestController
import com.rune.companion.quests.QuestEvent
import com.rune.companion.quests.QuestPresentationEngine
import com.rune.companion.ui.character.rememberRuneBehaviorController
import com.rune.companion.ui.character.rememberRuneBehaviorState
import com.rune.companion.ui.components.RuneDialogueLine
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneViolet

@Composable
fun RuneQuestsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by QuestController.uiState.collectAsState()
    val behaviorController = rememberRuneBehaviorController()
    val behaviorState by rememberRuneBehaviorState(behaviorController)
    var claimConfirmation by remember { mutableStateOf<QuestClaimConfirmation?>(null) }
    val onBehaviorEvent: (RuneBehaviorEvent) -> Boolean = { event ->
        behaviorController?.publishEvent(event) ?: false
    }

    DisposableEffect(lifecycleOwner, behaviorController) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshQuestsScreen(context, onBehaviorEvent)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        refreshQuestsScreen(context, onBehaviorEvent)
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
                text = stringResource(R.string.nav_quests),
                style = MaterialTheme.typography.headlineMedium,
                color = RuneCyan,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.quests_reset_note),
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
            val visibleConfirmation = claimConfirmation?.takeIf { it.date == uiState.activeDate }
            if (visibleConfirmation != null) {
                Spacer(Modifier.height(16.dp))
                RuneQuestClaimConfirmationCard(
                    confirmation = visibleConfirmation,
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth(),
                )
            }
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (!uiState.loaded) {
                    Text(
                        text = stringResource(R.string.quests_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = RuneSilver.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    RuneQuestOverviewCard(overview = uiState.presentation.overview)
                    uiState.presentation.items.forEach { quest ->
                        RuneQuestCard(
                            quest = quest,
                            onClaim = {
                                val result = QuestController.claim(
                                    context = context,
                                    questId = quest.quest.definition.id,
                                    onBehaviorEvent = onBehaviorEvent,
                                )
                                if (result == ClaimResult.CLAIMED) {
                                    claimConfirmation = QuestPresentationEngine.claimConfirmation(
                                        result = result,
                                        questId = quest.quest.definition.id,
                                        presentation = QuestController.uiState.value.presentation,
                                    )
                                    ProgressionController.refresh(
                                        context = context,
                                        onBehaviorEvent = onBehaviorEvent,
                                    )
                                    BondController.refresh(
                                        context = context,
                                        onBehaviorEvent = onBehaviorEvent,
                                    )
                                }
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun refreshQuestsScreen(
    context: Context,
    onBehaviorEvent: (RuneBehaviorEvent) -> Boolean,
) {
    QuestController.refresh(context)
    QuestController.recordEvent(
        context = context,
        event = QuestEvent.QUESTS_OPENED,
        onBehaviorEvent = onBehaviorEvent,
    )
    if (QuickBallController.isRunning.value) {
        QuestController.recordEvent(
            context = context,
            event = QuestEvent.QUICK_BALL_ACTIVE,
            onBehaviorEvent = onBehaviorEvent,
        )
    }
}
