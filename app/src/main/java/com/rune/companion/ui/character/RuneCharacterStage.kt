package com.rune.companion.ui.character

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import com.rune.companion.R
import com.rune.companion.customization.CosmeticSlot
import com.rune.companion.customization.EquippedCosmetics

/**
 * Layers RUNE back to front using design-space coordinates:
 * back cosmetic effect, rings, body, outfit, head accessory, eyes, chest glyph
 * glow, hover core.
 *
 * [body] or [idleFrames] must already be loaded, so the idle clock can only run
 * while the character is actually present, [isVisible] is true, and the lifecycle
 * is RESUMED.
 */
@Composable
fun RuneCharacterStage(
    body: ImageBitmap?,
    modifier: Modifier = Modifier,
    expression: RuneExpression = RuneExpression.Neutral,
    anchors: RuneAnchors = RuneAnchors.Unset,
    isVisible: Boolean = true,
    interactionConfig: RuneInteractionConfig = RuneInteractionConfig.Default,
    onInteractionAccepted: () -> Unit = {},
    idleFrames: List<ImageBitmap> = emptyList(),
    equippedCosmetics: EquippedCosmetics = EquippedCosmetics(),
) {
    val isResumed = rememberRuneLifecycleResumed()
    val hasCharacter = idleFrames.isNotEmpty() || body != null
    val interactionActive = RuneIdleMotion.shouldAnimate(
        isVisible = isVisible,
        isResumed = isResumed.value,
        hasCharacter = hasCharacter,
    )
    val idleTimeMs = rememberRuneIdleTimeMs(active = interactionActive)
    val interactionState = remember { mutableStateOf(RuneInteractionState()) }
    val currentConfig = rememberUpdatedState(interactionConfig)
    val currentOnAccepted = rememberUpdatedState(onInteractionAccepted)

    val displayedExpression by remember(expression) {
        derivedStateOf {
            RuneInteractionEngine.displayedExpression(
                state = interactionState.value,
                nowMs = idleTimeMs.value,
                baseExpression = expression,
            )
        }
    }

    val interactLabel = stringResource(R.string.character_interact_action)
    val interactionModifier = if (interactionActive) {
        Modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val hit = RuneStageGeometry.hitsBody(
                        canvasWidth = size.width.toFloat(),
                        canvasHeight = size.height.toFloat(),
                        x = offset.x,
                        y = offset.y,
                    )
                    if (hit) {
                        val result = RuneInteractionEngine.onTap(
                            state = interactionState.value,
                            nowMs = idleTimeMs.value,
                            config = currentConfig.value,
                        )
                        if (result.accepted) {
                            interactionState.value = result.state
                            currentOnAccepted.value()
                        }
                    }
                }
            }
            .semantics {
                onClick(label = interactLabel) {
                    val result = RuneInteractionEngine.onTap(
                        state = interactionState.value,
                        nowMs = idleTimeMs.value,
                        config = currentConfig.value,
                    )
                    if (result.accepted) {
                        interactionState.value = result.state
                        currentOnAccepted.value()
                    }
                    true
                }
            }
    } else {
        Modifier
    }

    Box(modifier = modifier.then(interactionModifier)) {
        RuneCosmeticLayer(
            slot = CosmeticSlot.EFFECT,
            equippedCosmetics = equippedCosmetics,
            body = body,
            idleFrames = idleFrames,
            idleTimeMs = idleTimeMs,
            modifier = Modifier.matchParentSize(),
        )
        RuneHoverRingLayer(anchors = anchors, modifier = Modifier.matchParentSize())
        RuneBodyLayer(
            body = body,
            idleFrames = idleFrames,
            idleTimeMs = idleTimeMs,
            modifier = Modifier.matchParentSize(),
        )
        RuneCosmeticLayer(
            slot = CosmeticSlot.OUTFIT,
            equippedCosmetics = equippedCosmetics,
            body = body,
            idleFrames = idleFrames,
            idleTimeMs = idleTimeMs,
            modifier = Modifier.matchParentSize(),
        )
        RuneCosmeticLayer(
            slot = CosmeticSlot.HEAD_ACCESSORY,
            equippedCosmetics = equippedCosmetics,
            body = body,
            idleFrames = idleFrames,
            idleTimeMs = idleTimeMs,
            modifier = Modifier.matchParentSize(),
        )
        RuneExpressionLayer(
            expression = displayedExpression,
            anchor = anchors.faceplate,
            idleTimeMs = idleTimeMs,
            modifier = Modifier.matchParentSize(),
        )
        RuneEnergyEffectLayer(
            anchor = anchors.chestGlyph,
            idleTimeMs = idleTimeMs,
            modifier = Modifier.matchParentSize(),
        )
        RuneHoverCoreLayer(
            anchors = anchors,
            idleTimeMs = idleTimeMs,
            modifier = Modifier.matchParentSize(),
        )
    }
}
