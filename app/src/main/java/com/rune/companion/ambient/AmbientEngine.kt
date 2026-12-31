package com.rune.companion.ambient

import com.rune.companion.behavior.RuneDialogue
import com.rune.companion.ui.character.RuneExpression

enum class AmbientAction(val expression: RuneExpression) {
    HEAD_SWAY(RuneExpression.Thinking),
    LOOK_AROUND(RuneExpression.Curious),
    CURIOUS_GLANCE(RuneExpression.Curious),
    PRESENCE_ACKNOWLEDGMENT(RuneExpression.Happy),
}

data class AmbientMoment(
    val action: AmbientAction,
    val expression: RuneExpression,
    val dialogue: RuneDialogue? = null,
)

object AmbientEngine {
    const val DEFAULT_IDLE_DELAY_MS = 12_000L
    const val REDUCED_IDLE_DELAY_MS = 24_000L
    const val NORMAL_DIALOGUE_EVERY = 6
    const val REDUCED_DIALOGUE_EVERY = 8

    val ambientDialogues: List<RuneDialogue> = listOf(
        RuneDialogue.AmbientQuietPresence,
        RuneDialogue.AmbientGentleCheckIn,
        RuneDialogue.AmbientQuietCompanion,
        RuneDialogue.AmbientTakeYourTime,
    )

    private val normalActions: List<AmbientAction> = listOf(
        AmbientAction.HEAD_SWAY,
        AmbientAction.LOOK_AROUND,
        AmbientAction.CURIOUS_GLANCE,
        AmbientAction.HEAD_SWAY,
        AmbientAction.LOOK_AROUND,
    )

    private val reducedActions: List<AmbientAction> = listOf(
        AmbientAction.HEAD_SWAY,
        AmbientAction.HEAD_SWAY,
        AmbientAction.LOOK_AROUND,
        AmbientAction.HEAD_SWAY,
    )

    fun idleDelayMs(settings: AmbientSettings): Long? = when {
        !settings.enabled -> null
        settings.reducedActivity -> REDUCED_IDLE_DELAY_MS
        else -> DEFAULT_IDLE_DELAY_MS
    }

    fun motionScale(settings: AmbientSettings): Float = when {
        !settings.enabled -> 0f
        settings.reducedActivity -> 0.5f
        else -> 1f
    }

    fun isDialogueMoment(momentIndex: Long, settings: AmbientSettings): Boolean {
        if (!settings.enabled || momentIndex <= 0L) return false
        val every = dialogueEvery(settings).toLong()
        return momentIndex % every == every - 1L
    }

    fun dialogueIndex(momentIndex: Long, settings: AmbientSettings): Int {
        val every = dialogueEvery(settings).toLong()
        val normalizedIndex = momentIndex.coerceAtLeast(0L)
        if (!isDialogueMoment(normalizedIndex, settings)) {
            return Math.floorMod(normalizedIndex, ambientDialogues.size.toLong()).toInt()
        }
        return Math.floorMod(normalizedIndex / every, ambientDialogues.size.toLong()).toInt()
    }

    fun nextMoment(momentIndex: Long, settings: AmbientSettings): AmbientMoment? {
        if (!settings.enabled) return null
        val index = momentIndex.coerceAtLeast(0L)
        if (isDialogueMoment(index, settings)) {
            return AmbientMoment(
                action = AmbientAction.PRESENCE_ACKNOWLEDGMENT,
                expression = AmbientAction.PRESENCE_ACKNOWLEDGMENT.expression,
                dialogue = ambientDialogues[dialogueIndex(index, settings)],
            )
        }
        val actions = if (settings.reducedActivity) reducedActions else normalActions
        val action = actions[Math.floorMod(index, actions.size.toLong()).toInt()]
        return AmbientMoment(
            action = action,
            expression = action.expression,
        )
    }

    private fun dialogueEvery(settings: AmbientSettings): Int =
        if (settings.reducedActivity) REDUCED_DIALOGUE_EVERY else NORMAL_DIALOGUE_EVERY
}
