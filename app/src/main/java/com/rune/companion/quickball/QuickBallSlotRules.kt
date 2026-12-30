package com.rune.companion.quickball

/**
 * Pure rules for Quick Ball slots.
 *
 * Each slot is one wheel page containing up to [SLOT_CAPACITY] actions.
 * The number of slots is derived from the number of enabled actions:
 * 1-5 actions = 1 slot, 6-10 actions = 2 slots. Actions are never duplicated.
 */
object QuickBallSlotRules {
    const val SLOT_CAPACITY = 5
    val MAX_SLOT_COUNT: Int =
        (QuickBallAction.entries.size + SLOT_CAPACITY - 1) / SLOT_CAPACITY

    fun defaultSlots(): List<List<QuickBallAction>> =
        pagesFromFlat(QuickBallAction.wheelOrder)

    /**
     * Splits an ordered flat action list into slot pages of at most
     * [SLOT_CAPACITY] items, dropping any duplicate occurrences.
     */
    fun pagesFromFlat(actions: List<QuickBallAction>): List<List<QuickBallAction>> {
        val distinct = actions.distinct()
        if (distinct.isEmpty()) return emptyList()
        return distinct.chunked(SLOT_CAPACITY).take(MAX_SLOT_COUNT)
    }

    /**
     * Normalizes persisted slot pages:
     * - ignores empty pages and drops duplicate actions globally
     * - keeps at most [MAX_SLOT_COUNT] slots of up to [SLOT_CAPACITY] items
     * - keeps one slot when there are 5 or fewer actions
     * - requires two slots when there are more than 5 actions
     * Valid two-slot pages keep their membership; malformed pages are
     * repacked in order without losing actions.
     */
    fun sanitizeSlots(rawSlots: List<List<QuickBallAction>>): List<List<QuickBallAction>> {
        val seen = mutableSetOf<QuickBallAction>()
        val cleaned = mutableListOf<MutableList<QuickBallAction>>()
        var total = 0
        for (page in rawSlots) {
            val cleanPage = mutableListOf<QuickBallAction>()
            for (action in page) {
                if (total >= MAX_SLOT_COUNT * SLOT_CAPACITY) break
                if (!seen.add(action)) continue
                cleanPage += action
                total++
            }
            if (cleanPage.isNotEmpty()) cleaned += cleanPage
        }
        if (total == 0) return emptyList()

        if (total <= SLOT_CAPACITY) {
            return listOf(cleaned.flatten())
        }
        if (cleaned.size == MAX_SLOT_COUNT && cleaned.all { it.size <= SLOT_CAPACITY }) {
            return cleaned.map { it.toList() }
        }
        return cleaned.flatten().chunked(SLOT_CAPACITY).take(MAX_SLOT_COUNT)
    }

    fun encodeSlots(slots: List<List<QuickBallAction>>): String =
        sanitizeSlots(slots).joinToString("|") { page ->
            page.joinToString(",") { it.name }
        }

    fun decodeSlots(encoded: String?): List<List<QuickBallAction>> {
        if (encoded == null) return defaultSlots()
        if (encoded.isEmpty()) return emptyList()
        val byName = QuickBallAction.entries.associateBy { it.name }
        val pages = encoded.split('|').map { page ->
            page.split(',')
                .mapNotNull { token -> byName[token.trim()] }
        }
        return sanitizeSlots(pages)
    }

    /** Migrates the legacy enabled-action names, preserving every enabled action. */
    fun migrateFromEnabledNames(savedNames: Set<String>?): List<List<QuickBallAction>> {
        if (savedNames == null) return defaultSlots()
        val enabled = QuickBallItemSelection.sanitize(savedNames)
        return pagesFromFlat(QuickBallItemSelection.orderedWheelActions(enabled))
    }

    /**
     * Migrates the rejected single-action slot preference, which stored an
     * unordered set of action names. The actions are kept in wheel order.
     */
    fun migrateFromLegacySlotNames(savedNames: Set<String>?): List<List<QuickBallAction>> {
        if (savedNames == null) return defaultSlots()
        val byName = QuickBallAction.entries.associateBy { it.name }
        val enabled = savedNames.mapNotNull { byName[it] }.toSet()
        return pagesFromFlat(QuickBallItemSelection.orderedWheelActions(enabled))
    }

    fun allAssigned(slots: List<List<QuickBallAction>>): List<QuickBallAction> =
        slots.flatten()

    fun slotIndexForAction(
        slots: List<List<QuickBallAction>>,
        action: QuickBallAction,
    ): Int? = slots.indexOfFirst { action in it }.takeIf { it >= 0 }

    /**
     * Places [newAction] into [slotIndex].
     *
     * When [targetAction] is null the action is added to an empty slot position
     * (or a new slot is appended once the current slots are full). When
     * [newAction] already exists in another slot, moving/swapping preserves the
     * no-duplicates rule. Replacing with an unassigned action leaves the
     * previous action unassigned.
     */
    fun placeAction(
        slots: List<List<QuickBallAction>>,
        slotIndex: Int,
        targetAction: QuickBallAction?,
        newAction: QuickBallAction,
    ): List<List<QuickBallAction>> {
        val current = sanitizeSlots(slots)
        if (slotIndex !in 0 until MAX_SLOT_COUNT) return current
        if (targetAction == newAction) return current

        if (targetAction != null) {
            val targetPage = current.getOrNull(slotIndex) ?: return current
            if (targetAction !in targetPage) return current
        } else {
            if (slotIndex > current.size) return current
            if (slotIndex == current.size) {
                if (current.size >= MAX_SLOT_COUNT) return current
                val canStartNewSlot = current.isEmpty() ||
                    allAssigned(current).size >= SLOT_CAPACITY
                if (!canStartNewSlot) return current
                if (slotIndexForAction(current, newAction) != null) return current
                return sanitizeSlots(current + listOf(listOf(newAction)))
            }
            if (current[slotIndex].size >= SLOT_CAPACITY) return current
        }

        val pages = current.map { it.toMutableList() }.toMutableList()
        var sourceSlot = -1
        var sourcePosition = -1
        for (pageIndex in pages.indices) {
            val position = pages[pageIndex].indexOf(newAction)
            if (position >= 0) {
                sourceSlot = pageIndex
                sourcePosition = position
                break
            }
        }

        if (targetAction == null) {
            if (sourceSlot == slotIndex) return current
            if (sourceSlot >= 0) {
                pages[sourceSlot].removeAt(sourcePosition)
            }
            if (pages[slotIndex].size >= SLOT_CAPACITY) return current
            pages[slotIndex].add(newAction)
            return sanitizeSlots(pages)
        }

        val targetPosition = pages[slotIndex].indexOf(targetAction)
        if (targetPosition < 0) return current
        if (sourceSlot < 0) {
            pages[slotIndex][targetPosition] = newAction
        } else {
            pages[slotIndex][targetPosition] = newAction
            pages[sourceSlot][sourcePosition] = targetAction
        }
        return sanitizeSlots(pages)
    }

    fun removeAction(
        slots: List<List<QuickBallAction>>,
        slotIndex: Int,
        action: QuickBallAction,
    ): List<List<QuickBallAction>> {
        val current = sanitizeSlots(slots)
        val page = current.getOrNull(slotIndex) ?: return current
        if (action !in page) return current
        val pages = current.map { it.toMutableList() }.toMutableList()
        pages[slotIndex].remove(action)
        return sanitizeSlots(pages)
    }
}
