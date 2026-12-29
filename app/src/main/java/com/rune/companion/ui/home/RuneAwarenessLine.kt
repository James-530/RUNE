package com.rune.companion.ui.home

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rune.companion.R
import com.rune.companion.behavior.RuneAwarenessCue
import com.rune.companion.behavior.RuneAwarenessCueType
import com.rune.companion.ui.theme.RuneSilver

@Composable
fun RuneAwarenessLine(
    cue: RuneAwarenessCue?,
    modifier: Modifier = Modifier,
) {
    if (cue == null) return
    Text(
        text = stringResource(cue.type.messageRes()),
        style = MaterialTheme.typography.bodySmall,
        color = RuneSilver.copy(alpha = 0.86f),
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

@StringRes
private fun RuneAwarenessCueType.messageRes(): Int = when (this) {
    RuneAwarenessCueType.LONG_ABSENCE -> R.string.awareness_long_absence
    RuneAwarenessCueType.LATE_NIGHT -> R.string.awareness_late_night
    RuneAwarenessCueType.PENDING_QUESTS -> R.string.awareness_pending_quests
}
