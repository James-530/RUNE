package com.rune.companion.behavior

import com.rune.companion.ui.character.RuneExpression

/**
 * Companion expression moods mapped onto the existing RUNE expression artwork.
 * No additional assets are required: Excited reuses Surprised, Thoughtful reuses
 * Thinking, and Affectionate reuses Happy.
 */
enum class RuneMood(val expression: RuneExpression) {
    Happy(RuneExpression.Happy),
    Curious(RuneExpression.Curious),
    Sleepy(RuneExpression.Sleepy),
    Excited(RuneExpression.Surprised),
    Thoughtful(RuneExpression.Thinking),
    Affectionate(RuneExpression.Happy),
}

/**
 * Approved event-to-expression policy. Priorities are strict: only a higher
 * priority event may replace an active reaction.
 */
enum class RuneBehaviorEventType(
    val mood: RuneMood,
    val priority: Int,
) {
    ForegroundGreeting(RuneMood.Curious, 6),
    LevelUp(RuneMood.Excited, 5),
    AchievementUnlocked(RuneMood.Happy, 4),
    BondMilestone(RuneMood.Affectionate, 3),
    QuestClaimed(RuneMood.Excited, 2),
    AllDailyQuestsCompleted(RuneMood.Excited, 2),
    QuestProgress(RuneMood.Curious, 2),
    DailyActivityCompleted(RuneMood.Happy, 2),
    DailyRitualCompleted(RuneMood.Happy, 2),
    HomeOpened(RuneMood.Curious, 1),
    CollectionOpened(RuneMood.Curious, 1),
    ProgressionVisited(RuneMood.Thoughtful, 1),
    TapRune(RuneMood.Affectionate, 1),
    CustomizationChanged(RuneMood.Curious, 1),
    SubtleIdleMoment(RuneMood.Thoughtful, 0),
    AwarenessMoment(RuneMood.Curious, -1),
    ;

    val expression: RuneExpression
        get() = mood.expression
}

data class RuneBehaviorEvent(
    val type: RuneBehaviorEventType,
    val identity: String,
    val expression: RuneExpression? = null,
    val dialogue: RuneDialogue? = null,
)

data class RuneBehaviorEventIdentity(
    val type: RuneBehaviorEventType,
    val identity: String,
)

data class RuneBehaviorReaction(
    val type: RuneBehaviorEventType,
    val expression: RuneExpression,
    val priority: Int,
    val startedAtMs: Long,
    val endsAtMs: Long,
    val dialogue: RuneDialogue? = null,
)

data class RuneBehaviorTiming(
    val durationMs: Long,
    val cooldownMs: Long,
)

private const val GREETING_DURATION_MS = 1_800L
private const val GREETING_COOLDOWN_MS = 0L
private const val LEVEL_UP_DURATION_MS = 2_000L
private const val LEVEL_UP_COOLDOWN_MS = 4_000L
private const val ACHIEVEMENT_DURATION_MS = 1_800L
private const val ACHIEVEMENT_COOLDOWN_MS = 3_000L
private const val BOND_MILESTONE_DURATION_MS = 1_800L
private const val BOND_MILESTONE_COOLDOWN_MS = 3_000L
private const val QUEST_CLAIM_DURATION_MS = 1_400L
private const val QUEST_CLAIM_COOLDOWN_MS = 2_000L
private const val ALL_DAILY_COMPLETE_DURATION_MS = 1_800L
private const val ALL_DAILY_COMPLETE_COOLDOWN_MS = 3_000L
private const val QUEST_PROGRESS_DURATION_MS = 1_300L
private const val QUEST_PROGRESS_COOLDOWN_MS = 2_500L
private const val DAILY_ACTIVITY_DURATION_MS = 1_600L
private const val DAILY_ACTIVITY_COOLDOWN_MS = 2_500L
private const val DAILY_RITUAL_DURATION_MS = 1_600L
private const val DAILY_RITUAL_COOLDOWN_MS = 2_500L
private const val HOME_OPENED_DURATION_MS = 1_500L
private const val HOME_OPENED_COOLDOWN_MS = 5_000L
private const val COLLECTION_OPENED_DURATION_MS = 1_500L
private const val COLLECTION_OPENED_COOLDOWN_MS = 5_000L
private const val PROGRESSION_VISITED_DURATION_MS = 1_500L
private const val PROGRESSION_VISITED_COOLDOWN_MS = 5_000L
private const val TAP_RUNE_DURATION_MS = 1_400L
private const val TAP_RUNE_COOLDOWN_MS = 3_000L
private const val CUSTOMIZATION_DURATION_MS = 1_200L
private const val CUSTOMIZATION_COOLDOWN_MS = 1_500L
private const val IDLE_MOMENT_DURATION_MS = 1_600L
private const val IDLE_MOMENT_COOLDOWN_MS = 8_000L
private const val AWARENESS_DURATION_MS = 1_600L
private const val AWARENESS_COOLDOWN_MS = 8_000L
private const val DEFAULT_MAX_REMEMBERED_IDENTITIES = 128

