package com.rune.companion.quickball

/** Pure rules for the user's enabled Quick Ball action selection. */
object QuickBallItemSelection {
    val allEnabled: Set<QuickBallAction> = QuickBallAction.wheelOrder.toSet()

    /** A missing preference means an upgrade from an earlier version: keep all actions. */
    fun sanitize(savedNames: Set<String>?): Set<QuickBallAction> {
        if (savedNames == null) return allEnabled
        val byName = QuickBallAction.entries.associateBy { it.name }
        return savedNames.mapNotNull { byName[it] }.toSet()
    }

    fun encode(enabled: Set<QuickBallAction>): Set<String> =
        enabled.map { it.name }.toSet()

    fun orderedWheelActions(enabled: Set<QuickBallAction>): List<QuickBallAction> =
        QuickBallAction.wheelOrder.filter { it in enabled }
}
