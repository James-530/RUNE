package com.rune.companion.quickball

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickBallSlotRulesTest {
    private val all = QuickBallAction.wheelOrder

    @Test
    fun defaultSlots_splitAllTenActionsIntoTwoPagesOfFive() {
        val slots = QuickBallSlotRules.defaultSlots()
        assertEquals(2, slots.size)
        assertEquals(all.take(5), slots[0])
        assertEquals(all.drop(5), slots[1])
        assertEquals(all, QuickBallSlotRules.allAssigned(slots))
    }

    @Test
    fun pagesFromFlat_hasDynamicSlotCountWithoutDuplicates() {
        assertEquals(0, QuickBallSlotRules.pagesFromFlat(emptyList()).size)
        for (count in 1..5) {
            val slots = QuickBallSlotRules.pagesFromFlat(all.take(count))
            assertEquals("count=$count", 1, slots.size)
            assertEquals("count=$count", all.take(count), slots.single())
        }
        for (count in 6..10) {
            val slots = QuickBallSlotRules.pagesFromFlat(all.take(count))
            assertEquals("count=$count", 2, slots.size)
            assertEquals("count=$count", 5, slots[0].size)
            assertEquals("count=$count", count - 5, slots[1].size)
        }
        val duplicates = QuickBallSlotRules.pagesFromFlat(
            listOf(
                QuickBallAction.HOME,
                QuickBallAction.BACK,
                QuickBallAction.HOME,
            ),
        )
        assertEquals(1, duplicates.size)
        assertEquals(listOf(QuickBallAction.HOME, QuickBallAction.BACK), duplicates.single())
    }

    @Test
    fun sanitizeSlots_mergesFiveOrFewerItemsIntoASingleSlot() {
        val merged = QuickBallSlotRules.sanitizeSlots(
            listOf(
                listOf(QuickBallAction.HOME, QuickBallAction.BACK),
                listOf(QuickBallAction.VOLUME_UP),
            ),
        )
        assertEquals(
            listOf(
                listOf(
                    QuickBallAction.HOME,
                    QuickBallAction.BACK,
                    QuickBallAction.VOLUME_UP,
                ),
            ),
            merged,
        )
    }

    @Test
    fun sanitizeSlots_enforcesCapacityUniformityAndNoDuplicates() {
        val oversized = listOf(all.take(6))
        val sanitized = QuickBallSlotRules.sanitizeSlots(oversized)
        assertEquals(2, sanitized.size)
        assertEquals(all.take(5), sanitized[0])
        assertEquals(listOf(all[5]), sanitized[1])

        val duplicates = QuickBallSlotRules.sanitizeSlots(
            listOf(
                listOf(QuickBallAction.HOME, QuickBallAction.BACK),
                listOf(
                    QuickBallAction.HOME,
                    QuickBallAction.RECENTS,
                    QuickBallAction.POWER_MENU,
                    QuickBallAction.LOCK_SCREEN,
                ),
            ),
        )
        assertEquals(5, QuickBallSlotRules.allAssigned(duplicates).size)
        assertEquals(1, duplicates.size)
        assertTrue(duplicates.single().containsAll(
            listOf(
                QuickBallAction.HOME,
                QuickBallAction.BACK,
                QuickBallAction.RECENTS,
                QuickBallAction.POWER_MENU,
                QuickBallAction.LOCK_SCREEN,
            ),
        ))
    }

    @Test
    fun sanitizeSlots_dropsEmptyPagesAndExtraSlots() {
        val empty = QuickBallSlotRules.sanitizeSlots(listOf(emptyList(), emptyList()))
        assertTrue(empty.isEmpty())

        val middleEmpty = QuickBallSlotRules.sanitizeSlots(
            listOf(
                all.take(5),
                emptyList(),
                all.drop(5),
            ),
        )
        assertEquals(2, middleEmpty.size)
        assertEquals(all.take(5), middleEmpty[0])
        assertEquals(all.drop(5), middleEmpty[1])
    }

    @Test
    fun encodeAndDecode_preserveSlotMembershipAndOrder() {
        val original = listOf(
            listOf(QuickBallAction.OPEN_RUNE, QuickBallAction.HOME, QuickBallAction.SCREENSHOT),
            listOf(
                QuickBallAction.VOLUME_DOWN,
                QuickBallAction.BACK,
                QuickBallAction.VOLUME_UP,
                QuickBallAction.HIDE_QUICK_BALL,
                QuickBallAction.LOCK_SCREEN,
            ),
        )
        val encoded = QuickBallSlotRules.encodeSlots(original)
        assertEquals(original, QuickBallSlotRules.decodeSlots(encoded))
    }

    @Test
    fun decodeSlots_preservesEmptySelectionAndIgnoresInvalidTokens() {
        assertTrue(QuickBallSlotRules.decodeSlots("").isEmpty())
        assertTrue(QuickBallSlotRules.decodeSlots("||,").isEmpty())

        val decoded = QuickBallSlotRules.decodeSlots(
            "HOME,NOT_REAL,BACK|VOLUME_UP,HOME",
        )
        assertEquals(
            listOf(
                listOf(
                    QuickBallAction.HOME,
                    QuickBallAction.BACK,
                    QuickBallAction.VOLUME_UP,
                ),
            ),
            decoded,
        )
        assertEquals(QuickBallSlotRules.defaultSlots(), QuickBallSlotRules.decodeSlots(null))
    }

    @Test
    fun migrations_preserveEnabledActionsInWheelOrder() {
        assertEquals(
            QuickBallSlotRules.defaultSlots(),
            QuickBallSlotRules.migrateFromEnabledNames(null),
        )
        assertTrue(QuickBallSlotRules.migrateFromEnabledNames(emptySet()).isEmpty())

        val names = setOf(
            QuickBallAction.SCREENSHOT.name,
            QuickBallAction.HOME.name,
            QuickBallAction.BACK.name,
            QuickBallAction.VOLUME_UP.name,
            QuickBallAction.RECENTS.name,
            QuickBallAction.OPEN_RUNE.name,
        )
        val migrated = QuickBallSlotRules.migrateFromEnabledNames(names)
        assertEquals(2, migrated.size)
        assertEquals(
            listOf(
                QuickBallAction.HOME,
                QuickBallAction.BACK,
                QuickBallAction.RECENTS,
                QuickBallAction.VOLUME_UP,
                QuickBallAction.SCREENSHOT,
            ),
            migrated[0],
        )
        assertEquals(listOf(QuickBallAction.OPEN_RUNE), migrated[1])
        assertEquals(migrated, QuickBallSlotRules.migrateFromLegacySlotNames(names))
    }

    @Test
    fun placeAction_addsReplacesMovesAndSwapsWithoutDuplicating() {
        val firstAction = QuickBallSlotRules.placeAction(
            emptyList(),
            slotIndex = 0,
            targetAction = null,
            newAction = QuickBallAction.HOME,
        )
        assertEquals(listOf(listOf(QuickBallAction.HOME)), firstAction)

        val five = QuickBallSlotRules.pagesFromFlat(all.take(5))
        assertEquals(five, QuickBallSlotRules.placeAction(five, 0, null, QuickBallAction.HOME))
        val added = QuickBallSlotRules.placeAction(
            five,
            slotIndex = 1,
            targetAction = null,
            newAction = QuickBallAction.VOLUME_UP,
        )
        assertEquals(2, added.size)
        assertEquals(listOf(QuickBallAction.VOLUME_UP), added[1])
        assertEquals(
            five,
            QuickBallSlotRules.placeAction(five, 2, null, QuickBallAction.VOLUME_DOWN),
        )

        val twoSlots = QuickBallSlotRules.defaultSlots()
        val replaced = QuickBallSlotRules.placeAction(
            twoSlots,
            slotIndex = 0,
            targetAction = QuickBallAction.RECENTS,
            newAction = QuickBallAction.SCREENSHOT,
        )
        assertEquals(QuickBallAction.SCREENSHOT, replaced[0][2])
        assertEquals(QuickBallAction.RECENTS, replaced[1][2])
        assertEquals(10, QuickBallSlotRules.allAssigned(replaced).toSet().size)

        val unassignedReplace = QuickBallSlotRules.placeAction(
            QuickBallSlotRules.pagesFromFlat(all.take(3)),
            slotIndex = 0,
            targetAction = QuickBallAction.BACK,
            newAction = QuickBallAction.SCREENSHOT,
        )
        assertEquals(
            listOf(QuickBallAction.HOME, QuickBallAction.SCREENSHOT, QuickBallAction.RECENTS),
            unassignedReplace.single(),
        )

        val moved = QuickBallSlotRules.placeAction(
            listOf(
                listOf(
                    QuickBallAction.HOME,
                    QuickBallAction.BACK,
                    QuickBallAction.RECENTS,
                    QuickBallAction.POWER_MENU,
                ),
                listOf(QuickBallAction.VOLUME_UP, QuickBallAction.VOLUME_DOWN),
            ),
            slotIndex = 0,
            targetAction = null,
            newAction = QuickBallAction.VOLUME_DOWN,
        )
        assertEquals(2, moved.size)
        assertEquals(QuickBallAction.VOLUME_DOWN, moved[0].last())
        assertEquals(listOf(QuickBallAction.VOLUME_UP), moved[1])
    }

    @Test
    fun removeAction_updatesSlotCountAndAllowsEmptySelection() {
        val five = QuickBallSlotRules.pagesFromFlat(all.take(5))
        val four = QuickBallSlotRules.removeAction(five, 0, QuickBallAction.RECENTS)
        assertEquals(1, four.size)
        assertEquals(4, four.single().size)
        assertFalse(QuickBallAction.RECENTS in four.single())

        var slots = listOf(
            listOf(
                QuickBallAction.HOME,
                QuickBallAction.BACK,
                QuickBallAction.RECENTS,
                QuickBallAction.POWER_MENU,
                QuickBallAction.LOCK_SCREEN,
            ),
            listOf(QuickBallAction.VOLUME_UP, QuickBallAction.VOLUME_DOWN),
        )
        slots = QuickBallSlotRules.removeAction(slots, 1, QuickBallAction.VOLUME_UP)
        assertEquals(2, slots.size)
        assertEquals(listOf(QuickBallAction.VOLUME_DOWN), slots[1])

        slots = QuickBallSlotRules.removeAction(slots, 0, QuickBallAction.LOCK_SCREEN)
        assertEquals(1, slots.size)
        assertEquals(
            listOf(
                QuickBallAction.HOME,
                QuickBallAction.BACK,
                QuickBallAction.RECENTS,
                QuickBallAction.POWER_MENU,
                QuickBallAction.VOLUME_DOWN,
            ),
            slots.single(),
        )

        slots = QuickBallSlotRules.removeAction(slots, 0, QuickBallAction.HOME)
        slots = QuickBallSlotRules.removeAction(slots, 0, QuickBallAction.BACK)
        slots = QuickBallSlotRules.removeAction(slots, 0, QuickBallAction.RECENTS)
        slots = QuickBallSlotRules.removeAction(slots, 0, QuickBallAction.POWER_MENU)
        slots = QuickBallSlotRules.removeAction(slots, 0, QuickBallAction.VOLUME_DOWN)
        assertTrue(slots.isEmpty())
        assertNull(QuickBallSlotRules.slotIndexForAction(slots, QuickBallAction.HOME))
    }
}
