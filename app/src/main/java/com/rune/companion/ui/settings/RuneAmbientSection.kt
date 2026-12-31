package com.rune.companion.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import com.rune.companion.ambient.AmbientController
import com.rune.companion.ui.theme.RuneAbyss
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneSurface
import com.rune.companion.ui.theme.RuneViolet

@Composable
fun RuneAmbientSection(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by AmbientController.uiState.collectAsState()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                AmbientController.refresh(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        AmbientController.refresh(context)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.ambient_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = RuneSilver,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.ambient_description),
            style = MaterialTheme.typography.bodyMedium,
            color = RuneSilver.copy(alpha = 0.78f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))

        if (!uiState.loaded) {
            Text(
                text = stringResource(R.string.ambient_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = RuneSilver.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
            )
        } else {
            val settings = uiState.settings
            val ambientLabel = stringResource(R.string.ambient_toggle_label)
            val reducedLabel = stringResource(R.string.ambient_reduced_label)

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = RuneSurface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, RuneViolet.copy(alpha = 0.5f)),
                tonalElevation = 0.dp,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = ambientLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = RuneSilver,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = settings.enabled,
                            onCheckedChange = { checked ->
                                AmbientController.setEnabled(context, checked)
                            },
                            modifier = Modifier.semantics {
                                contentDescription = ambientLabel
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = RuneAbyss,
                                checkedTrackColor = RuneCyan,
                                uncheckedThumbColor = RuneSilver,
                                uncheckedTrackColor = RuneViolet.copy(alpha = 0.35f),
                            ),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = reducedLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = RuneSilver.copy(
                                    alpha = if (settings.enabled) 1f else 0.55f,
                                ),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.ambient_reduced_description),
                                style = MaterialTheme.typography.bodySmall,
                                color = RuneSilver.copy(
                                    alpha = if (settings.enabled) 0.72f else 0.45f,
                                ),
                            )
                        }
                        Switch(
                            checked = settings.reducedActivity,
                            onCheckedChange = { checked ->
                                AmbientController.setReducedActivity(context, checked)
                            },
                            enabled = settings.enabled,
                            modifier = Modifier.semantics {
                                contentDescription = reducedLabel
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = RuneAbyss,
                                checkedTrackColor = RuneCyan,
                                uncheckedThumbColor = RuneSilver,
                                uncheckedTrackColor = RuneViolet.copy(alpha = 0.35f),
                            ),
                        )
                    }
                    if (uiState.saveFailed) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.ambient_error_save),
                            style = MaterialTheme.typography.bodySmall,
                            color = RuneCyan,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}
