package com.rune.companion.ambient

import com.rune.companion.behavior.RuneDialogue
import com.rune.companion.ui.character.RuneExpression
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AmbientModeTest {
    private class FakeAmbientPreferences : AmbientPreferences {
        val values = mutableMapOf<String, Boolean>()
        var saveSucceeds = true

        override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
            values[key] ?: defaultValue

        override fun putBooleans(values: Map<String, Boolean>): Boolean {
            if (!saveSucceeds) return false
            this.values.putAll(values)
            return true
        }
    }

    @Test
    fun defaultSettings_areEnabledWithoutReducedActivity() {
        val settings = AmbientSettings()

        assertTrue(settings.enabled)
        assertFalse(settings.reducedActivity)
        assertFalse(AmbientUiState().loaded)
    }

    @Test
    fun settingsStore_loadsDefaultsAndPersistsChanges() {
        val preferences = FakeAmbientPreferences()
        val store = AmbientSettingsStore(preferences)

        assertEquals(AmbientSettings(enabled = true, reducedActivity = false), store.load())

        assertTrue(store.save(AmbientSettings(enabled = false, reducedActivity = true)))
        assertEquals(AmbientSettings(enabled = false, reducedActivity = true), store.load())

        val reloadedStore = AmbientSettingsStore(preferences)
        assertEquals(AmbientSettings(enabled = false, reducedActivity = true), reloadedStore.load())
    }

    @Test
    fun settingsStore_failedSaveLeavesPreviousValues() {
        val preferences = FakeAmbientPreferences()
        val store = AmbientSettingsStore(preferences)
        assertTrue(store.save(AmbientSettings(enabled = false, reducedActivity = true)))

        preferences.saveSucceeds = false
        assertFalse(store.save(AmbientSettings(enabled = true, reducedActivity = false)))
        assertEquals(AmbientSettings(enabled = false, reducedActivity = true), store.load())
    }

    @Test
    fun engine_disableStopsDelayMotionAndMoments() {
        val settings = AmbientSettings(enabled = false, reducedActivity = false)

        assertNull(AmbientEngine.idleDelayMs(settings))
        assertEquals(0f, AmbientEngine.motionScale(settings), 0.001f)
        assertFalse(AmbientEngine.isDialogueMoment(5L, settings))
        assertNull(AmbientEngine.nextMoment(0L, settings))
        assertNull(AmbientEngine.nextMoment(5L, settings))
    }

    @Test
    fun engine_reducedActivityUsesLongerDelayGentlerMotionAndFewerDialogues() {
        val normal = AmbientSettings(enabled = true, reducedActivity = false)
        val reduced = AmbientSettings(enabled = true, reducedActivity = true)

        assertEquals(12_000L, AmbientEngine.idleDelayMs(normal))
        assertEquals(24_000L, AmbientEngine.idleDelayMs(reduced))
        assertEquals(1f, AmbientEngine.motionScale(normal), 0.001f)
        assertEquals(0.5f, AmbientEngine.motionScale(reduced), 0.001f)

        val normalFirst = AmbientEngine.nextMoment(0L, normal)
        val reducedFirst = AmbientEngine.nextMoment(0L, reduced)
        assertEquals(AmbientAction.HEAD_SWAY, normalFirst?.action)
        assertEquals(AmbientAction.HEAD_SWAY, reducedFirst?.action)
        assertEquals(
            AmbientAction.LOOK_AROUND,
            AmbientEngine.nextMoment(1L, normal)?.action,
        )
        assertEquals(
            AmbientAction.HEAD_SWAY,
            AmbientEngine.nextMoment(1L, reduced)?.action,
        )

        for (index in 0L until (AmbientEngine.NORMAL_DIALOGUE_EVERY - 1).toLong()) {
            assertNull(AmbientEngine.nextMoment(index, normal)?.dialogue)
        }
        for (index in 0L until (AmbientEngine.REDUCED_DIALOGUE_EVERY - 1).toLong()) {
            assertNull(AmbientEngine.nextMoment(index, reduced)?.dialogue)
        }
        assertNotNull(
            AmbientEngine.nextMoment((AmbientEngine.NORMAL_DIALOGUE_EVERY - 1).toLong(), normal)?.dialogue,
        )
        assertNotNull(
            AmbientEngine.nextMoment((AmbientEngine.REDUCED_DIALOGUE_EVERY - 1).toLong(), reduced)?.dialogue,
        )
    }

    @Test
    fun engine_rotatesAmbientDialogueWithoutRepeatingInOrder() {
        val normal = AmbientSettings(enabled = true, reducedActivity = false)
        val expected = listOf(
            RuneDialogue.AmbientQuietPresence,
            RuneDialogue.AmbientGentleCheckIn,
            RuneDialogue.AmbientQuietCompanion,
            RuneDialogue.AmbientTakeYourTime,
        )
        val dialogueIndexes = (0 until 24).filter {
            AmbientEngine.nextMoment(it.toLong(), normal)?.dialogue != null
        }
        assertEquals(listOf(5, 11, 17, 23), dialogueIndexes)
        for ((position, index) in dialogueIndexes.withIndex()) {
            val moment = AmbientEngine.nextMoment(index.toLong(), normal)
            assertEquals(expected[position], moment?.dialogue)
            assertEquals(AmbientAction.PRESENCE_ACKNOWLEDGMENT, moment?.action)
            assertEquals(RuneExpression.Happy, moment?.expression)
        }

        val wrap = AmbientEngine.nextMoment(
            (AmbientEngine.NORMAL_DIALOGUE_EVERY * expected.size +
                AmbientEngine.NORMAL_DIALOGUE_EVERY - 1).toLong(),
            normal,
        )
        assertEquals(RuneDialogue.AmbientQuietPresence, wrap?.dialogue)
    }
}
