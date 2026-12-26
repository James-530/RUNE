package com.rune.companion.behavior

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RuneForegroundGateTest {
    @Test
    fun firstStart_isColdStartWithoutGreeting() {
        val gate = RuneForegroundGate()

        assertEquals(
            RuneForegroundOutput.COLD_START,
            gate.onInput(RuneForegroundInput.STARTED),
        )
        assertTrue(gate.state.hasStarted)
        assertTrue(gate.state.isStarted)
        assertFalse(gate.state.pendingForegroundReturn)
    }

    @Test
    fun genuineStopThenStart_producesExactlyOneForegroundReturn() {
        val gate = RuneForegroundGate()
        assertEquals(RuneForegroundOutput.COLD_START, gate.onInput(RuneForegroundInput.STARTED))
        assertEquals(RuneForegroundOutput.BACKGROUNDED, gate.onInput(RuneForegroundInput.STOPPED))
        assertFalse(gate.state.isStarted)
        assertTrue(gate.state.pendingForegroundReturn)

        assertEquals(
            RuneForegroundOutput.FOREGROUND_RETURN,
            gate.onInput(RuneForegroundInput.STARTED),
        )
        assertTrue(gate.state.isStarted)
        assertFalse(gate.state.pendingForegroundReturn)

        assertEquals(
            RuneForegroundOutput.IGNORED,
            gate.onInput(RuneForegroundInput.STARTED),
        )
    }

    @Test
    fun configurationChangeStopThenStart_doesNotProduceGreeting() {
        val gate = RuneForegroundGate()
        assertEquals(RuneForegroundOutput.COLD_START, gate.onInput(RuneForegroundInput.STARTED))

        assertEquals(
            RuneForegroundOutput.CONFIGURATION_CHANGE_STOPPED,
            gate.onInput(RuneForegroundInput.CONFIGURATION_CHANGE_STOPPED),
        )
        assertFalse(gate.state.isStarted)
        assertFalse(gate.state.pendingForegroundReturn)

        assertEquals(
            RuneForegroundOutput.IGNORED,
            gate.onInput(RuneForegroundInput.STARTED),
        )
        assertTrue(gate.state.isStarted)
        assertFalse(gate.state.pendingForegroundReturn)
    }

    @Test
    fun duplicateStartWhileStarted_isIgnored() {
        val gate = RuneForegroundGate()
        assertEquals(RuneForegroundOutput.COLD_START, gate.onInput(RuneForegroundInput.STARTED))
        val startedState = gate.state

        assertEquals(RuneForegroundOutput.IGNORED, gate.onInput(RuneForegroundInput.STARTED))
        assertEquals(startedState, gate.state)
    }

    @Test
    fun repeatedStop_doesNotCreateAdditionalPendingReturn() {
        val gate = RuneForegroundGate()
        assertEquals(RuneForegroundOutput.COLD_START, gate.onInput(RuneForegroundInput.STARTED))
        assertEquals(RuneForegroundOutput.BACKGROUNDED, gate.onInput(RuneForegroundInput.STOPPED))
        val stoppedState = gate.state

        assertEquals(RuneForegroundOutput.IGNORED, gate.onInput(RuneForegroundInput.STOPPED))
        assertEquals(stoppedState, gate.state)

        assertEquals(
            RuneForegroundOutput.FOREGROUND_RETURN,
            gate.onInput(RuneForegroundInput.STARTED),
        )
        assertEquals(
            RuneForegroundOutput.IGNORED,
            gate.onInput(RuneForegroundInput.STARTED),
        )
    }

    @Test
    fun repeatedConfigurationChangeStops_areIgnoredAfterFirst() {
        val gate = RuneForegroundGate()
        assertEquals(RuneForegroundOutput.COLD_START, gate.onInput(RuneForegroundInput.STARTED))
        assertEquals(
            RuneForegroundOutput.CONFIGURATION_CHANGE_STOPPED,
            gate.onInput(RuneForegroundInput.CONFIGURATION_CHANGE_STOPPED),
        )
        val stoppedState = gate.state

        assertEquals(
            RuneForegroundOutput.IGNORED,
            gate.onInput(RuneForegroundInput.CONFIGURATION_CHANGE_STOPPED),
        )
        assertEquals(stoppedState, gate.state)

        assertEquals(RuneForegroundOutput.IGNORED, gate.onInput(RuneForegroundInput.STARTED))
        assertEquals(RuneForegroundOutput.BACKGROUNDED, gate.onInput(RuneForegroundInput.STOPPED))
        assertEquals(
            RuneForegroundOutput.FOREGROUND_RETURN,
            gate.onInput(RuneForegroundInput.STARTED),
        )
    }

    @Test
    fun multipleGenuineForegroundReturns_eachEmitOneGreeting() {
        val gate = RuneForegroundGate()
        assertEquals(RuneForegroundOutput.COLD_START, gate.onInput(RuneForegroundInput.STARTED))

        repeat(3) {
            assertEquals(RuneForegroundOutput.BACKGROUNDED, gate.onInput(RuneForegroundInput.STOPPED))
            assertEquals(
                RuneForegroundOutput.FOREGROUND_RETURN,
                gate.onInput(RuneForegroundInput.STARTED),
            )
            assertEquals(RuneForegroundOutput.IGNORED, gate.onInput(RuneForegroundInput.STARTED))
        }
    }

    @Test
    fun freshGateAfterProcessRecreation_isColdStart() {
        val original = RuneForegroundGate()
        assertEquals(RuneForegroundOutput.COLD_START, original.onInput(RuneForegroundInput.STARTED))
        assertEquals(RuneForegroundOutput.BACKGROUNDED, original.onInput(RuneForegroundInput.STOPPED))
        assertTrue(original.state.pendingForegroundReturn)

        val recreated = RuneForegroundGate()
        assertEquals(
            RuneForegroundOutput.COLD_START,
            recreated.onInput(RuneForegroundInput.STARTED),
        )
        assertFalse(recreated.state.pendingForegroundReturn)
        assertEquals(RuneForegroundOutput.BACKGROUNDED, recreated.onInput(RuneForegroundInput.STOPPED))
        assertEquals(
            RuneForegroundOutput.FOREGROUND_RETURN,
            recreated.onInput(RuneForegroundInput.STARTED),
        )
    }

    @Test
    fun stopBeforeFirstStart_isIgnored() {
        val gate = RuneForegroundGate()
        val initialState = gate.state

        assertEquals(RuneForegroundOutput.IGNORED, gate.onInput(RuneForegroundInput.STOPPED))
        assertEquals(initialState, gate.state)
        assertEquals(RuneForegroundOutput.COLD_START, gate.onInput(RuneForegroundInput.STARTED))
    }

    @Test
    fun configurationChangeStopAfterGenuineStop_preservesPendingForegroundReturn() {
        val gate = RuneForegroundGate()
        assertEquals(RuneForegroundOutput.COLD_START, gate.onInput(RuneForegroundInput.STARTED))
        assertEquals(RuneForegroundOutput.BACKGROUNDED, gate.onInput(RuneForegroundInput.STOPPED))

        assertEquals(
            RuneForegroundOutput.IGNORED,
            gate.onInput(RuneForegroundInput.CONFIGURATION_CHANGE_STOPPED),
        )
        assertFalse(gate.state.isStarted)
        assertTrue(gate.state.pendingForegroundReturn)

        assertEquals(
            RuneForegroundOutput.FOREGROUND_RETURN,
            gate.onInput(RuneForegroundInput.STARTED),
        )
    }
}
