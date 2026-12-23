package com.rune.companion.progression

import com.rune.companion.quests.QuestClaimRecord

object ProgressionEngine {
    const val XP_PER_LEVEL_STEP = 100L
    private const val MAX_SEARCH_LEVEL = 1_000_000_000

    fun claimKey(record: QuestClaimRecord): String = "${record.date}|${record.questId}"

    fun xpRequiredForNextLevel(level: Int): Long =
        XP_PER_LEVEL_STEP * level.coerceAtLeast(1).toLong()

    fun cumulativeXpForLevel(level: Int): Long {
        val safeLevel = level.coerceAtLeast(1).toLong()
        val steps = safeLevel - 1L
        val triangular = if (steps % 2L == 0L) {
            (steps / 2L) * safeLevel
        } else {
            steps * (safeLevel / 2L)
        }
        return multiplySaturated(triangular, XP_PER_LEVEL_STEP)
    }

    fun levelForXp(totalXp: Long): Int {
        val safeXp = totalXp.coerceAtLeast(0L)
        var low = 1
        var high = MAX_SEARCH_LEVEL
        while (low < high) {
            val mid = low + (high - low + 1) / 2
            if (cumulativeXpForLevel(mid) <= safeXp) {
                low = mid
            } else {
                high = mid - 1
            }
        }
        return low
    }

    fun levelProgress(totalXp: Long): LevelProgress {
        val safeXp = totalXp.coerceAtLeast(0L)
        val level = levelForXp(safeXp)
        val xpIntoLevel = (safeXp - cumulativeXpForLevel(level)).coerceAtLeast(0L)
        return LevelProgress(
            level = level,
            totalXp = safeXp,
            xpIntoLevel = xpIntoLevel,
            xpForNextLevel = xpRequiredForNextLevel(level),
        )
    }

    fun syncClaims(
        state: ProgressionState,
        claims: List<QuestClaimRecord>,
    ): ProgressionSyncResult {
        val processed = state.processedClaimKeys
        val newClaims = claims
            .sortedWith(
                compareBy<QuestClaimRecord> { it.claimedAtEpochMillis }
                    .thenBy { it.date }
                    .thenBy { it.questId }
                    .thenBy { it.rewardXp },
            )
            .distinctBy { claimKey(it) }
            .filter { claimKey(it) !in processed }
        if (newClaims.isEmpty()) {
            return ProgressionSyncResult(state = state, newLevelUp = null)
        }

        val previousLevel = levelForXp(state.totalXp)
        var totalXp = state.totalXp.coerceAtLeast(0L)
        val newlyProcessedKeys = LinkedHashSet<String>()
        for (claim in newClaims) {
            val reward = claim.rewardXp.coerceAtLeast(0)
            totalXp = addSaturated(totalXp, reward.toLong())
            newlyProcessedKeys.add(claimKey(claim))
        }
        val newLevel = levelForXp(totalXp)
        val detectedLevelUp = if (newLevel > previousLevel) {
            LevelUpEvent(previousLevel = previousLevel, newLevel = newLevel)
        } else {
            null
        }
        val updated = state.copy(
            totalXp = totalXp,
            processedClaimKeys = processed + newlyProcessedKeys,
            pendingLevelUp = mergePendingLevelUp(state.pendingLevelUp, detectedLevelUp),
        )
        return ProgressionSyncResult(state = updated, newLevelUp = detectedLevelUp)
    }

    fun synchronizeAndSave(
        currentState: ProgressionState,
        claims: List<QuestClaimRecord>,
        save: (ProgressionState) -> Boolean,
    ): ProgressionSaveResult {
        val sync = syncClaims(currentState, claims)
        return saveIfChanged(currentState, sync.state, save)
    }

    fun dismissPendingLevelUpAndSave(
        currentState: ProgressionState,
        save: (ProgressionState) -> Boolean,
    ): ProgressionSaveResult {
        if (currentState.pendingLevelUp == null) {
            return ProgressionSaveResult(state = currentState, saved = true, changed = false)
        }
        val updated = currentState.copy(pendingLevelUp = null)
        return saveIfChanged(currentState, updated, save)
    }

    private fun saveIfChanged(
        currentState: ProgressionState,
        updatedState: ProgressionState,
        save: (ProgressionState) -> Boolean,
    ): ProgressionSaveResult {
        if (updatedState == currentState) {
            return ProgressionSaveResult(state = currentState, saved = true, changed = false)
        }
        return if (save(updatedState)) {
            ProgressionSaveResult(state = updatedState, saved = true, changed = true)
        } else {
            ProgressionSaveResult(state = currentState, saved = false, changed = true)
        }
    }

    private fun mergePendingLevelUp(
        existing: LevelUpEvent?,
        detected: LevelUpEvent?,
    ): LevelUpEvent? = when {
        existing == null -> detected
        detected == null -> existing
        else -> LevelUpEvent(
            previousLevel = minOf(existing.previousLevel, detected.previousLevel),
            newLevel = maxOf(existing.newLevel, detected.newLevel),
        )
    }

    private fun addSaturated(current: Long, reward: Long): Long {
        if (reward <= 0L) return current
        if (current > Long.MAX_VALUE - reward) return Long.MAX_VALUE
        return current + reward
    }

    private fun multiplySaturated(a: Long, b: Long): Long {
        if (a <= 0L || b <= 0L) return 0L
        if (a > Long.MAX_VALUE / b) return Long.MAX_VALUE
        return a * b
    }
}
