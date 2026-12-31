package com.rune.companion.behavior

import com.rune.companion.ambient.AmbientEngine
import com.rune.companion.ambient.AmbientSettings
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
) {
    val activeDialogue: RuneDialogue?
        get() = activeReaction?.dialogue
}

/**
 * Shared, in-memory behavior controller. Time is injected so the controller can
 * be tested deterministically; Android supplies SystemClock.elapsedRealtime().
 * The controller owns the foreground gate, so its state survives Activity
 * recreation when hosted in a retained ViewModel.
 */
class RuneBehaviorController(
    private val nowMs: () -> Long,
    private val config: RuneBehaviorConfig = RuneBehaviorConfig.Default,
    private val ambientSettings: () -> AmbientSettings = { AmbientSettings() },
) {
    private val foregroundGate = RuneForegroundGate()
    private var behaviorState = RuneBehaviorState()
    private var pendingGreeting: RunePendingGreeting? = null
    private var greetingSequence: Long = 0L
    private var idleEligibleSinceMs: Long? = null
    private var idleMomentSequence: Long = 0L
    private var ambientMomentIndex: Long = 0L
    private var generatedEventSequence: Long = 0L

    private val _state = MutableStateFlow(RuneBehaviorSnapshot())
    val state: StateFlow<RuneBehaviorSnapshot> = _state.asStateFlow()

    @Synchronized
    fun onForegroundInput(input: RuneForegroundInput): RuneForegroundOutput {
        val output = foregroundGate.onInput(input)
        val now = nowMs()
        idleEligibleSinceMs = null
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
            idleEligibleSinceMs = null
        }
        publish(now)
        return result.accepted
    }

    @Synchronized
    fun publishEvent(event: RuneBehaviorEvent): Boolean {
        val now = nowMs()
        return publishEventAt(event, now)
    }

    @Synchronized
    fun onHomeOpened(): Boolean = publishGeneratedEvent(RuneBehaviorEventType.HomeOpened)

    @Synchronized
    fun onCollectionOpened(): Boolean =
        publishGeneratedEvent(RuneBehaviorEventType.CollectionOpened)

    @Synchronized
    fun onProgressionVisited(): Boolean =
        publishGeneratedEvent(RuneBehaviorEventType.ProgressionVisited)

    @Synchronized
    fun onRuneTapped(): Boolean = publishGeneratedEvent(RuneBehaviorEventType.TapRune)

    private fun publishGeneratedEvent(type: RuneBehaviorEventType): Boolean {
        val now = nowMs()
        generatedEventSequence += 1L
        val event = RuneBehaviorEvent(
            type = type,
            identity = "${type.name.lowercase()}-$now-$generatedEventSequence",
        )
        return publishEventAt(event, now)
    }

    private fun publishEventAt(event: RuneBehaviorEvent, now: Long): Boolean {
        val result = RuneBehaviorEngine.onEvent(
            state = behaviorState,
            event = event,
            nowMs = now,
            config = config,
        )
        if (result.accepted) {
            behaviorState = result.state
            idleEligibleSinceMs = null
        }
        publish(now)
        return result.accepted
    }

    /**
     * Returns the remaining idle time before [publishIdleMoment] may fire, or
     * null when the stage is ineligible or the app is not started. The idle
     * clock starts when eligibility first becomes true and resets on any
     * interaction, accepted reaction, foreground transition, or explicit reset.
     */
    @Synchronized
    fun idleMomentDelayRemainingMs(isEligible: Boolean): Long? {
        val now = nowMs().coerceAtLeast(0L)
        val delayMs = AmbientEngine.idleDelayMs(ambientSettings())
        if (!isEligible || !foregroundGate.state.isStarted || delayMs == null) {
            idleEligibleSinceMs = null
            return null
        }
        val since = idleEligibleSinceMs
        if (since == null || now < since) {
            idleEligibleSinceMs = now
            return delayMs
        }
        return (delayMs - (now - since)).coerceAtLeast(0L)
    }

    @Synchronized
    fun resetIdleMomentEligibility() {
        idleEligibleSinceMs = null
    }

    @Synchronized
    fun publishIdleMoment(isEligible: Boolean): Boolean {
        val settings = ambientSettings()
        val moment = AmbientEngine.nextMoment(ambientMomentIndex, settings)
        if (moment == null) {
            idleEligibleSinceMs = null
            return false
        }
        val remainingMs = idleMomentDelayRemainingMs(isEligible) ?: return false
        if (remainingMs > 0L) return false
        val now = nowMs()
        idleEligibleSinceMs = null
        idleMomentSequence += 1L
        val result = RuneBehaviorEngine.onEvent(
            state = behaviorState,
            event = RuneBehaviorEvent(
                type = RuneBehaviorEventType.SubtleIdleMoment,
                identity = "subtle-idle-moment-$now-$idleMomentSequence",
                expression = moment.expression,
                dialogue = moment.dialogue,
            ),
            nowMs = now,
            config = config,
        )
        if (result.accepted) {
            behaviorState = result.state
            ambientMomentIndex += 1L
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

    companion object {
        const val IDLE_MOMENT_DELAY_MS = AmbientEngine.DEFAULT_IDLE_DELAY_MS
    }
}
