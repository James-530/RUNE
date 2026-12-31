package com.rune.companion.ui.components

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.rune.companion.R
import com.rune.companion.behavior.RuneDialogue
import com.rune.companion.ui.theme.RuneSilver

@Composable
fun RuneDialogueLine(
    dialogue: RuneDialogue?,
    modifier: Modifier = Modifier,
) {
    if (dialogue == null) return
    Text(
        text = stringResource(dialogue.messageRes()),
        style = MaterialTheme.typography.bodySmall,
        color = RuneSilver.copy(alpha = 0.9f),
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

@StringRes
private fun RuneDialogue.messageRes(): Int = when (this) {
    RuneDialogue.ThereYouAre -> R.string.dialogue_there_you_are
    RuneDialogue.WelcomeBack -> R.string.dialogue_welcome_back
    RuneDialogue.GoodToSeeYou -> R.string.dialogue_good_to_see_you
    RuneDialogue.AnotherStepForward -> R.string.dialogue_another_step_forward
    RuneDialogue.RewardSecured -> R.string.dialogue_reward_secured
    RuneDialogue.QuestProgressStarted -> R.string.dialogue_quest_progress_started
    RuneDialogue.QuestProgressSteady -> R.string.dialogue_quest_progress_steady
    RuneDialogue.AllDailyComplete -> R.string.dialogue_all_daily_complete
    RuneDialogue.AllDailyCelebrate -> R.string.dialogue_all_daily_celebrate
    RuneDialogue.DailyTaskDone -> R.string.dialogue_daily_task_done
    RuneDialogue.SmallStepsAddUp -> R.string.dialogue_small_steps_add_up
    RuneDialogue.LookHowFarWeveCome -> R.string.dialogue_look_how_far
    RuneDialogue.NewLevelTogether -> R.string.dialogue_new_level_together
    RuneDialogue.NewAchievement -> R.string.dialogue_new_achievement
    RuneDialogue.GrowingCloser -> R.string.dialogue_growing_closer
    RuneDialogue.LetsSeeDiscovered -> R.string.dialogue_lets_see_discovered
    RuneDialogue.EchoesWaiting -> R.string.dialogue_echoes_waiting
    RuneDialogue.CheckingProgress -> R.string.dialogue_checking_progress
    RuneDialogue.EveryStepShows -> R.string.dialogue_every_step_shows
    RuneDialogue.HomeFeelsQuiet -> R.string.dialogue_home_feels_quiet
    RuneDialogue.SettleIn -> R.string.dialogue_settle_in
    RuneDialogue.TapRightHere -> R.string.dialogue_tap_right_here
    RuneDialogue.TapThatsMe -> R.string.dialogue_tap_thats_me
    RuneDialogue.TapGladYouStopped -> R.string.dialogue_tap_glad_you_stopped
    RuneDialogue.TapFocusCalm -> R.string.dialogue_tap_focus_calm
    RuneDialogue.BondFirstSignal -> R.string.bond_level_desc_1
    RuneDialogue.BondEcho -> R.string.bond_level_desc_2
    RuneDialogue.BondResonance -> R.string.bond_level_desc_3
    RuneDialogue.BondHarmony -> R.string.bond_level_desc_4
    RuneDialogue.BondMystic -> R.string.bond_level_desc_5
    RuneDialogue.RitualMorningGreeting -> R.string.dialogue_ritual_morning_greeting
    RuneDialogue.RitualMomentTogether -> R.string.dialogue_ritual_moment_together
    RuneDialogue.RitualReflection -> R.string.dialogue_ritual_reflection
    RuneDialogue.RitualAllComplete -> R.string.dialogue_ritual_all_complete
    RuneDialogue.HomeWelcome -> R.string.dialogue_home_welcome
    RuneDialogue.HomeWelcomeCalm -> R.string.dialogue_home_welcome_calm
    RuneDialogue.HomeQuestsProgress -> R.string.dialogue_home_quests_progress
    RuneDialogue.HomeQuestsMomentum -> R.string.dialogue_home_quests_momentum
    RuneDialogue.HomeQuestsComplete -> R.string.dialogue_home_quests_complete
    RuneDialogue.HomeLevelUpReady -> R.string.dialogue_home_level_up_ready
    RuneDialogue.HomePendingGentle -> R.string.dialogue_home_pending_gentle
    RuneDialogue.HomePendingNoRush -> R.string.dialogue_home_pending_no_rush
    RuneDialogue.AmbientQuietPresence -> R.string.dialogue_ambient_quiet_presence
    RuneDialogue.AmbientGentleCheckIn -> R.string.dialogue_ambient_gentle_check_in
    RuneDialogue.AmbientQuietCompanion -> R.string.dialogue_ambient_quiet_companion
    RuneDialogue.AmbientTakeYourTime -> R.string.dialogue_ambient_take_your_time
}
