package com.rune.companion.behavior

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class RunePendingGreeting(
    val identity: String,
    val createdAtMs: Long,
)

data class RuneBehaviorSnapshot(
    val pendingGreeting: RunePendingGreeting? = null,
    val activeReaction: RuneBehaviorReaction? = null,
)

/**
 * Shared, in-memory behavior controller. Time is injected so the controller can
 * be tested deterministically; Android supplies SystemClock.elapsedRealtime().
 * The controller owns the foreground gate, so its state survives Activity
 * recreation when hosted in a retained ViewModel.
 */
class RuneBehaviorController(
    private val nowMs: () -> Long,
    private val config: RuneBehaviorConfig = RuneBehaviorConfig.Default,
) {
    private val foregroundGate = RuneForegroundGate()
    private var behaviorState = RuneBehaviorState()
    private var pendingGreeting: RunePendingGreeting? = null
    private var greetingSequence: Long = 0L

    private val _state = MutableStateFlow(RuneBehaviorSnapshot())
    val state: StateFlow<RuneBehaviorSnapshot> = _state.asStateFlow()

    @Synchronized
    fun onForegroundInput(input: RuneForegroundInput): RuneForegroundOutput {
        val output = foregroundGate.onInput(input)
        val now = nowMs()
        if (output == RuneForegroundOutput.FOREGROUND_RETURN) {
            greetingSequence += 1L
            pendingGreeting = RunePendingGreeting(
                identity = "foreground-greeting-$now-$greetingSequence",
                createdAtMs = now,
            )
        }
        publish(now)
        return output
    }

    @Synchronized
    fun consumePendingGreeting(isCharacterStageEligible: Boolean): Boolean {
        if (!isCharacterStageEligible) return false
        val pending = pendingGreeting ?: return false
        pendingGreeting = null
        val now = nowMs()
        val result = RuneBehaviorEngine.onEvent(
            state = behaviorState,
            event = RuneBehaviorEvent(
                type = RuneBehaviorEventType.ForegroundGreeting,
                identity = pending.identity,
            ),
            nowMs = now,
            config = config,
        )
        if (result.accepted) {
            behaviorState = result.state
        }
        publish(now)
        return result.accepted
    }

    @Synchronized
    fun publishEvent(event: RuneBehaviorEvent): Boolean {
        val now = nowMs()
        val result = RuneBehaviorEngine.onEvent(
            state = behaviorState,
            event = event,
            nowMs = now,
            config = config,
        )
        if (result.accepted) {
            behaviorState = result.state
        }
        publish(now)
        return result.accepted
    }

    @Synchronized
    fun refresh(): RuneBehaviorSnapshot {
        publish(nowMs())
        return _state.value
    }

    @Synchronized
    fun reactionRemainingMs(): Long {
        val now = nowMs()
        val reaction = RuneBehaviorEngine.activeReaction(behaviorState, now) ?: return 0L
        if (now >= reaction.endsAtMs) return 0L
        return reaction.endsAtMs - now
    }

    private fun publish(now: Long) {
        val snapshot = RuneBehaviorSnapshot(
            pendingGreeting = pendingGreeting,
            activeReaction = RuneBehaviorEngine.activeReaction(behaviorState, now),
        )
        if (_state.value != snapshot) {
            _state.value = snapshot
        }
    }
}
