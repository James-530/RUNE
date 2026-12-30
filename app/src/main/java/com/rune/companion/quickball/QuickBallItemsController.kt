package com.rune.companion.quickball

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object QuickBallItemsController {
    private val _enabled = MutableStateFlow(QuickBallItemSelection.allEnabled)
    val enabled: StateFlow<Set<QuickBallAction>> = _enabled.asStateFlow()

    fun refresh(context: Context): Set<QuickBallAction> {
        val loaded = QuickBallItemsStore(context).load()
        _enabled.value = loaded
        return loaded
    }

    fun setEnabled(
        context: Context,
        action: QuickBallAction,
        enabled: Boolean,
    ): Set<QuickBallAction> {
        val current = QuickBallItemsStore(context).load()
        val updated = if (enabled) current + action else current - action
        QuickBallItemsStore(context).save(updated)
        _enabled.value = updated
        context.applicationContext.sendBroadcast(
            Intent(ACTION_ITEMS_CHANGED).setPackage(context.packageName),
        )
        return updated
    }

    internal const val ACTION_ITEMS_CHANGED = "com.rune.companion.quickball.action.ITEMS_CHANGED"
}
