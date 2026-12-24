package com.rune.companion

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.rune.companion.bond.BondController
import com.rune.companion.quests.QuestController
import com.rune.companion.quests.QuestEvent
import com.rune.companion.ui.RuneApp
import com.rune.companion.ui.theme.RuneTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            RuneTheme {
                RuneApp()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        QuestController.recordEvent(applicationContext, QuestEvent.APP_OPENED)
        BondController.recordDailyVisit(applicationContext)
    }
}
