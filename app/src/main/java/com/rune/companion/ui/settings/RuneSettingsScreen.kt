package com.rune.companion.ui.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rune.companion.R
import com.rune.companion.quickball.QuickBallController
import com.rune.companion.quickball.QuickBallItemsController
import com.rune.companion.ui.theme.RuneAbyss
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneViolet

@Composable
fun RuneSettingsScreen(
    modifier: Modifier = Modifier,
    onOpenQuickBallItems: () -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val enabledItems by QuickBallItemsController.enabled.collectAsState()
    var hasOverlayPermission by remember {
        mutableStateOf(QuickBallController.canDrawOverlays(context))
    }
    var canPostNotifications by remember {
        mutableStateOf(QuickBallController.canPostNotifications(context))
    }
    var hasAccessibilityAccess by remember {
        mutableStateOf(QuickBallController.isAccessibilityEnabled(context))
    }
    var startFailed by remember { mutableStateOf(false) }
    val isRunning by QuickBallController.isRunning.collectAsState()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val overlayAllowed = QuickBallController.canDrawOverlays(context)
                hasOverlayPermission = overlayAllowed
                canPostNotifications = QuickBallController.canPostNotifications(context)
                hasAccessibilityAccess = QuickBallController.isAccessibilityEnabled(context)
                QuickBallItemsController.refresh(context)
                if (!overlayAllowed && QuickBallController.isRunning.value) {
                    QuickBallController.hide(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        canPostNotifications = granted
        startFailed = !QuickBallController.show(context)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.nav_settings),
                style = MaterialTheme.typography.headlineMedium,
                color = RuneCyan,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, RuneViolet, RuneCyan, Color.Transparent),
                        ),
                    ),
            )
            Spacer(Modifier.height(24.dp))
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RuneReminderSection(
                    canPostNotifications = canPostNotifications,
                    onNotificationPermissionChanged = { granted ->
                        canPostNotifications = granted
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(28.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(RuneViolet.copy(alpha = 0.28f)),
                )
                Spacer(Modifier.height(28.dp))
                RuneAmbientSection(modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(28.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(RuneViolet.copy(alpha = 0.28f)),
                )
                Spacer(Modifier.height(28.dp))
                Text(
                    text = stringResource(R.string.quick_ball_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = RuneSilver,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = when {
                        !hasOverlayPermission -> stringResource(R.string.quick_ball_permission_description)
                        isRunning -> stringResource(R.string.quick_ball_running_description)
                        else -> stringResource(R.string.quick_ball_off_description)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = RuneSilver.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                )
                if (isRunning && !canPostNotifications) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.quick_ball_notification_hidden),
                        style = MaterialTheme.typography.bodySmall,
                        color = RuneSilver.copy(alpha = 0.64f),
                        textAlign = TextAlign.Center,
                    )
                }
                if (startFailed) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.quick_ball_start_failed),
                        style = MaterialTheme.typography.bodySmall,
                        color = RuneCyan,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = {
                        startFailed = false
                        when {
                            !hasOverlayPermission -> {
                                try {
                                    context.startActivity(
                                        QuickBallController.overlayPermissionIntent(context),
                                    )
                                } catch (_: RuntimeException) {
                                    startFailed = true
                                }
                            }

                            isRunning -> QuickBallController.hide(context)

                            !QuickBallController.canPostNotifications(context) -> {
                                notificationPermissionLauncher.launch(
                                    Manifest.permission.POST_NOTIFICATIONS,
                                )
                            }

                            else -> {
                                startFailed = !QuickBallController.show(context)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RuneCyan,
                        contentColor = RuneAbyss,
                    ),
                ) {
                    Text(
                        text = stringResource(
                            when {
                                !hasOverlayPermission -> R.string.quick_ball_allow_overlay
                                isRunning -> R.string.quick_ball_hide
                                else -> R.string.quick_ball_show
                            },
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(
                        if (hasAccessibilityAccess) {
                            R.string.quick_ball_accessibility_status_on
                        } else {
                            R.string.quick_ball_accessibility_status_off
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = RuneSilver,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.quick_ball_accessibility_explanation),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = {
                        startFailed = false
                        try {
                            context.startActivity(QuickBallController.accessibilitySettingsIntent())
                        } catch (_: RuntimeException) {
                            startFailed = true
                        }
                    },
                ) {
                    Text(
                        text = stringResource(R.string.quick_ball_accessibility_settings),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (enabledItems.isEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.quick_ball_items_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = RuneCyan,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = onOpenQuickBallItems,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
                ) {
                    Text(
                        text = stringResource(R.string.quick_ball_items_button),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(28.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(RuneViolet.copy(alpha = 0.28f)),
                )
                Spacer(Modifier.height(28.dp))
                RuneBackupSection(modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