private val DefaultBehaviorTimings: Map<RuneBehaviorEventType, RuneBehaviorTiming> = mapOf(
    RuneBehaviorEventType.ForegroundGreeting to RuneBehaviorTiming(
        durationMs = GREETING_DURATION_MS,
        cooldownMs = GREETING_COOLDOWN_MS,
    ),
    RuneBehaviorEventType.LevelUp to RuneBehaviorTiming(
        durationMs = LEVEL_UP_DURATION_MS,
        cooldownMs = LEVEL_UP_COOLDOWN_MS,
    ),
    RuneBehaviorEventType.AchievementUnlocked to RuneBehaviorTiming(
        durationMs = ACHIEVEMENT_DURATION_MS,
        cooldownMs = ACHIEVEMENT_COOLDOWN_MS,
    ),
    RuneBehaviorEventType.BondMilestone to RuneBehaviorTiming(
        durationMs = BOND_MILESTONE_DURATION_MS,
        cooldownMs = BOND_MILESTONE_COOLDOWN_MS,
    ),
    RuneBehaviorEventType.QuestClaimed to RuneBehaviorTiming(
        durationMs = QUEST_CLAIM_DURATION_MS,
        cooldownMs = QUEST_CLAIM_COOLDOWN_MS,
    ),
    RuneBehaviorEventType.AllDailyQuestsCompleted to RuneBehaviorTiming(
        durationMs = ALL_DAILY_COMPLETE_DURATION_MS,
        cooldownMs = ALL_DAILY_COMPLETE_COOLDOWN_MS,
    ),
    RuneBehaviorEventType.QuestProgress to RuneBehaviorTiming(
        durationMs = QUEST_PROGRESS_DURATION_MS,
        cooldownMs = QUEST_PROGRESS_COOLDOWN_MS,
    ),
    RuneBehaviorEventType.DailyActivityCompleted to RuneBehaviorTiming(
        durationMs = DAILY_ACTIVITY_DURATION_MS,
        cooldownMs = DAILY_ACTIVITY_COOLDOWN_MS,
    ),
    RuneBehaviorEventType.DailyRitualCompleted to RuneBehaviorTiming(
        durationMs = DAILY_RITUAL_DURATION_MS,
        cooldownMs = DAILY_RITUAL_COOLDOWN_MS,
    ),
    RuneBehaviorEventType.HomeOpened to RuneBehaviorTiming(
        durationMs = HOME_OPENED_DURATION_MS,
        cooldownMs = HOME_OPENED_COOLDOWN_MS,
    ),
    RuneBehaviorEventType.CollectionOpened to RuneBehaviorTiming(
        durationMs = COLLECTION_OPENED_DURATION_MS,
        cooldownMs = COLLECTION_OPENED_COOLDOWN_MS,
    ),
    RuneBehaviorEventType.ProgressionVisited to RuneBehaviorTiming(
        durationMs = PROGRESSION_VISITED_DURATION_MS,
        cooldownMs = PROGRESSION_VISITED_COOLDOWN_MS,
    ),
    RuneBehaviorEventType.TapRune to RuneBehaviorTiming(
        durationMs = TAP_RUNE_DURATION_MS,
        cooldownMs = TAP_RUNE_COOLDOWN_MS,
    ),
    RuneBehaviorEventType.CustomizationChanged to RuneBehaviorTiming(
        durationMs = CUSTOMIZATION_DURATION_MS,
        cooldownMs = CUSTOMIZATION_COOLDOWN_MS,
    ),
    RuneBehaviorEventType.SubtleIdleMoment to RuneBehaviorTiming(
        durationMs = IDLE_MOMENT_DURATION_MS,
        cooldownMs = IDLE_MOMENT_COOLDOWN_MS,
    ),
    RuneBehaviorEventType.AwarenessMoment to RuneBehaviorTiming(
        durationMs = AWARENESS_DURATION_MS,
        cooldownMs = AWARENESS_COOLDOWN_MS,
    ),
)

