package com.rune.companion.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {
    @Test
    fun versionOne_roundTripsAllSections() {
        val original = BackupTestFixtures.backupA()

        val encoded = BackupCodec.encode(original)
        val decoded = BackupCodec.decode(encoded)

        assertEquals(original.exportedAtEpochMillis, decoded.exportedAtEpochMillis)
        assertEquals(original.data, decoded.data)
        assertTrue(encoded.startsWith("{\n  \"format\": \"rune-backup\""))
        assertTrue(encoded.contains("\"version\": 1"))
        assertTrue(encoded.contains("\"customization\""))
        assertTrue(encoded.contains("\"equippedOutfit\""))
        assertTrue(encoded.contains("\"equippedHeadAccessory\""))
        assertTrue(encoded.contains("\"equippedEffect\""))
        assertFalse(encoded.startsWith("\uFEFF"))
    }

    @Test
    fun oldVersionOneBackupWithoutCustomization_decodesWithDefaults() {
        val encoded = BackupCodec.encode(BackupTestFixtures.backupA())
        val root = BackupJson.parse(encoded) as JsonObject
        val data = root.entries.getValue("data") as JsonObject
        val oldData = JsonObject(data.entries - "customization")
        val oldRoot = JsonObject(root.entries + ("data" to oldData))

        val decoded = BackupCodec.decode(BackupJson.write(oldRoot))

        assertEquals(BackupCustomization(), decoded.data.customization)
        assertEquals(
            BackupTestFixtures.dataA().copy(customization = BackupCustomization()),
            decoded.data,
        )
        assertEquals(
            BackupCustomization(),
            BackupValidator.validateData(decoded.data).customization,
        )
    }

    @Test
    fun bondMomentFields_roundTripAndOldVersionOneBackupsDefaultToNull() {
        val original = BackupTestFixtures.backupA()
        val withMoments = original.copy(
            data = original.data.copy(
                bond = original.data.bond.copy(
                    greetingDate = "2026-12-24",
                    questInteractionDate = "2026-12-24",
                ),
            ),
        )

        val encoded = BackupCodec.encode(withMoments)
        val decoded = BackupCodec.decode(encoded)
        assertEquals(withMoments.data, decoded.data)
        assertEquals("2026-12-24", decoded.data.bond.greetingDate)
        assertEquals("2026-12-24", decoded.data.bond.questInteractionDate)

        val root = BackupJson.parse(encoded) as JsonObject
        val data = root.entries.getValue("data") as JsonObject
        val bond = data.entries.getValue("bond") as JsonObject
        val oldBond = JsonObject(bond.entries - "greetingDate" - "questInteractionDate")
        val oldData = JsonObject(data.entries + ("bond" to oldBond))
        val oldRoot = JsonObject(root.entries + ("data" to oldData))

        val oldDecoded = BackupCodec.decode(BackupJson.write(oldRoot))
        assertNull(oldDecoded.data.bond.greetingDate)
        assertNull(oldDecoded.data.bond.questInteractionDate)
        assertEquals(30L, oldDecoded.data.bond.totalPoints)
        assertEquals(2, oldDecoded.data.bond.processedClaimKeys.size)
        assertEquals(withMoments.data.bond.interactionsToday, oldDecoded.data.bond.interactionsToday)
    }

    @Test
    fun dailyRitualFields_roundTripAndOldVersionOneBackupsDefaultToEmpty() {
        val original = BackupTestFixtures.backupA()
        val withRituals = original.copy(
            data = original.data.copy(
                bond = original.data.bond.copy(
                    processedRitualKeys = linkedSetOf("2026-12-24|morning_greeting"),
                ),
                dailyRituals = BackupDailyRituals(
                    activeDate = "2026-12-24",
                    completedIds = linkedSetOf("morning_greeting", "moment_together"),
                ),
            ),
        )

        val encoded = BackupCodec.encode(withRituals)
        val decoded = BackupCodec.decode(encoded)
        assertEquals(withRituals.data, decoded.data)
        assertEquals("2026-12-24", decoded.data.dailyRituals.activeDate)
        assertEquals(
            setOf("morning_greeting", "moment_together"),
            decoded.data.dailyRituals.completedIds,
        )
        assertEquals(
            setOf("2026-12-24|morning_greeting"),
            decoded.data.bond.processedRitualKeys,
        )

        val root = BackupJson.parse(encoded) as JsonObject
        val data = root.entries.getValue("data") as JsonObject
        val bond = data.entries.getValue("bond") as JsonObject
        val oldBond = JsonObject(bond.entries - "processedRitualKeys")
        val oldData = JsonObject(data.entries - "dailyRituals" + ("bond" to oldBond))
        val oldRoot = JsonObject(root.entries + ("data" to oldData))

        val oldDecoded = BackupCodec.decode(BackupJson.write(oldRoot))
        assertEquals(BackupDailyRituals(), oldDecoded.data.dailyRituals)
        assertTrue(oldDecoded.data.bond.processedRitualKeys.isEmpty())
        assertEquals(30L, oldDecoded.data.bond.totalPoints)
        assertEquals(3, oldDecoded.data.bond.interactionsToday)
    }

    @Test
    fun encoding_isDeterministicRegardlessOfCollectionOrder() {
        val original = BackupTestFixtures.backupA()
        val reordered = original.copy(
            data = original.data.copy(
                quests = original.data.quests.copy(
                    progress = linkedMapOf(
                        "quick_ball_ready" to 1,
                        "visit_quests" to 1,
                        "daily_check_in" to 1,
                    ),
                    claims = original.data.quests.claims.reversed(),
                ),
                progression = original.data.progression.copy(
                    processedClaimKeys = linkedSetOf(
                        "2026-12-24|visit_quests",
                        "2026-12-24|daily_check_in",
                    ),
                ),
                achievements = original.data.achievements.copy(
                    unlockedIds = linkedSetOf("dedicated", "first_steps"),
                ),
            ),
        )

        assertEquals(
            BackupCodec.encode(original),
            BackupCodec.encode(reordered),
        )
    }

    @Test
    fun unknownFieldsWithinVersionOne_areIgnored() {
        val encoded = BackupCodec.encode(BackupTestFixtures.backupA())
        val withUnknownFields = encoded
            .replaceFirst(
                "{\n  \"format\"",
                "{\n  \"futureRootField\": {\"x\": 1},\n  \"format\"",
            )
            .replaceFirst(
                "\"quests\": {\n",
                "\"quests\": {\n    \"futureQuestField\": true,\n",
            )

        val decoded = BackupCodec.decode(withUnknownFields)

        assertEquals(BackupTestFixtures.dataA(), decoded.data)
    }

    @Test
    fun futureVersion_isRejectedClearly() {
        val encoded = BackupCodec.encode(BackupTestFixtures.backupA())
            .replaceFirst("\"version\": 1", "\"version\": 2")

        val error = assertThrows(UnsupportedBackupVersionException::class.java) {
            BackupCodec.decode(encoded)
        }

        assertEquals(2L, error.version)
    }

    @Test
    fun olderOrInvalidVersion_isRejected() {
        val encoded = BackupCodec.encode(BackupTestFixtures.backupA())

        assertThrows(UnsupportedBackupVersionException::class.java) {
            BackupCodec.decode(encoded.replaceFirst("\"version\": 1", "\"version\": 0"))
        }
        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(encoded.replaceFirst("\"version\": 1", "\"version\": \"1\""))
        }
    }

    @Test
    fun wrongFormat_isRejected() {
        val encoded = BackupCodec.encode(BackupTestFixtures.backupA())
            .replaceFirst("\"rune-backup\"", "\"other-backup\"")

        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(encoded)
        }
    }

    @Test
    fun missingRequiredSection_isRejected() {
        val encoded = BackupCodec.encode(BackupTestFixtures.backupA())
            .replaceFirst("\"reminder\":", "\"unusedSection\":")

        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(encoded)
        }
    }

    @Test
    fun wrongFieldType_isRejected() {
        val encoded = BackupCodec.encode(BackupTestFixtures.backupA())
            .replaceFirst("\"enabled\": true", "\"enabled\": \"true\"")

        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(encoded)
        }
    }

    @Test
    fun fractionalValueForIntegerField_isRejected() {
        val encoded = BackupCodec.encode(BackupTestFixtures.backupA())
            .replaceFirst("\"totalXp\": 120", "\"totalXp\": 120.0")

        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(encoded)
        }
    }

    @Test
    fun duplicateObjectKey_isRejected() {
        val encoded = BackupCodec.encode(BackupTestFixtures.backupA())
            .replaceFirst("\"version\": 1,", "\"version\": 1,\n  \"version\": 1,")

        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(encoded)
        }
    }

    @Test
    fun dataCodec_roundTripsWithoutEnvelope() {
        val data = BackupTestFixtures.dataB()

        val decoded = BackupCodec.decodeData(BackupCodec.encodeData(data))

        assertEquals(data, decoded)
    }

    @Test
    fun journalCodec_roundTrips() {
        val journal = BackupJournal(
            previous = BackupTestFixtures.dataA(),
            target = BackupTestFixtures.dataB(),
        )

        val decoded = BackupCodec.decodeJournal(BackupCodec.encodeJournal(journal))

        assertEquals(journal, decoded)
    }
}
