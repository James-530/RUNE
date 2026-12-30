package com.rune.companion.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rune.companion.R
import com.rune.companion.quickball.QuickBallAction
import com.rune.companion.quickball.QuickBallItemsController
import com.rune.companion.ui.theme.RuneAbyss
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneSurface
import com.rune.companion.ui.theme.RuneViolet

@Composable
fun RuneQuickBallItemsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val enabled by QuickBallItemsController.enabled.collectAsState()

    LaunchedEffect(context) {
        QuickBallItemsController.refresh(context)
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                QuickBallItemsController.refresh(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.quick_ball_items_title),
                style = MaterialTheme.typography.headlineMedium,
                color = RuneCyan,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.quick_ball_items_description),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver.copy(alpha = 0.76f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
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
            Spacer(Modifier.height(16.dp))
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.Start)
                        .heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
                ) {
                    Text(
                        text = stringResource(R.string.quick_ball_items_back),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    text = stringResource(
                        R.string.quick_ball_items_count_format,
                        enabled.size,
                        QuickBallAction.wheelOrder.size,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver.copy(alpha = 0.8f),
                )
                if (enabled.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = RuneSurface.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, RuneViolet.copy(alpha = 0.5f)),
                        tonalElevation = 0.dp,
                    ) {
                        Text(
                            text = stringResource(R.string.quick_ball_items_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = RuneSilver,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
                for (action in QuickBallAction.wheelOrder) {
                    QuickBallItemRow(
                        action = action,
                        checked = action in enabled,
                        onCheckedChange = { checked ->
                            QuickBallItemsController.setEnabled(context, action, checked)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.quick_ball_items_accessibility_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver.copy(alpha = 0.72f),
                )
            }
        }
    }
}

@Composable
private fun QuickBallItemRow(
    action: QuickBallAction,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(action.labelRes)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, RuneViolet.copy(alpha = 0.45f)),
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(action.iconRes),
                contentDescription = null,
                tint = if (checked) RuneCyan else RuneSilver.copy(alpha = 0.6f),
            )
            Spacer(Modifier.widthIn(min = 12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = RuneSilver,
                )
                Text(
                    text = stringResource(descriptionRes(action)),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver.copy(alpha = 0.72f),
                )
            }
            Spacer(Modifier.widthIn(min = 8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.semantics { contentDescription = label },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = RuneAbyss,
                    checkedTrackColor = RuneCyan,
                    uncheckedThumbColor = RuneSilver,
                    uncheckedTrackColor = RuneViolet.copy(alpha = 0.35f),
                ),
            )
        }
    }
}

private fun descriptionRes(action: QuickBallAction): Int = when (action) {
    QuickBallAction.HOME -> R.string.quick_ball_item_desc_home
    QuickBallAction.BACK -> R.string.quick_ball_item_desc_back
    QuickBallAction.RECENTS -> R.string.quick_ball_item_desc_recents
    QuickBallAction.POWER_MENU -> R.string.quick_ball_item_desc_power_menu
    QuickBallAction.LOCK_SCREEN -> R.string.quick_ball_item_desc_lock_screen
    QuickBallAction.VOLUME_UP -> R.string.quick_ball_item_desc_volume_up
    QuickBallAction.VOLUME_DOWN -> R.string.quick_ball_item_desc_volume_down
    QuickBallAction.SCREENSHOT -> R.string.quick_ball_item_desc_screenshot
    QuickBallAction.OPEN_RUNE -> R.string.quick_ball_item_desc_open_rune
    QuickBallAction.HIDE_QUICK_BALL -> R.string.quick_ball_item_desc_hide_quick_ball
}