/**
 * Pure timing configuration. Defaults are brief and calm: reactions last
 * 1.2-2.0 seconds, meaningful events have short per-type cooldowns, and the
 * greeting has no time cooldown because it is deduplicated per foreground cycle
 * via its event identity. Idle moments are spaced 8 seconds apart so they never
 * become continuous.
 */
data class RuneBehaviorConfig(
    val timingByType: Map<RuneBehaviorEventType, RuneBehaviorTiming> = DefaultBehaviorTimings,
    val maxRememberedEventIdentities: Int = DEFAULT_MAX_REMEMBERED_IDENTITIES,
) {
    fun timingFor(type: RuneBehaviorEventType): RuneBehaviorTiming =
        timingByType[type] ?: DefaultBehaviorTimings.getValue(type)

    companion object {
        val Default = RuneBehaviorConfig()
    }
}

enum class RuneBehaviorRejectionReason {
    INVALID_IDENTITY,
    OUT_OF_ORDER_TIMESTAMP,
    DUPLICATE_EVENT,
    COOLDOWN_ACTIVE,
    LOWER_OR_EQUAL_PRIORITY,
}

/**
 * Minimal behavior state: the currently stored reaction, a bounded list of
 * accepted event identities, and the last accepted time per event type.
 * There is no pending-event queue.
 */
data class RuneBehaviorState(
    val reaction: RuneBehaviorReaction? = null,
    val rememberedEventIdentities: List<RuneBehaviorEventIdentity> = emptyList(),
    val lastAcceptedAtMsByType: Map<RuneBehaviorEventType, Long> = emptyMap(),
    val dialogueOccurrenceByType: Map<RuneBehaviorEventType, Int> = emptyMap(),
)

data class RuneBehaviorResult(
    val state: RuneBehaviorState,
    val accepted: Boolean,
    val rejectionReason: RuneBehaviorRejectionReason? = null,
)

/**
 * Pure behavior rules. Callers supply monotonic milliseconds; the engine has no
 * clock, scheduling, persistence, or UI dependency. Reactions are active on the
 * half-open interval [startedAtMs, endsAtMs).
 */
