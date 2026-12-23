package com.rune.companion.quests

object QuestLedgerCodec {
    private const val FIELD_SEPARATOR = "|"

    fun encode(record: QuestClaimRecord): String = listOf(
        record.date,
        record.questId,
        record.rewardXp.toString(),
        record.claimedAtEpochMillis.toString(),
    ).joinToString(FIELD_SEPARATOR)

    fun decode(entries: Collection<String>): List<QuestClaimRecord> =
        entries.mapNotNull { decodeEntry(it) }

    fun decodeEntry(entry: String): QuestClaimRecord? {
        val fields = entry.split(FIELD_SEPARATOR)
        if (fields.size != 4) return null

        val date = fields[0]
        val questId = fields[1]
        if (date.isBlank() || questId.isBlank()) return null

        val rewardXp = fields[2].toIntOrNull() ?: return null
        val claimedAtEpochMillis = fields[3].toLongOrNull() ?: return null
        if (rewardXp < 0 || claimedAtEpochMillis < 0L) return null

        return QuestClaimRecord(
            date = date,
            questId = questId,
            rewardXp = rewardXp,
            claimedAtEpochMillis = claimedAtEpochMillis,
        )
    }

    fun encodeAll(records: List<QuestClaimRecord>): Set<String> =
        records.map { encode(it) }.toSet()
}
