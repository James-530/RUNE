package com.rune.companion.behavior

import com.rune.companion.ui.character.RuneExpression
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuneBehaviorEngineTest {
    private val config = RuneBehaviorConfig.Default

    private fun event(
        type: RuneBehaviorEventType,
        identity: String,
    ): RuneBehaviorEvent = RuneBehaviorEvent(type = type, identity = identity)

    private fun accept(
        state: RuneBehaviorState,
        type: RuneBehaviorEventType,
        nowMs: Long,
        identity: String,
        config: RuneBehaviorConfig = this.config,
    ): RuneBehaviorResult {
        val result = RuneBehaviorEngine.onEvent(
            state = state,
            event = event(type, identity),
            nowMs = nowMs,
            config = config,
        )
        assertTrue("Expected ${type.name} at $nowMs to be accepted", result.accepted)
        return result
    }

    @Test
    fun eventPolicy_matchesApprovedExpressionAndPriorityTable() {
        val expected = mapOf(
            RuneBehaviorEventType.ForegroundGreeting to (RuneMood.Curious to 6),
            RuneBehaviorEventType.LevelUp to (RuneMood.Excited to 5),
            RuneBehaviorEventType.AchievementUnlocked to (RuneMood.Happy to 4),
            RuneBehaviorEventType.BondMilestone to (RuneMood.Affectionate to 3),
            RuneBehaviorEventType.QuestClaimed to (RuneMood.Excited to 2),
            RuneBehaviorEventType.AllDailyQuestsCompleted to (RuneMood.Excited to 2),
            RuneBehaviorEventType.QuestProgress to (RuneMood.Curious to 2),
            RuneBehaviorEventType.DailyActivityCompleted to (RuneMood.Happy to 2),
            RuneBehaviorEventType.DailyRitualCompleted to (RuneMood.Happy to 2),
            RuneBehaviorEventType.HomeOpened to (RuneMood.Curious to 1),
            RuneBehaviorEventType.CollectionOpened to (RuneMood.Curious to 1),
            RuneBehaviorEventType.ProgressionVisited to (RuneMood.Thoughtful to 1),
            RuneBehaviorEventType.TapRune to (RuneMood.Affectionate to 1),
            RuneBehaviorEventType.CustomizationChanged to (RuneMood.Curious to 1),
            RuneBehaviorEventType.SubtleIdleMoment to (RuneMood.Thoughtful to 0),
            RuneBehaviorEventType.AwarenessMoment to (RuneMood.Curious to -1),
        )
        val expectedExpressions = mapOf(
            RuneMood.Happy to RuneExpression.Happy,
            RuneMood.Curious to RuneExpression.Curious,
            RuneMood.Sleepy to RuneExpression.Sleepy,
            RuneMood.Excited to RuneExpression.Surprised,
            RuneMood.Thoughtful to RuneExpression.Thinking,
            RuneMood.Affectionate to RuneExpression.Happy,
        )

        assertEquals(expected.keys, RuneBehaviorEventType.values().toSet())
        assertEquals(expectedExpressions, RuneMood.values().associateWith { it.expression })
        for ((type, mapping) in expected) {
            assertEquals(mapping.first, type.mood)
            assertEquals(mapping.first.expression, type.expression)
            assertEquals(mapping.second, type.priority)
        }
    }

    @Test
    fun acceptedEvent_startsReactionWithConfiguredDuration() {
        val result = RuneBehaviorEngine.onEvent(
            state = RuneBehaviorState(),
            event = event(RuneBehaviorEventType.QuestClaimed, "quest-claim"),
            nowMs = 1_000L,
            config = config,
        )

        assertTrue(result.accepted)
        assertNull(result.rejectionReason)
        val reaction = result.state.reaction
        assertNotNull(reaction)
        assertEquals(RuneBehaviorEventType.QuestClaimed, reaction?.type)
        assertEquals(RuneExpression.Surprised, reaction?.expression)
        assertEquals(2, reaction?.priority)
        assertEquals(1_000L, reaction?.startedAtMs)
        assertEquals(2_400L, reaction?.endsAtMs)
        assertEquals(1_000L, result.state.lastAcceptedAtMsByType[RuneBehaviorEventType.QuestClaimed])
        assertEquals(
            RuneExpression.Surprised,
            RuneBehaviorEngine.displayedExpression(result.state, 1_000L),
        )
    }

    @Test
    fun reaction_isActiveOnlyOnHalfOpenInterval() {
        val accepted = accept(
            state = RuneBehaviorState(),
            type = RuneBehaviorEventType.QuestClaimed,
            nowMs = 1_000L,
            identity = "quest-1",
        )

        assertNull(RuneBehaviorEngine.activeReaction(accepted.state, 999L))
        assertNotNull(RuneBehaviorEngine.activeReaction(accepted.state, 1_000L))
        assertNotNull(RuneBehaviorEngine.activeReaction(accepted.state, 2_399L))
        assertNull(RuneBehaviorEngine.activeReaction(accepted.state, 2_400L))
        assertNull(RuneBehaviorEngine.activeReaction(accepted.state, 2_401L))
        assertEquals(
            RuneExpression.Neutral,
            RuneBehaviorEngine.displayedExpression(accepted.state, 2_400L),
        )
    }

    @Test
    fun displayedExpression_usesBaseOutsideReaction() {
        val accepted = accept(
            state = RuneBehaviorState(),
            type = RuneBehaviorEventType.LevelUp,
            nowMs = 2_000L,
            identity = "level-1",
        )

        assertEquals(
            RuneExpression.Sleepy,
            RuneBehaviorEngine.displayedExpression(accepted.state, 1_999L, RuneExpression.Sleepy),
        )
        assertEquals(
            RuneExpression.Surprised,
            RuneBehaviorEngine.displayedExpression(accepted.state, 2_000L, RuneExpression.Sleepy),
        )
        assertEquals(
            RuneExpression.Surprised,
            RuneBehaviorEngine.displayedExpression(accepted.state, 3_999L, RuneExpression.Sleepy),
        )
        assertEquals(
            RuneExpression.Sleepy,
            RuneBehaviorEngine.displayedExpression(accepted.state, 4_000L, RuneExpression.Sleepy),
        )
    }

    @Test
    fun higherPriorityEvent_replacesActiveReaction() {
        val first = accept(
            state = RuneBehaviorState(),
            type = RuneBehaviorEventType.CustomizationChanged,
            nowMs = 1_000L,
            identity = "style-1",
        )
        val second = accept(
            state = first.state,
            type = RuneBehaviorEventType.LevelUp,
            nowMs = 1_100L,
            identity = "level-2",
        )

        val reaction = second.state.reaction
        assertEquals(RuneBehaviorEventType.LevelUp, reaction?.type)
        assertEquals(RuneExpression.Surprised, reaction?.expression)
        assertEquals(5, reaction?.priority)
        assertEquals(1_100L, reaction?.startedAtMs)
        assertEquals(3_100L, reaction?.endsAtMs)
        assertEquals(
            RuneExpression.Surprised,
            RuneBehaviorEngine.displayedExpression(second.state, 1_100L),
        )
    }

    @Test
    fun lowerPriorityEvent_isRejectedWhileStrongerReactionIsActive() {
        val active = accept(
            state = RuneBehaviorState(),
            type = RuneBehaviorEventType.LevelUp,
            nowMs = 1_000L,
            identity = "level-1",
        )

        val rejected = RuneBehaviorEngine.onEvent(
            state = active.state,
            event = event(RuneBehaviorEventType.QuestClaimed, "quest-1"),
            nowMs = 1_500L,
            config = config,
        )

        assertFalse(rejected.accepted)
        assertEquals(RuneBehaviorRejectionReason.LOWER_OR_EQUAL_PRIORITY, rejected.rejectionReason)
        assertEquals(active.state, rejected.state)
        assertEquals(
            RuneBehaviorEventType.LevelUp,
            RuneBehaviorEngine.activeReaction(rejected.state, 1_500L)?.type,
        )
    }

    @Test
    fun samePriorityEvent_doesNotReplaceActiveReaction() {
        val active = accept(
            state = RuneBehaviorState(),
            type = RuneBehaviorEventType.ForegroundGreeting,
            nowMs = 1_000L,
            identity = "cycle-1",
        )

        val rejected = RuneBehaviorEngine.onEvent(
            state = active.state,
            event = event(RuneBehaviorEventType.ForegroundGreeting, "cycle-2"),
            nowMs = 1_500L,
            config = config,
        )

        assertFalse(rejected.accepted)
        assertEquals(RuneBehaviorRejectionReason.LOWER_OR_EQUAL_PRIORITY, rejected.rejectionReason)
        assertEquals(active.state, rejected.state)

        val afterExpiry = RuneBehaviorEngine.onEvent(
            state = active.state,
            event = event(RuneBehaviorEventType.ForegroundGreeting, "cycle-2"),
            nowMs = 2_800L,
            config = config,
        )
        assertTrue(afterExpiry.accepted)
        assertEquals(2_800L, afterExpiry.state.reaction?.startedAtMs)
        assertEquals(4_600L, afterExpiry.state.reaction?.endsAtMs)
    }

    @Test
    fun expiredReaction_doesNotBlockNewLowerPriorityEvent() {
        val active = accept(
            state = RuneBehaviorState(),
            type = RuneBehaviorEventType.LevelUp,
            nowMs = 1_000L,
            identity = "level-1",
        )

        val result = RuneBehaviorEngine.onEvent(
            state = active.state,
            event = event(RuneBehaviorEventType.QuestClaimed, "quest-1"),
            nowMs = 3_000L,
            config = config,
        )

        assertTrue(result.accepted)
        assertEquals(RuneBehaviorEventType.QuestClaimed, result.state.reaction?.type)
        assertEquals(3_000L, result.state.reaction?.startedAtMs)
        assertEquals(4_400L, result.state.reaction?.endsAtMs)
    }

    @Test
    fun duplicateEventIdentity_isRejectedWithoutRepeatedReaction() {
        val first = accept(
            state = RuneBehaviorState(),
            type = RuneBehaviorEventType.QuestClaimed,
            nowMs = 1_000L,
            identity = "2026-12-26|daily",
        )

        val duplicate = RuneBehaviorEngine.onEvent(
            state = first.state,
            event = event(RuneBehaviorEventType.QuestClaimed, "2026-12-26|daily"),
            nowMs = 5_000L,
            config = config,
        )

        assertFalse(duplicate.accepted)
        assertEquals(RuneBehaviorRejectionReason.DUPLICATE_EVENT, duplicate.rejectionReason)
        assertEquals(first.state, duplicate.state)
    }

    @Test
    fun duplicateIdentity_isScopedToEventType() {
        val first = accept(
            state = RuneBehaviorState(),
            type = RuneBehaviorEventType.QuestClaimed,
            nowMs = 1_000L,
            identity = "shared",
        )

        val second = accept(
            state = first.state,
            type = RuneBehaviorEventType.CustomizationChanged,
            nowMs = 2_500L,
            identity = "shared",
        )

        assertEquals(RuneBehaviorEventType.CustomizationChanged, second.state.reaction?.type)
        assertEquals(2, second.state.rememberedEventIdentities.size)
    }

    @Test
    fun rememberedIdentities_areBoundedToConfiguredLimit() {
        val limited = RuneBehaviorConfig(maxRememberedEventIdentities = 2)
        val first = accept(
            state = RuneBehaviorState(),
            type = RuneBehaviorEventType.ForegroundGreeting,
            nowMs = 1_000L,
            identity = "greet-a",
            config = limited,
        )
        val second = accept(
            state = first.state,
            type = RuneBehaviorEventType.ForegroundGreeting,
            nowMs = 3_000L,
            identity = "greet-b",
            config = limited,
        )
        val third = accept(
            state = second.state,
            type = RuneBehaviorEventType.ForegroundGreeting,
            nowMs = 5_000L,
            identity = "greet-c",
            config = limited,
        )

        assertEquals(2, third.state.rememberedEventIdentities.size)
        val rememberedIds = third.state.rememberedEventIdentities.map { it.identity }
        assertFalse("greet-a" in rememberedIds)
        assertTrue("greet-b" in rememberedIds)
        assertTrue("greet-c" in rememberedIds)

        val evictedIdentityReused = accept(
            state = third.state,
            type = RuneBehaviorEventType.ForegroundGreeting,
            nowMs = 7_000L,
            identity = "greet-a",
            config = limited,
        )
        assertEquals(2, evictedIdentityReused.state.rememberedEventIdentities.size)
    }

    @Test
    fun perTypeCooldown_enforcesExactExpiryBoundary() {
        val first = accept(
            state = RuneBehaviorState(),
            type = RuneBehaviorEventType.QuestClaimed,
            nowMs = 1_000L,
            identity = "quest-1",
        )

        assertEquals(
            2_000L,
            RuneBehaviorEngine.cooldownRemainingMs(
                first.state,
                RuneBehaviorEventType.QuestClaimed,
                1_000L,
                config,
            ),
        )
        assertEquals(
            1L,
            RuneBehaviorEngine.cooldownRemainingMs(
                first.state,
                RuneBehaviorEventType.QuestClaimed,
                2_999L,
                config,
            ),
        )

        val tooEarly = RuneBehaviorEngine.onEvent(
            state = first.state,
            event = event(RuneBehaviorEventType.QuestClaimed, "quest-2"),
            nowMs = 2_999L,
            config = config,
        )
        assertFalse(tooEarly.accepted)
        assertEquals(RuneBehaviorRejectionReason.COOLDOWN_ACTIVE, tooEarly.rejectionReason)
        assertEquals(first.state, tooEarly.state)

        assertEquals(
            0L,
            RuneBehaviorEngine.cooldownRemainingMs(
                first.state,
                RuneBehaviorEventType.QuestClaimed,
                3_000L,
                config,
            ),
        )
        val allowed = RuneBehaviorEngine.onEvent(
            state = first.state,
            event = event(RuneBehaviorEventType.QuestClaimed, "quest-2"),
            nowMs = 3_000L,
            config = config,
        )
        assertTrue(allowed.accepted)
        assertEquals(3_000L, allowed.state.reaction?.startedAtMs)
    }

    @Test
    fun rejectedEvent_doesNotConsumeCooldownOrRememberIdentity() {
        val active = accept(
            state = RuneBehaviorState(),
            type = RuneBehaviorEventType.LevelUp,
            nowMs = 1_000L,
            identity = "level-1",
        )

        val rejected = RuneBehaviorEngine.onEvent(
            state = active.state,
            event = event(RuneBehaviorEventType.QuestClaimed, "quest-1"),
            nowMs = 1_500L,
            config = config,
        )

        assertFalse(rejected.accepted)
        assertEquals(RuneBehaviorRejectionReason.LOWER_OR_EQUAL_PRIORITY, rejected.rejectionReason)
        assertNull(rejected.state.lastAcceptedAtMsByType[RuneBehaviorEventType.QuestClaimed])
        assertEquals(
            0L,
            RuneBehaviorEngine.cooldownRemainingMs(
                rejected.state,
                RuneBehaviorEventType.QuestClaimed,
                1_500L,
                config,
            ),
        )
        assertTrue(
            rejected.state.rememberedEventIdentities.none {
                it == RuneBehaviorEventIdentity(RuneBehaviorEventType.QuestClaimed, "quest-1")
            },
        )

        val retried = RuneBehaviorEngine.onEvent(
            state = rejected.state,
            event = event(RuneBehaviorEventType.QuestClaimed, "quest-1"),
            nowMs = 3_000L,
            config = config,
        )
        assertTrue(retried.accepted)
    }

    @Test
    fun cooldowns_areTrackedIndependentlyPerEventType() {
        val quest = accept(
            state = RuneBehaviorState(),
            type = RuneBehaviorEventType.QuestClaimed,
            nowMs = 1_000L,
            identity = "quest-1",
        )
        val customization = accept(
            state = quest.state,
            type = RuneBehaviorEventType.CustomizationChanged,
            nowMs = 2_500L,
            identity = "style-1",
        )

        assertEquals(
            400L,
            RuneBehaviorEngine.cooldownRemainingMs(
                customization.state,
                RuneBehaviorEventType.QuestClaimed,
                2_600L,
                config,
            ),
        )
        assertEquals(
            1_400L,
            RuneBehaviorEngine.cooldownRemainingMs(
                customization.state,
                RuneBehaviorEventType.CustomizationChanged,
                2_600L,
                config,
            ),
        )
        assertEquals(
            0L,
            RuneBehaviorEngine.cooldownRemainingMs(
                customization.state,
                RuneBehaviorEventType.QuestClaimed,
                3_000L,
                config,
            ),
        )

        val replaced = RuneBehaviorEngine.onEvent(
            state = customization.state,
            event = event(RuneBehaviorEventType.QuestClaimed, "quest-2"),
            nowMs = 3_000L,
            config = config,
        )
        assertTrue(replaced.accepted)
        assertEquals(RuneBehaviorEventType.QuestClaimed, replaced.state.reaction?.type)
    }

    @Test
    fun idleMoment_neverInterruptsActiveMeaningfulReaction() {
        val active = accept(
            state = RuneBehaviorState(),
            type = RuneBehaviorEventType.QuestClaimed,
            nowMs = 1_000L,
            identity = "quest-1",
        )

        val idle = RuneBehaviorEngine.onEvent(
            state = active.state,
            event = event(RuneBehaviorEventType.SubtleIdleMoment, "idle-1"),
            nowMs = 1_100L,
            config = config,
        )

        assertFalse(idle.accepted)
        assertEquals(RuneBehaviorRejectionReason.LOWER_OR_EQUAL_PRIORITY, idle.rejectionReason)
        assertEquals(active.state, idle.state)
        assertEquals(
            0L,
            RuneBehaviorEngine.cooldownRemainingMs(
                idle.state,
                RuneBehaviorEventType.SubtleIdleMoment,
                1_100L,
                config,
            ),
        )
    }

    @Test
    fun idleMoment_canStartAfterMeaningfulReactionExpires() {
        val active = accept(
            state = RuneBehaviorState(),
            type = RuneBehaviorEventType.QuestClaimed,
            nowMs = 1_000L,
            identity = "quest-1",
        )

        val idle = accept(
            state = active.state,
            type = RuneBehaviorEventType.SubtleIdleMoment,
            nowMs = 2_400L,
            identity = "idle-1",
        )

        assertEquals(RuneExpression.Thinking, idle.state.reaction?.expression)
        assertEquals(0, idle.state.reaction?.priority)
        assertEquals(2_400L, idle.state.reaction?.startedAtMs)
        assertEquals(4_000L, idle.state.reaction?.endsAtMs)
        assertEquals(
            RuneExpression.Thinking,
            RuneBehaviorEngine.displayedExpression(idle.state, 2_400L),
        )
    }

    @Test
    fun idleMoment_doesNotContinuouslyRetriggerDuringCooldown() {
        val first = accept(
            state = RuneBehaviorState(),
            type = RuneBehaviorEventType.SubtleIdleMoment,
            nowMs = 1_000L,
            identity = "idle-1",
        )

        val second = RuneBehaviorEngine.onEvent(
            state = first.state,
            event = event(RuneBehaviorEventType.SubtleIdleMoment, "idle-2"),
            nowMs = 2_600L,
            config = config,
        )

        assertFalse(second.accepted)
        assertEquals(RuneBehaviorRejectionReason.COOLDOWN_ACTIVE, second.rejectionReason)
        assertEquals(
            6_400L,
            RuneBehaviorEngine.cooldownRemainingMs(
                first.state,
                RuneBehaviorEventType.SubtleIdleMoment,
                2_600L,
                config,
            ),
        )
        assertEquals(first.state, second.state)

        val allowedAtBoundary = RuneBehaviorEngine.onEvent(
            state = first.state,
            event = event(RuneBehaviorEventType.SubtleIdleMoment, "idle-2"),
            nowMs = 9_000L,
            config = config,
        )
        assertTrue(allowedAtBoundary.accepted)
        assertEquals(9_000L, allowedAtBoundary.state.reaction?.startedAtMs)
    }

    @Test
    fun customDurationsAndCooldowns_areHonoredAndMissingTypesFallBackToDefaults() {
        val custom = RuneBehaviorConfig(
            timingByType = mapOf(
                RuneBehaviorEventType.QuestClaimed to RuneBehaviorTiming(
                    durationMs = 500L,
                    cooldownMs = 700L,
                ),
            ),
        )

        assertEquals(
            RuneBehaviorTiming(durationMs = 500L, cooldownMs = 700L),
            custom.timingFor(RuneBehaviorEventType.QuestClaimed),
        )
        assertEquals(
            RuneBehaviorTiming(durationMs = 2_000L, cooldownMs = 4_000L),
            custom.timingFor(RuneBehaviorEventType.LevelUp),
        )

        val first = accept(
            state = RuneBehaviorState(),
            type = RuneBehaviorEventType.QuestClaimed,
            nowMs = 1_000L,
            identity = "quest-1",
            config = custom,
        )
        assertEquals(1_500L, first.state.reaction?.endsAtMs)
        assertNotNull(RuneBehaviorEngine.activeReaction(first.state, 1_499L))
        assertNull(RuneBehaviorEngine.activeReaction(first.state, 1_500L))

        val tooEarly = RuneBehaviorEngine.onEvent(
            state = first.state,
            event = event(RuneBehaviorEventType.QuestClaimed, "quest-2"),
            nowMs = 1_699L,
            config = custom,
        )
        assertFalse(tooEarly.accepted)
        assertEquals(RuneBehaviorRejectionReason.COOLDOWN_ACTIVE, tooEarly.rejectionReason)

        val allowed = RuneBehaviorEngine.onEvent(
            state = first.state,
            event = event(RuneBehaviorEventType.QuestClaimed, "quest-2"),
            nowMs = 1_700L,
            config = custom,
        )
        assertTrue(allowed.accepted)
    }

    @Test
    fun blankIdentity_isRejected() {
        val state = RuneBehaviorState()
        val result = RuneBehaviorEngine.onEvent(
            state = state,
            event = RuneBehaviorEvent(RuneBehaviorEventType.QuestClaimed, "   "),
            nowMs = 1_000L,
            config = config,
        )

        assertFalse(result.accepted)
        assertEquals(RuneBehaviorRejectionReason.INVALID_IDENTITY, result.rejectionReason)
        assertEquals(state, result.state)
    }

    @Test
    fun negativeTimestamp_isClampedSafely() {
        val result = accept(
            state = RuneBehaviorState(),
            type = RuneBehaviorEventType.QuestClaimed,
            nowMs = -500L,
            identity = "quest-1",
        )

        assertEquals(0L, result.state.reaction?.startedAtMs)
        assertEquals(1_400L, result.state.reaction?.endsAtMs)
        assertEquals(
            RuneBehaviorEventType.QuestClaimed,
            RuneBehaviorEngine.activeReaction(result.state, 0L)?.type,
        )
        assertNull(RuneBehaviorEngine.activeReaction(result.state, 1_400L))
    }

    @Test
    fun outOfOrderTimestamp_isRejectedWithoutChangingState() {
        val accepted = accept(
            state = RuneBehaviorState(),
            type = RuneBehaviorEventType.QuestClaimed,
            nowMs = 1_000L,
            identity = "quest-1",
        )

        val outOfOrder = RuneBehaviorEngine.onEvent(
            state = accepted.state,
            event = event(RuneBehaviorEventType.LevelUp, "level-1"),
            nowMs = 999L,
            config = config,
        )

        assertFalse(outOfOrder.accepted)
        assertEquals(RuneBehaviorRejectionReason.OUT_OF_ORDER_TIMESTAMP, outOfOrder.rejectionReason)
        assertEquals(accepted.state, outOfOrder.state)
    }

    @Test
    fun sameTimestamp_allowsHigherPriorityReplacement() {
        val first = accept(
            state = RuneBehaviorState(),
            type = RuneBehaviorEventType.CustomizationChanged,
            nowMs = 1_000L,
            identity = "style-1",
        )
        val second = accept(
            state = first.state,
            type = RuneBehaviorEventType.LevelUp,
            nowMs = 1_000L,
            identity = "level-1",
        )

        assertEquals(RuneBehaviorEventType.LevelUp, second.state.reaction?.type)
        assertEquals(1_000L, second.state.reaction?.startedAtMs)
        assertEquals(3_000L, second.state.reaction?.endsAtMs)
    }

    @Test
    fun extremeDurationsAndCooldowns_saturateWithoutOverflow() {
        val extreme = RuneBehaviorConfig(
            timingByType = mapOf(
                RuneBehaviorEventType.LevelUp to RuneBehaviorTiming(
                    durationMs = Long.MAX_VALUE,
                    cooldownMs = Long.MAX_VALUE,
                ),
            ),
        )

        val accepted = accept(
            state = RuneBehaviorState(),
            type = RuneBehaviorEventType.LevelUp,
            nowMs = 100L,
            identity = "level-1",
            config = extreme,
        )

        assertEquals(Long.MAX_VALUE, accepted.state.reaction?.endsAtMs)
        assertEquals(
            Long.MAX_VALUE - 200L,
            RuneBehaviorEngine.cooldownRemainingMs(
                accepted.state,
                RuneBehaviorEventType.LevelUp,
                200L,
                extreme,
            ),
        )
        assertEquals(
            RuneBehaviorEventType.LevelUp,
            RuneBehaviorEngine.activeReaction(accepted.state, Long.MAX_VALUE - 1L)?.type,
        )
        assertNull(RuneBehaviorEngine.activeReaction(accepted.state, Long.MAX_VALUE))
    }

    @Test
    fun zeroDurationAndNegativeCooldown_areClampedSafely() {
        val clamped = RuneBehaviorConfig(
            timingByType = mapOf(
                RuneBehaviorEventType.QuestClaimed to RuneBehaviorTiming(
                    durationMs = 0L,
                    cooldownMs = -250L,
                ),
            ),
        )

        val first = accept(
            state = RuneBehaviorState(),
            type = RuneBehaviorEventType.QuestClaimed,
            nowMs = 1_000L,
            identity = "quest-1",
            config = clamped,
        )

        assertEquals(1_000L, first.state.reaction?.endsAtMs)
        assertNull(RuneBehaviorEngine.activeReaction(first.state, 1_000L))
        assertEquals(
            RuneExpression.Neutral,
            RuneBehaviorEngine.displayedExpression(first.state, 1_000L),
        )
        assertEquals(
            0L,
            RuneBehaviorEngine.cooldownRemainingMs(
                first.state,
                RuneBehaviorEventType.QuestClaimed,
                1_000L,
                clamped,
            ),
        )

        val second = accept(
            state = first.state,
            type = RuneBehaviorEventType.QuestClaimed,
            nowMs = 1_000L,
            identity = "quest-2",
            config = clamped,
        )
        assertEquals(2, second.state.rememberedEventIdentities.size)
    }
}
