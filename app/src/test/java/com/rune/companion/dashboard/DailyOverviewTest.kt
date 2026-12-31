package com.rune.companion.dashboard

import com.rune.companion.behavior.RuneAwarenessCue
import com.rune.companion.behavior.RuneAwarenessCueType
import com.rune.companion.behavior.RuneBehaviorController
import com.rune.companion.behavior.RuneBehaviorEngine
import com.rune.companion.behavior.RuneBehaviorEvent
import com.rune.companion.behavior.RuneBehaviorEventType
import com.rune.companion.behavior.RuneBehaviorState
import com.rune.companion.behavior.RuneDialogue
import com.rune.companion.behavior.RuneForegroundInput
import com.rune.companion.behavior.RuneForegroundOutput
import com.rune.companion.bond.BondEngine
import com.rune.companion.bond.BondProgress
import com.rune.companion.bond.BondUiState
import com.rune.companion.progression.LevelProgress
import com.rune.companion.progression.LevelUpEvent
import com.rune.companion.progression.ProgressionUiState
import com.rune.companion.quests.DailyQuestCatalog
import com.rune.companion.quests.DailyQuestItem
import com.rune.companion.quests.DailyQuestsUiState
import com.rune.companion.rituals.DailyRitualUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyOverviewTest {
    private val today = "2026-12-31"

    private fun questItem(
        index: Int,
        completed: Boolean = false,
        claimed: Boolean = false,
    ): DailyQuestItem {
        val definition = DailyQuestCatalog.quests[index]
        return DailyQuestItem(
            definition = definition,
            progress = if (completed) definition.target else 0,
            completed = completed,
            claimed = claimed,
        )
    }

    private fun questsState(
        items: List<DailyQuestItem>,
        loaded: Boolean = true,
    ): DailyQuestsUiState = DailyQuestsUiState(
        activeDate = if (loaded) today else null,
        quests = items,
        loaded = loaded,
    )

    private fun ritualsState(
        completedCount: Int,
        totalCount: Int = 3,
        loaded: Boolean = true,
    ): DailyRitualUiState = DailyRitualUiState(
        loaded = loaded,
        activeDate = if (loaded) today else null,
        items = emptyList(),
        completedCount = completedCount,
        totalCount = totalCount,
    )

    private fun bondState(loaded: Boolean = true, points: Long = 30L): BondUiState = BondUiState(
        loaded = loaded,
        progress = BondEngine.progressFor(points),
    )

    private fun progressionState(
        loaded: Boolean = true,
        totalXp: Long = 140L,
        pendingLevelUp: LevelUpEvent? = null,
    ): ProgressionUiState = ProgressionUiState(
        loaded = loaded,
        progress = if (loaded) {
            com.rune.companion.progression.ProgressionEngine.levelProgress(totalXp)
        } else {
            LevelProgress()
        },
        pendingLevelUp = pendingLevelUp,
    )

    private fun overview(
        quests: DailyQuestsUiState = questsState(
            List(DailyQuestCatalog.quests.size) { index -> questItem(index) },
        ),
        rituals: DailyRitualUiState = ritualsState(completedCount = 0),
        bond: BondUiState = bondState(),
        progression: ProgressionUiState = progressionState(),
    ): DailyOverview = DailyOverviewEngine.build(quests, rituals, bond, progression)

    @Test
    fun emptyDailyStates_produceZeroProgressAndWelcomeGreeting() {
        val state = overview(
            progression = progressionState(totalXp = 0L),
            bond = bondState(points = 0L),
        )

        assertTrue(state.anyLoaded)
        assertEquals(0, state.questsCompleted)
        assertEquals(0, state.questsClaimed)
        assertEquals(DailyQuestCatalog.quests.size, state.questsTotal)
        assertEquals(0, state.ritualsCompleted)
        assertEquals(0, state.completedActivities)
        assertEquals(DailyQuestCatalog.quests.size + 3, state.totalActivities)
        assertEquals(0f, state.overallFraction, 0.0001f)
        assertEquals(0, state.overallPercent)
        assertEquals(
            listOf(
                PendingActivity(PendingActivityType.QUESTS_REMAINING, DailyQuestCatalog.quests.size),
                PendingActivity(PendingActivityType.RITUALS_REMAINING, 3),
            ),
            state.pendingActivities,
        )
        assertEquals(HomeGreetingKind.WELCOME, HomeGreetingEngine.selectKind(state))
        assertEquals(RuneDialogue.HomeWelcome, HomeGreetingEngine.resolve(state, 0).dialogue)
    }

    @Test
    fun questAndRitualProgress_updatesOverviewAndPendingActivities() {
        val beforeClaim = overview(
            quests = questsState(
                listOf(
                    questItem(0, completed = true, claimed = true),
                    questItem(1, completed = true, claimed = false),
                    questItem(2, completed = false, claimed = false),
                ),
            ),
            rituals = ritualsState(completedCount = 1),
        )

        assertEquals(2, beforeClaim.questsCompleted)
        assertEquals(1, beforeClaim.questsClaimed)
        assertEquals(1, beforeClaim.questsReadyToClaim)
        assertEquals(1, beforeClaim.questsRemaining)
        assertEquals(1, beforeClaim.ritualsCompleted)
        assertEquals(2, beforeClaim.ritualsRemaining)
        assertEquals(3, beforeClaim.completedActivities)
        assertEquals(6, beforeClaim.totalActivities)
        assertEquals(0.5f, beforeClaim.overallFraction, 0.0001f)
        assertEquals(50, beforeClaim.overallPercent)
        assertEquals(
            listOf(
                PendingActivity(PendingActivityType.QUEST_REWARDS_READY, 1),
                PendingActivity(PendingActivityType.QUESTS_REMAINING, 1),
                PendingActivity(PendingActivityType.RITUALS_REMAINING, 2),
            ),
            beforeClaim.pendingActivities,
        )
        assertEquals(HomeGreetingKind.QUESTS_PROGRESS, HomeGreetingEngine.selectKind(beforeClaim))

        val afterClaimAndRitual = overview(
            quests = questsState(
                listOf(
                    questItem(0, completed = true, claimed = true),
                    questItem(1, completed = true, claimed = true),
                    questItem(2, completed = false, claimed = false),
                ),
            ),
            rituals = ritualsState(completedCount = 2),
        )

        assertEquals(2, afterClaimAndRitual.questsClaimed)
        assertEquals(0, afterClaimAndRitual.questsReadyToClaim)
        assertEquals(2, afterClaimAndRitual.ritualsCompleted)
        assertEquals(4, afterClaimAndRitual.completedActivities)
        assertEquals(67, afterClaimAndRitual.overallPercent)
        assertTrue(
            afterClaimAndRitual.pendingActivities.none {
                it.type == PendingActivityType.QUEST_REWARDS_READY
            },
        )
        assertEquals(
            PendingActivity(PendingActivityType.RITUALS_REMAINING, 1),
            afterClaimAndRitual.pendingActivities.last(),
        )
    }

    @Test
    fun allCompleteDailyStates_showFullProgressAndNoPending() {
        val state = overview(
            quests = questsState(
                List(DailyQuestCatalog.quests.size) { index ->
                    questItem(index, completed = true, claimed = true)
                },
            ),
            rituals = ritualsState(completedCount = 3),
        )

        assertTrue(state.allQuestsComplete)
        assertTrue(state.allRitualsComplete)
        assertEquals(1f, state.overallFraction, 0.0001f)
        assertEquals(100, state.overallPercent)
        assertTrue(state.pendingActivities.isEmpty())
        assertEquals(HomeGreetingKind.ALL_RITUALS_COMPLETE, HomeGreetingEngine.selectKind(state))
        assertEquals(
            RuneDialogue.RitualAllComplete,
            HomeGreetingEngine.resolve(state, 0).dialogue,
        )
    }

    @Test
    fun allQuestsOnly_selectsAllQuestsCompleteGreeting() {
        val state = overview(
            quests = questsState(
                List(DailyQuestCatalog.quests.size) { index ->
                    questItem(index, completed = true, claimed = true)
                },
            ),
            rituals = ritualsState(completedCount = 1),
        )

        assertTrue(state.allQuestsComplete)
        assertFalse(state.allRitualsComplete)
        assertEquals(HomeGreetingKind.ALL_QUESTS_COMPLETE, HomeGreetingEngine.selectKind(state))
        assertEquals(RuneDialogue.HomeQuestsComplete, HomeGreetingEngine.resolve(state, 0).dialogue)
    }

    @Test
    fun partialRitualsOnly_selectsPendingActivitiesGreeting() {
        val state = overview(
            rituals = ritualsState(completedCount = 1),
        )

        assertEquals(1, state.completedActivities)
        assertFalse(state.allQuestsComplete)
        assertFalse(state.allRitualsComplete)
        assertEquals(HomeGreetingKind.PENDING_ACTIVITIES, HomeGreetingEngine.selectKind(state))
        val firstLine = HomeGreetingEngine.resolve(state, 0).dialogue
        val secondLine = HomeGreetingEngine.resolve(state, 1).dialogue
        assertEquals(RuneDialogue.HomePendingGentle, firstLine)
        assertEquals(RuneDialogue.HomePendingNoRush, secondLine)
        assertNotEquals(firstLine, secondLine)
    }

    @Test
    fun bondAndPlayerProgression_displayStateAndLevelUpPending() {
        val bondProgress = BondProgress(
            level = 3,
            totalPoints = 80L,
            levelThreshold = 75L,
            nextThreshold = 150L,
            pointsIntoLevel = 5L,
            pointsForNextLevel = 70L,
        )
        val progressionProgress = LevelProgress(
            level = 4,
            totalXp = 640L,
            xpIntoLevel = 40L,
            xpForNextLevel = 400L,
        )
        val state = overview(
            bond = BondUiState(loaded = true, progress = bondProgress),
            progression = ProgressionUiState(
                loaded = true,
                progress = progressionProgress,
                pendingLevelUp = LevelUpEvent(previousLevel = 3, newLevel = 4),
            ),
        )

        assertEquals(3, state.bondLevel)
        assertEquals(80L, state.bondTotalPoints)
        assertEquals(4, state.playerLevel)
        assertEquals(40L, state.xpIntoLevel)
        assertEquals(400L, state.xpForNextLevel)
        assertEquals(640L, state.totalXp)
        assertEquals(0.1f, state.xpFraction, 0.0001f)
        assertTrue(state.levelUpAvailable)
        assertEquals(
            PendingActivityType.LEVEL_UP_AVAILABLE,
            state.pendingActivities.first().type,
        )
        assertEquals(HomeGreetingKind.LEVEL_UP_AVAILABLE, HomeGreetingEngine.selectKind(state))
        assertEquals(RuneDialogue.HomeLevelUpReady, HomeGreetingEngine.resolve(state, 0).dialogue)
    }

    @Test
    fun levelUpAvailable_beatsAllRitualsCompleteAndAllQuestsComplete() {
        val state = overview(
            quests = questsState(
                List(DailyQuestCatalog.quests.size) { index ->
                    questItem(index, completed = true, claimed = true)
                },
            ),
            rituals = ritualsState(completedCount = 3),
            progression = progressionState(pendingLevelUp = LevelUpEvent(1, 2)),
        )

        assertTrue(state.allRitualsComplete)
        assertTrue(state.allQuestsComplete)
        assertEquals(HomeGreetingKind.LEVEL_UP_AVAILABLE, HomeGreetingEngine.selectKind(state))
    }

    @Test
    fun unloadedStates_showDefaultsWithoutLoadingAsProgress() {
        val state = DirtyUnloadedStates.build()

        assertFalse(state.anyLoaded)
        assertEquals(0, state.questsCompleted)
        assertEquals(0, state.questsTotal)
        assertEquals(0, state.ritualsCompleted)
        assertEquals(0, state.ritualsTotal)
        assertEquals(1, state.bondLevel)
        assertEquals(1, state.playerLevel)
        assertEquals(0L, state.xpForNextLevel)
        assertEquals(0f, state.overallFraction, 0.0001f)
        assertTrue(state.pendingActivities.isEmpty())
        assertEquals(HomeGreetingKind.WELCOME, HomeGreetingEngine.selectKind(state))
    }

    private object DirtyUnloadedStates {
        fun build(): DailyOverview = DailyOverviewEngine.build(
            DailyQuestsUiState(),
            DailyRitualUiState(),
            BondUiState(),
            ProgressionUiState(),
        )
    }

    @Test
    fun greetingRotation_cyclesPredictablyPerKind() {
        val multiLineKinds = listOf(
            HomeGreetingKind.WELCOME,
            HomeGreetingKind.QUESTS_PROGRESS,
            HomeGreetingKind.PENDING_ACTIVITIES,
        )
        for (kind in multiLineKinds) {
            val lines = HomeGreetingEngine.linesFor(kind)
            assertEquals(2, lines.size)
            assertEquals(lines[0], HomeGreetingEngine.dialogueFor(kind, 0))
            assertEquals(lines[1], HomeGreetingEngine.dialogueFor(kind, 1))
            assertEquals(lines[0], HomeGreetingEngine.dialogueFor(kind, 2))
            assertEquals(lines[1], HomeGreetingEngine.dialogueFor(kind, -1))
        }
        val singleLineKinds = listOf(
            HomeGreetingKind.ALL_QUESTS_COMPLETE,
            HomeGreetingKind.ALL_RITUALS_COMPLETE,
            HomeGreetingKind.LEVEL_UP_AVAILABLE,
        )
        for (kind in singleLineKinds) {
            val onlyLine = HomeGreetingEngine.dialogueFor(kind, 0)
            assertEquals(onlyLine, HomeGreetingEngine.dialogueFor(kind, 7))
        }
        assertEquals(RuneDialogue.HomeQuestsProgress, HomeGreetingEngine.linesFor(HomeGreetingKind.QUESTS_PROGRESS)[0])
        assertEquals(RuneDialogue.HomeQuestsMomentum, HomeGreetingEngine.linesFor(HomeGreetingKind.QUESTS_PROGRESS)[1])
        assertEquals(RuneDialogue.HomeWelcomeCalm, HomeGreetingEngine.linesFor(HomeGreetingKind.WELCOME)[1])
    }

    @Test
    fun dynamicGreeting_yieldsToActiveDialogueAndContextAwareness() {
        assertTrue(HomeGreetingEngine.shouldShowDynamicGreeting(null, null))
        assertTrue(
            HomeGreetingEngine.shouldShowDynamicGreeting(
                activeDialogue = null,
                awarenessCue = RuneAwarenessCue(RuneAwarenessCueType.PENDING_QUESTS),
            ),
        )
        assertFalse(
            HomeGreetingEngine.shouldShowDynamicGreeting(
                activeDialogue = RuneDialogue.TapRightHere,
                awarenessCue = null,
            ),
        )
        assertTrue(
            HomeGreetingEngine.shouldPreferAwareness(
                RuneAwarenessCue(RuneAwarenessCueType.LONG_ABSENCE),
            ),
        )
        assertTrue(
            HomeGreetingEngine.shouldPreferAwareness(
                RuneAwarenessCue(RuneAwarenessCueType.LATE_NIGHT),
            ),
        )
        assertFalse(
            HomeGreetingEngine.shouldPreferAwareness(
                RuneAwarenessCue(RuneAwarenessCueType.PENDING_QUESTS),
            ),
        )
        assertFalse(HomeGreetingEngine.shouldPreferAwareness(null))
    }

    @Test
    fun behaviorPriorityConflicts_highPriorityReactionWinsAndAwarenessYields() {
        val levelUp = RuneBehaviorEngine.onEvent(
            state = RuneBehaviorState(),
            event = RuneBehaviorEvent(RuneBehaviorEventType.LevelUp, "level-up:2"),
            nowMs = 1_000L,
        )
        assertTrue(levelUp.accepted)

        val blockedHome = RuneBehaviorEngine.onEvent(
            state = levelUp.state,
            event = RuneBehaviorEvent(RuneBehaviorEventType.HomeOpened, "home-1"),
            nowMs = 1_100L,
        )
        assertFalse(blockedHome.accepted)
        assertEquals(RuneBehaviorEventType.LevelUp, blockedHome.state.reaction?.type)

        val afterExpiry = RuneBehaviorEngine.onEvent(
            state = levelUp.state,
            event = RuneBehaviorEvent(RuneBehaviorEventType.HomeOpened, "home-2"),
            nowMs = 3_100L,
        )
        assertTrue(afterExpiry.accepted)
        assertEquals(RuneBehaviorEventType.HomeOpened, afterExpiry.state.reaction?.type)

        val awareness = RuneBehaviorEngine.onEvent(
            state = RuneBehaviorState(),
            event = RuneBehaviorEvent(RuneBehaviorEventType.AwarenessMoment, "awareness-1"),
            nowMs = 1_000L,
        )
        assertTrue(awareness.accepted)
        val homeOverAwareness = RuneBehaviorEngine.onEvent(
            state = awareness.state,
            event = RuneBehaviorEvent(RuneBehaviorEventType.HomeOpened, "home-3"),
            nowMs = 1_100L,
        )
        assertTrue(homeOverAwareness.accepted)
        assertEquals(RuneBehaviorEventType.HomeOpened, homeOverAwareness.state.reaction?.type)
    }

    @Test
    fun repeatedHomeOpenedReaction_isPreventedByCooldown() {
        var nowMs = 1_000L
        val controller = RuneBehaviorController(nowMs = { nowMs })
        assertEquals(
            RuneForegroundOutput.COLD_START,
            controller.onForegroundInput(RuneForegroundInput.STARTED),
        )

        assertTrue(controller.onHomeOpened())
        assertFalse(controller.onHomeOpened())
        nowMs += 4_999L
        assertFalse(controller.onHomeOpened())
        nowMs += 1L
        assertTrue(controller.onHomeOpened())
    }
}
