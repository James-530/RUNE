package com.rune.companion.dashboard

import com.rune.companion.behavior.RuneAwarenessCue
import com.rune.companion.behavior.RuneAwarenessCueType
import com.rune.companion.behavior.RuneDialogue
import java.time.LocalDate

enum class HomeGreetingKind {
    WELCOME,
    QUESTS_PROGRESS,
    ALL_QUESTS_COMPLETE,
    ALL_RITUALS_COMPLETE,
    LEVEL_UP_AVAILABLE,
    PENDING_ACTIVITIES,
}

data class HomeGreeting(
    val kind: HomeGreetingKind,
    val dialogue: RuneDialogue,
)

object HomeGreetingEngine {
    fun currentRotationSeed(date: LocalDate = LocalDate.now()): Int = date.dayOfYear

    fun resolve(
        overview: DailyOverview,
        rotationSeed: Int = 0,
    ): HomeGreeting {
        val kind = selectKind(overview)
        return HomeGreeting(
            kind = kind,
            dialogue = dialogueFor(kind, rotationSeed),
        )
    }

    fun selectKind(overview: DailyOverview): HomeGreetingKind = when {
        overview.levelUpAvailable -> HomeGreetingKind.LEVEL_UP_AVAILABLE
        overview.allRitualsComplete -> HomeGreetingKind.ALL_RITUALS_COMPLETE
        overview.allQuestsComplete -> HomeGreetingKind.ALL_QUESTS_COMPLETE
        overview.questsCompleted > 0 -> HomeGreetingKind.QUESTS_PROGRESS
        overview.completedActivities == 0 -> HomeGreetingKind.WELCOME
        overview.pendingActivities.isNotEmpty() -> HomeGreetingKind.PENDING_ACTIVITIES
        else -> HomeGreetingKind.WELCOME
    }

    fun dialogueFor(
        kind: HomeGreetingKind,
        rotationSeed: Int,
    ): RuneDialogue {
        val lines = linesFor(kind)
        val index = Math.floorMod(rotationSeed, lines.size)
        return lines[index]
    }

    fun linesFor(kind: HomeGreetingKind): List<RuneDialogue> = when (kind) {
        HomeGreetingKind.WELCOME -> listOf(
            RuneDialogue.HomeWelcome,
            RuneDialogue.HomeWelcomeCalm,
        )

        HomeGreetingKind.QUESTS_PROGRESS -> listOf(
            RuneDialogue.HomeQuestsProgress,
            RuneDialogue.HomeQuestsMomentum,
        )

        HomeGreetingKind.ALL_QUESTS_COMPLETE -> listOf(
            RuneDialogue.HomeQuestsComplete,
        )

        HomeGreetingKind.ALL_RITUALS_COMPLETE -> listOf(
            RuneDialogue.RitualAllComplete,
        )

        HomeGreetingKind.LEVEL_UP_AVAILABLE -> listOf(
            RuneDialogue.HomeLevelUpReady,
        )

        HomeGreetingKind.PENDING_ACTIVITIES -> listOf(
            RuneDialogue.HomePendingGentle,
            RuneDialogue.HomePendingNoRush,
        )
    }

    fun shouldPreferAwareness(cue: RuneAwarenessCue?): Boolean =
        cue != null && cue.type != RuneAwarenessCueType.PENDING_QUESTS

    fun shouldShowDynamicGreeting(
        activeDialogue: RuneDialogue?,
        awarenessCue: RuneAwarenessCue?,
    ): Boolean = activeDialogue == null && !shouldPreferAwareness(awarenessCue)
}
