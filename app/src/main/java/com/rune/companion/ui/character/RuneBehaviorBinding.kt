package com.rune.companion.ui.character

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import com.rune.companion.ambient.AmbientController
import com.rune.companion.behavior.RuneBehaviorController
import com.rune.companion.behavior.RuneBehaviorEventType
import com.rune.companion.behavior.RuneBehaviorSnapshot
import kotlinx.coroutines.delay

class RuneBehaviorViewModel : ViewModel() {
    val controller: RuneBehaviorController = RuneBehaviorController(
        nowMs = { SystemClock.elapsedRealtime() },
        ambientSettings = { AmbientController.uiState.value.settings },
    )
}

val LocalRuneBehaviorController = staticCompositionLocalOf<RuneBehaviorController?> { null }

@Composable
fun RuneBehaviorHost(
    controller: RuneBehaviorController,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalRuneBehaviorController provides controller) {
        RuneBehaviorExpiryEffect(controller)
        content()
    }
}

@Composable
fun rememberRuneBehaviorController(): RuneBehaviorController? = LocalRuneBehaviorController.current

@Composable
fun rememberRuneBehaviorState(
    controller: RuneBehaviorController? = LocalRuneBehaviorController.current,
): State<RuneBehaviorSnapshot> {
    if (controller == null) {
        return remember { mutableStateOf(RuneBehaviorSnapshot()) }
    }
    return controller.state.collectAsState()
}

@Composable
private fun RuneBehaviorExpiryEffect(controller: RuneBehaviorController) {
    val snapshot by controller.state.collectAsState()
    val reaction = snapshot.activeReaction
    LaunchedEffect(controller, reaction?.startedAtMs, reaction?.endsAtMs) {
        controller.refresh()
        val remainingMs = controller.reactionRemainingMs()
        if (remainingMs > 0L) {
            delay(remainingMs)
        }
        controller.refresh()
    }
}

object RuneCharacterBehaviorRules {
    fun isGreetingEligible(
        isVisible: Boolean,
        isResumed: Boolean,
        hasCharacter: Boolean,
    ): Boolean = isVisible && isResumed && hasCharacter

    fun isIdleMomentEligible(
        isVisible: Boolean,
        isResumed: Boolean,
        hasCharacter: Boolean,
        hasActiveReaction: Boolean,
        hasPendingGreeting: Boolean,
        ambientEnabled: Boolean = true,
    ): Boolean = isGreetingEligible(
        isVisible = isVisible,
        isResumed = isResumed,
        hasCharacter = hasCharacter,
    ) && !hasActiveReaction && !hasPendingGreeting && ambientEnabled

    fun shouldTriggerScreenReaction(
        isResumed: Boolean,
        hasPendingGreeting: Boolean,
    ): Boolean = isResumed && !hasPendingGreeting

    fun displayedExpression(
        baseExpression: RuneExpression,
        behaviorExpression: RuneExpression?,
        interactionState: RuneInteractionState,
        nowMs: Long,
        behaviorPriority: Int? = null,
    ): RuneExpression {
        if (
            behaviorExpression != null &&
            behaviorPriority != null &&
            behaviorPriority >= RuneBehaviorEventType.TapRune.priority
        ) {
            return behaviorExpression
        }
        return RuneInteractionEngine.displayedExpression(
            state = interactionState,
            nowMs = nowMs,
            baseExpression = behaviorExpression ?: baseExpression,
        )
    }
}
