package com.rune.companion.behavior

/** Explicit lifecycle inputs; adapters translate platform callbacks into these. */
enum class RuneForegroundInput {
    STARTED,
    STOPPED,
    CONFIGURATION_CHANGE_STOPPED,
}

enum class RuneForegroundOutput {
    COLD_START,
    BACKGROUNDED,
    FOREGROUND_RETURN,
    CONFIGURATION_CHANGE_STOPPED,
    IGNORED,
}

data class RuneForegroundGateState(
    val hasStarted: Boolean = false,
    val isStarted: Boolean = false,
    val pendingForegroundReturn: Boolean = false,
)

/**
 * Pure lifecycle state machine for genuine background-to-foreground returns.
 * A fresh instance represents a fresh process, so its first start is always a
 * cold start. Duplicate starts/stops and configuration-change stops never
 * produce a greeting.
 */
class RuneForegroundGate {
    var state: RuneForegroundGateState = RuneForegroundGateState()
        private set

    fun onInput(input: RuneForegroundInput): RuneForegroundOutput = when (input) {
        RuneForegroundInput.STARTED -> onStarted()
        RuneForegroundInput.STOPPED -> onStopped()
        RuneForegroundInput.CONFIGURATION_CHANGE_STOPPED -> onConfigurationChangeStopped()
    }

    private fun onStarted(): RuneForegroundOutput = when {
        !state.hasStarted -> {
            state = RuneForegroundGateState(
                hasStarted = true,
                isStarted = true,
                pendingForegroundReturn = false,
            )
            RuneForegroundOutput.COLD_START
        }

        state.isStarted -> RuneForegroundOutput.IGNORED

        state.pendingForegroundReturn -> {
            state = state.copy(
                isStarted = true,
                pendingForegroundReturn = false,
            )
            RuneForegroundOutput.FOREGROUND_RETURN
        }

        else -> {
            state = state.copy(isStarted = true)
            RuneForegroundOutput.IGNORED
        }
    }

    private fun onStopped(): RuneForegroundOutput = if (!state.isStarted) {
        RuneForegroundOutput.IGNORED
    } else {
        state = state.copy(
            isStarted = false,
            pendingForegroundReturn = true,
        )
        RuneForegroundOutput.BACKGROUNDED
    }

    private fun onConfigurationChangeStopped(): RuneForegroundOutput = if (!state.isStarted) {
        RuneForegroundOutput.IGNORED
    } else {
        state = state.copy(isStarted = false)
        RuneForegroundOutput.CONFIGURATION_CHANGE_STOPPED
    }
}
