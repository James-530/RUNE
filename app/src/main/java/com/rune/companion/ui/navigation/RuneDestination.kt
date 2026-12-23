package com.rune.companion.ui.navigation

import androidx.annotation.StringRes
import com.rune.companion.R

enum class RuneDestination(@param:StringRes val labelRes: Int) {
    Home(R.string.nav_home),
    Quests(R.string.nav_quests),
    Collection(R.string.nav_collection),
    Progression(R.string.nav_progression),
    Settings(R.string.nav_settings),
}
