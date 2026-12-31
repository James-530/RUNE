package com.rune.companion.bond

import com.rune.companion.quests.QuestClaimRecord
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object BondEngine {
    fun progressFor(totalPoints: Long): BondProgress {
        val safePoints = totalPoints.coerceAtLeast(0L)
        val currentLevel = BondCatalog.levels.lastOrNull { safePoints >= it.threshold }
            ?: BondCatalog.levels.first()
        val nextLevel = BondCatalog.levels.firstOrNull { it.level > currentLevel.level }
        return BondProgress(
            level = currentLevel.level,
            totalPoints = safePoints,
            levelThreshold = currentLevel.threshold,
            nextThreshold = nextLevel?.threshold,
            pointsIntoLevel = (safePoints - currentLevel.threshold).coerceAtLeast(0L),
            pointsForNextLevel = if (nextLevel == null) {
                0L
            } else {
                (nextLevel.threshold - safePoints).coerceAtLeast(0L)
            },
        )
    }

    fun recordInteraction(
        state: BondState,
        today: String,
        hasCompletedQuestToday: Boolean = false,
    ): BondState {
        if (today.isBlank()) return state
        val lastInteractionDate = state.interactionDate
        if (lastInteractionDate != null && today < lastInteractionDate) return state

        val sameDay = lastInteractionDate == today
        val interactionsToday = if (sameDay) {
            state.interactionsToday.coerceIn(0, BondCatalog.DAILY_INTERACTION_CAP)
        } else {
            0
        }
        if (interactionsToday >= BondCatalog.DAILY_INTERACTION_CAP) return state

        val lastQuestInteractionDate = state.questInteractionDate
        val questBonusEligible = hasCompletedQuestToday &&
            (lastQuestInteractionDate == null || today > lastQuestInteractionDate)

        var updated = state.copy(
            interactionDate = today,
            interactionsToday = interactionsToday + 1,
        )
        var points = BondCatalog.INTERACTION_POINTS
        if (questBonusEligible) {
            updated = updated.copy(questInteractionDate = today)
            points += BondCatalog.QUEST_INTERACTION_BONUS_POINTS
        }
        return addPoints(updated, points)
    }

    fun recordGreeting(state: BondState, today: String): BondState {
        if (today.isBlank()) return state
        val lastGreetingDate = state.greetingDate
        if (lastGreetingDate != null && today <= lastGreetingDate) return state
        val lastInteractionDate = state.interactionDate
        if (lastInteractionDate != null && today < lastInteractionDate) return state
        val interactionsToday = if (lastInteractionDate == today) {
            state.interactionsToday.coerceIn(0, BondCatalog.DAILY_INTERACTION_CAP)
        } else {
            0
        }
        if (interactionsToday >= BondCatalog.DAILY_INTERACTION_CAP) return state

        return addPoints(
            state.copy(greetingDate = today),
            BondCatalog.GREETING_POINTS,
        )
    }

    fun recordRitualCompletion(
        state: BondState,
        today: String,
        ritualKey: String,
    ): BondState {
        if (today.isBlank() || ritualKey.isBlank()) return state
        val key = "$today|$ritualKey"
        if (key in state.processedRitualKeys) return state
        val lastInteractionDate = state.interactionDate
        if (lastInteractionDate != null && today < lastInteractionDate) return state

        val sameDay = lastInteractionDate == today
        val interactionsToday = if (sameDay) {
            state.interactionsToday.coerceIn(0, BondCatalog.DAILY_INTERACTION_CAP)
        } else {
            0
        }
        if (interactionsToday >= BondCatalog.DAILY_INTERACTION_CAP) {
            return state.copy(processedRitualKeys = state.processedRitualKeys + key)
        }

        val updated = state.copy(
            processedRitualKeys = state.processedRitualKeys + key,
            interactionDate = today,
            interactionsToday = interactionsToday + 1,
        )
        return addPoints(updated, BondCatalog.RITUAL_POINTS)
    }

    fun recordDailyVisit(state: BondState, today: String): BondState {
        if (today.isBlank()) return state
        val lastVisitDate = state.lastVisitDate
        if (lastVisitDate == null) {
            return state.copy(lastVisitDate = today)
        }
        if (today <= lastVisitDate) return state
        val daysAway = calendarDaysBetween(lastVisitDate, today)
        val points = BondCatalog.DAILY_RETURN_POINTS +
            if (daysAway >= BondCatalog.ABSENCE_BONUS_DAYS) {
                BondCatalog.ABSENCE_BONUS_POINTS
            } else {
                0L
            }
        return addPoints(
            state.copy(lastVisitDate = today),
            points,
        )
    }

    fun synchronizeClaims(
        state: BondState,
        claims: List<QuestClaimRecord>,
    ): BondState {
        val uniqueKeys = claims
            .asSequence()
            .map { claimKey(it) }
            .distinct()
            .sorted()
            .toList()
        val newKeys = uniqueKeys.filter { it !in state.processedClaimKeys }
        if (newKeys.isEmpty()) return state

        val gainedPoints = saturatingMultiply(newKeys.size.toLong(), BondCatalog.CLAIM_POINTS)
        val updated = state.copy(
            processedClaimKeys = state.processedClaimKeys + newKeys,
        )
        return addPoints(updated, gainedPoints)
    }

    fun dismissMilestone(state: BondState): BondState =
        if (state.pendingMilestoneLevel == null) {
            state
        } else {
            state.copy(pendingMilestoneLevel = null)
        }

    private fun addPoints(state: BondState, points: Long): BondState {
        if (points <= 0L) return state
        val previousLevel = progressFor(state.totalPoints).level
        val newTotalPoints = saturatingAdd(state.totalPoints, points)
        val newLevel = progressFor(newTotalPoints).level
        val pendingMilestoneLevel = if (newLevel > previousLevel) {
            maxOf(state.pendingMilestoneLevel ?: 0, newLevel)
        } else {
            state.pendingMilestoneLevel
        }
        return state.copy(
            totalPoints = newTotalPoints,
            pendingMilestoneLevel = pendingMilestoneLevel,
        )
    }

    private fun claimKey(record: QuestClaimRecord): String =
        "${record.date}|${record.questId}"

    private fun calendarDaysBetween(from: String, to: String): Long =
        runCatching {
            ChronoUnit.DAYS.between(LocalDate.parse(from), LocalDate.parse(to))
        }.getOrDefault(0L)

    private fun saturatingAdd(value: Long, delta: Long): Long {
        if (delta <= 0L) return value
        if (value > Long.MAX_VALUE - delta) return Long.MAX_VALUE
        return value + delta
    }

    private fun saturatingMultiply(value: Long, factor: Long): Long {
        if (value <= 0L || factor <= 0L) return 0L
        if (value > Long.MAX_VALUE / factor) return Long.MAX_VALUE
        return value * factor
    }
}
