package com.rune.companion.collection

import com.rune.companion.quests.QuestClaimRecord

object CollectionEngine {
    fun buildArchive(claims: List<QuestClaimRecord>): CollectionArchive {
        val uniqueClaims = claims
            .sortedWith(
                compareBy<QuestClaimRecord> { it.claimedAtEpochMillis }
                    .thenBy { it.date }
                    .thenBy { it.questId }
                    .thenBy { it.rewardXp },
            )
            .distinctBy { claimKey(it) }

        val days = uniqueClaims
            .groupBy { it.date }
            .entries
            .sortedByDescending { it.key }
            .map { (date, records) ->
                CollectionDay(
                    date = date,
                    echoes = records
                        .sortedWith(
                            compareByDescending<QuestClaimRecord> { it.claimedAtEpochMillis }
                                .thenBy { it.questId },
                        )
                        .map { record ->
                            CollectionEcho(
                                date = record.date,
                                questId = record.questId,
                                rewardXp = record.rewardXp,
                                claimedAtEpochMillis = record.claimedAtEpochMillis,
                            )
                        },
                )
            }

        return CollectionArchive(
            days = days,
            totalEchoes = uniqueClaims.size,
            activeDays = days.size,
        )
    }

    private fun claimKey(record: QuestClaimRecord): String =
        "${record.date}|${record.questId}"
}
