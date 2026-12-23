package com.rune.companion.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.rune.companion.R
import com.rune.companion.ui.character.RuneAssetPaths
import com.rune.companion.ui.character.RuneAssetState
import com.rune.companion.ui.character.RuneCharacterStage
import com.rune.companion.ui.character.RuneTemporaryPreview
import com.rune.companion.ui.character.rememberRuneAsset
import com.rune.companion.ui.components.RuneBackdrop
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneTheme
import com.rune.companion.ui.theme.RuneViolet

@Composable
fun RuneHomeScreen(modifier: Modifier = Modifier) {
    val bodyAsset = rememberRuneAsset(RuneAssetPaths.BODY_IDLE)
    val previewAsset = rememberRuneAsset(
        path = RuneTemporaryPreview.REFERENCE_PATH,
        enabled = RuneTemporaryPreview.ENABLED && bodyAsset !is RuneAssetState.Ready,
    )
    val stageBody = (bodyAsset as? RuneAssetState.Ready)?.image
        ?: (previewAsset as? RuneAssetState.Ready)?.image
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
    ) {
        if (stageBody != null) {
            RuneCharacterStage(
                body = stageBody,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            FoundationContent(modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun FoundationContent(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayLarge,
                color = RuneCyan,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.titleMedium,
                color = RuneSilver,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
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
            Spacer(Modifier.height(28.dp))
            Text(
                text = stringResource(R.string.foundation_status),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF060818, widthDp = 360, heightDp = 800)
@Composable
private fun RuneHomeScreenPreview() {
    RuneTheme {
        RuneBackdrop {
            RuneHomeScreen()
        }
    }
}
