package com.rune.companion.behavior

/**
 * Contextual RUNE dialogue lines. Strings live in resources; this enum keeps
 * selection pure and deterministic for JVM tests and avoids artwork or
 * localized string dependencies in the behavior engine.
 */
enum class RuneDialogue {
    ThereYouAre,
    WelcomeBack,
    GoodToSeeYou,
    AnotherStepForward,
    RewardSecured,
    QuestProgressStarted,
    QuestProgressSteady,
    AllDailyComplete,
    AllDailyCelebrate,
    DailyTaskDone,
    SmallStepsAddUp,
    LookHowFarWeveCome,
    NewLevelTogether,
    NewAchievement,
    GrowingCloser,
    LetsSeeDiscovered,
    EchoesWaiting,
    CheckingProgress,
    EveryStepShows,
    HomeFeelsQuiet,
    SettleIn,
    TapRightHere,
    TapThatsMe,
    TapGladYouStopped,
    TapFocusCalm,
    BondFirstSignal,
    BondEcho,
    BondResonance,
    BondHarmony,
    BondMystic,
    RitualMorningGreeting,
    RitualMomentTogether,
    RitualReflection,
    RitualAllComplete,
    HomeWelcome,
    HomeWelcomeCalm,
    HomeQuestsProgress,
    HomeQuestsMomentum,
    HomeQuestsComplete,
    HomeLevelUpReady,
    HomePendingGentle,
    HomePendingNoRush,
    AmbientQuietPresence,
    AmbientGentleCheckIn,
    AmbientQuietCompanion,
    AmbientTakeYourTime,
}

/**
 * Maps event types to deterministic dialogue rotations. Every line in a
 * rotation is shown in order before repeating, so consecutive occurrences of
 * the same event never repeat the same line when multiple options exist.
 */
object RuneDialogueCatalog {
    private val linesByType: Map<RuneBehaviorEventType, List<RuneDialogue>> = mapOf(
        RuneBehaviorEventType.ForegroundGreeting to listOf(
            RuneDialogue.ThereYouAre,
            RuneDialogue.WelcomeBack,
            RuneDialogue.GoodToSeeYou,
        ),
        RuneBehaviorEventType.QuestClaimed to listOf(
            RuneDialogue.AnotherStepForward,
            RuneDialogue.RewardSecured,
        ),
        RuneBehaviorEventType.AllDailyQuestsCompleted to listOf(
            RuneDialogue.AllDailyComplete,
            RuneDialogue.AllDailyCelebrate,
        ),
        RuneBehaviorEventType.QuestProgress to listOf(
            RuneDialogue.QuestProgressStarted,
            RuneDialogue.QuestProgressSteady,
        ),
        RuneBehaviorEventType.DailyActivityCompleted to listOf(
            RuneDialogue.DailyTaskDone,
            RuneDialogue.SmallStepsAddUp,
        ),
        RuneBehaviorEventType.DailyRitualCompleted to listOf(
            RuneDialogue.RitualMorningGreeting,
            RuneDialogue.RitualMomentTogether,
            RuneDialogue.RitualReflection,
        ),
        RuneBehaviorEventType.LevelUp to listOf(
            RuneDialogue.LookHowFarWeveCome,
            RuneDialogue.NewLevelTogether,
        ),
        RuneBehaviorEventType.AchievementUnlocked to listOf(
            RuneDialogue.NewAchievement,
        ),
        RuneBehaviorEventType.BondMilestone to listOf(
            RuneDialogue.GrowingCloser,
        ),
        RuneBehaviorEventType.HomeOpened to listOf(
            RuneDialogue.HomeFeelsQuiet,
            RuneDialogue.SettleIn,
        ),
        RuneBehaviorEventType.CollectionOpened to listOf(
            RuneDialogue.LetsSeeDiscovered,
            RuneDialogue.EchoesWaiting,
        ),
        RuneBehaviorEventType.ProgressionVisited to listOf(
            RuneDialogue.CheckingProgress,
            RuneDialogue.EveryStepShows,
        ),
        RuneBehaviorEventType.TapRune to listOf(
            RuneDialogue.TapRightHere,
            RuneDialogue.TapThatsMe,
            RuneDialogue.TapGladYouStopped,
            RuneDialogue.TapFocusCalm,
        ),
    )

    fun linesFor(type: RuneBehaviorEventType): List<RuneDialogue> =
        linesByType[type].orEmpty()

    fun select(type: RuneBehaviorEventType, occurrenceIndex: Int): RuneDialogue? {
        val lines = linesFor(type)
        if (lines.isEmpty()) return null
        val safeIndex = Math.floorMod(occurrenceIndex, lines.size)
        return lines[safeIndex]
    }
}
