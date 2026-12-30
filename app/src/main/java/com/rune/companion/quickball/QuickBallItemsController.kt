package com.rune.companion.quickball

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object QuickBallItemsController {
    private val _slots = MutableStateFlow<List<List<QuickBallAction>>>(emptyList())
    val slots: StateFlow<List<List<QuickBallAction>>> = _slots.asStateFlow()

    private val _enabled = MutableStateFlow<Set<QuickBallAction>>(emptySet())
    val enabled: StateFlow<Set<QuickBallAction>> = _enabled.asStateFlow()

    /** Refreshes slot pages from persistent storage, migrating old preferences if needed. */
    fun refresh(context: Context): List<List<QuickBallAction>> {
        val loaded = QuickBallItemsStore(context).load()
        publish(loaded)
        return loaded
    }

    fun placeAction(
        context: Context,
        slotIndex: Int,
        targetAction: QuickBallAction?,
        newAction: QuickBallAction,
    ): List<List<QuickBallAction>> {
        val store = QuickBallItemsStore(context)
        val current = store.load()
        val updated = QuickBallSlotRules.placeAction(
            slots = current,
            slotIndex = slotIndex,
            targetAction = targetAction,
            newAction = newAction,
        )
        if (updated == current) return current
        if (!store.save(updated)) return current
        publish(updated)
        broadcastChange(context)
        return updated
    }

    fun removeAction(
        context: Context,
        slotIndex: Int,
        action: QuickBallAction,
    ): List<List<QuickBallAction>> {
        val store = QuickBallItemsStore(context)
        val current = store.load()
        val updated = QuickBallSlotRules.removeAction(current, slotIndex, action)
        if (updated == current) return current
        if (!store.save(updated)) return current
        publish(updated)
        broadcastChange(context)
        return updated
    }

    fun removeAction(context: Context, action: QuickBallAction): List<List<QuickBallAction>> {
        val slotIndex = QuickBallSlotRules.slotIndexForAction(_slots.value, action) ?: return _slots.value
        return removeAction(context, slotIndex, action)
    }

    fun isActionAssigned(action: QuickBallAction): Boolean =
        _slots.value.any { action in it }

    fun slotIndexForAction(action: QuickBallAction): Int? =
        QuickBallSlotRules.slotIndexForAction(_slots.value, action)

    private fun publish(slots: List<List<QuickBallAction>>) {
        _slots.value = slots
        _enabled.value = QuickBallSlotRules.allAssigned(slots).toSet()
    }

    private fun broadcastChange(context: Context) {
        context.applicationContext.sendBroadcast(
            Intent(ACTION_ITEMS_CHANGED).setPackage(context.packageName),
        )
    }

    internal const val ACTION_ITEMS_CHANGED = "com.rune.companion.quickball.action.ITEMS_CHANGED"
}