object RuneBehaviorEngine {
    fun onEvent(
        state: RuneBehaviorState,
        event: RuneBehaviorEvent,
        nowMs: Long,
        config: RuneBehaviorConfig = RuneBehaviorConfig.Default,
    ): RuneBehaviorResult {
        val safeNow = nowMs.coerceAtLeast(0L)
        if (event.identity.isBlank()) {
            return rejected(state, RuneBehaviorRejectionReason.INVALID_IDENTITY)
        }

        val latestAcceptedAtMs = latestAcceptedAtMs(state)
        if (latestAcceptedAtMs != null && safeNow < latestAcceptedAtMs) {
            return rejected(state, RuneBehaviorRejectionReason.OUT_OF_ORDER_TIMESTAMP)
        }

        val identity = RuneBehaviorEventIdentity(event.type, event.identity)
        if (identity in state.rememberedEventIdentities) {
            return rejected(state, RuneBehaviorRejectionReason.DUPLICATE_EVENT)
        }

        if (cooldownRemainingMs(state, event.type, safeNow, config) > 0L) {
            return rejected(state, RuneBehaviorRejectionReason.COOLDOWN_ACTIVE)
        }

        val active = activeReaction(state, safeNow)
        if (active != null && event.type.priority <= active.priority) {
            return rejected(state, RuneBehaviorRejectionReason.LOWER_OR_EQUAL_PRIORITY)
        }

        val timing = config.timingFor(event.type)
        val durationMs = timing.durationMs.coerceAtLeast(0L)
        val occurrence = state.dialogueOccurrenceByType[event.type] ?: 0
        val catalogDialogue = if (event.dialogue == null) {
            RuneDialogueCatalog.select(event.type, occurrence)
        } else {
            null
        }
        val dialogue = event.dialogue ?: catalogDialogue
        val dialogueOccurrence = if (catalogDialogue != null) {
            state.dialogueOccurrenceByType + (event.type to occurrence + 1)
        } else {
            state.dialogueOccurrenceByType
        }
        val reaction = RuneBehaviorReaction(
            type = event.type,
            expression = event.expression ?: event.type.expression,
            priority = event.type.priority,
            startedAtMs = safeNow,
            endsAtMs = saturatingAdd(safeNow, durationMs),
            dialogue = dialogue,
        )
        val identityLimit = config.maxRememberedEventIdentities.coerceAtLeast(0)
        val rememberedIdentities = if (identityLimit == 0) {
            emptyList()
        } else {
            (state.rememberedEventIdentities + identity).takeLast(identityLimit)
        }
        val updated = state.copy(
            reaction = reaction,
            rememberedEventIdentities = rememberedIdentities,
            lastAcceptedAtMsByType = state.lastAcceptedAtMsByType + (event.type to safeNow),
            dialogueOccurrenceByType = dialogueOccurrence,
        )
        return RuneBehaviorResult(state = updated, accepted = true)
    }

    fun activeReaction(
        state: RuneBehaviorState,
        nowMs: Long,
    ): RuneBehaviorReaction? {
        val reaction = state.reaction ?: return null
        val safeNow = nowMs.coerceAtLeast(0L)
        if (safeNow < reaction.startedAtMs || safeNow >= reaction.endsAtMs) return null
        return reaction
    }

    fun displayedExpression(
        state: RuneBehaviorState,
        nowMs: Long,
        baseExpression: RuneExpression = RuneExpression.Neutral,
    ): RuneExpression =
        activeReaction(state, nowMs)?.expression ?: baseExpression

    fun cooldownRemainingMs(
        state: RuneBehaviorState,
        type: RuneBehaviorEventType,
        nowMs: Long,
        config: RuneBehaviorConfig = RuneBehaviorConfig.Default,
    ): Long {
        val lastAcceptedAtMs = state.lastAcceptedAtMsByType[type] ?: return 0L
        val cooldownMs = config.timingFor(type).cooldownMs.coerceAtLeast(0L)
        if (cooldownMs == 0L) return 0L
        val safeNow = nowMs.coerceAtLeast(0L)
        val nextAllowedAtMs = saturatingAdd(lastAcceptedAtMs, cooldownMs)
        if (safeNow >= nextAllowedAtMs) return 0L
        return nextAllowedAtMs - safeNow
    }

    private fun latestAcceptedAtMs(state: RuneBehaviorState): Long? {
        val fromReaction = state.reaction?.startedAtMs
        val fromCooldowns = state.lastAcceptedAtMsByType.values.maxOrNull()
        return when {
            fromReaction == null -> fromCooldowns
            fromCooldowns == null -> fromReaction
            else -> maxOf(fromReaction, fromCooldowns)
        }
    }

    private fun rejected(
        state: RuneBehaviorState,
        reason: RuneBehaviorRejectionReason,
    ): RuneBehaviorResult = RuneBehaviorResult(
        state = state,
        accepted = false,
        rejectionReason = reason,
    )

    private fun saturatingAdd(value: Long, delta: Long): Long {
        if (delta <= 0L) return value
        if (value > Long.MAX_VALUE - delta) return Long.MAX_VALUE
        return value + delta
    }
}
