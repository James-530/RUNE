package com.rune.companion

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rune.companion.ambient.AmbientController
import com.rune.companion.behavior.RuneForegroundInput
import com.rune.companion.bond.BondController
import com.rune.companion.quests.QuestController
import com.rune.companion.quests.QuestEvent
import com.rune.companion.rituals.DailyRitualController
import com.rune.companion.ui.RuneApp
import com.rune.companion.ui.character.RuneBehaviorHost
import com.rune.companion.ui.character.RuneBehaviorViewModel
import com.rune.companion.ui.theme.RuneAbyss
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneTheme

class MainActivity : ComponentActivity() {
    private val behaviorViewModel: RuneBehaviorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        if (RuneApplication.recoveryBlocked) {
            setContent {
                RuneTheme {
                    RuneRecoveryBlockedScreen(
                        onRetry = {
                            if ((application as RuneApplication).retryRecovery()) {
                                recreate()
                            }
                        },
                    )
                }
            }
            return
        }
        AmbientController.refresh(applicationContext)
        setContent {
            RuneTheme {
                RuneBehaviorHost(controller = behaviorViewModel.controller) {
                    RuneApp()
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (RuneApplication.recoveryBlocked) return
        AmbientController.refresh(applicationContext)
        behaviorViewModel.controller.onForegroundInput(RuneForegroundInput.STARTED)
    }

    override fun onStop() {
        super.onStop()
        if (RuneApplication.recoveryBlocked) return
        val input = if (isChangingConfigurations) {
            RuneForegroundInput.CONFIGURATION_CHANGE_STOPPED
        } else {
            RuneForegroundInput.STOPPED
        }
        behaviorViewModel.controller.onForegroundInput(input)
    }

    override fun onResume() {
        super.onResume()
        if (RuneApplication.recoveryBlocked) return
        AmbientController.refresh(applicationContext)
        QuestController.recordEvent(
            context = applicationContext,
            event = QuestEvent.APP_OPENED,
            onBehaviorEvent = behaviorViewModel.controller::publishEvent,
        )
        DailyRitualController.refresh(applicationContext)
        BondController.recordDailyVisit(
            context = applicationContext,
            onBehaviorEvent = behaviorViewModel.controller::publishEvent,
        )
    }
}

@Composable
private fun RuneRecoveryBlockedScreen(onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RuneAbyss)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.recovery_blocked_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = RuneCyan,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.recovery_blocked_message),
            style = MaterialTheme.typography.bodyMedium,
            color = RuneSilver,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = RuneCyan,
                contentColor = RuneAbyss,
            ),
        ) {
            Text(
                text = stringResource(R.string.recovery_blocked_retry),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
