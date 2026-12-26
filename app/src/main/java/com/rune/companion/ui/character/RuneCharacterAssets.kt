package com.rune.companion.ui.character

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

enum class RuneCharacterRenderMode {
    PRODUCTION_LAYERED,
    DRAFT_FALLBACK,
    PREVIEW_FALLBACK,
    NONE,
}

data class RuneCharacterAssets(
    val mode: RuneCharacterRenderMode = RuneCharacterRenderMode.NONE,
    val body: ImageBitmap? = null,
    val idleFrames: List<ImageBitmap> = emptyList(),
) {
    val hasCharacter: Boolean
        get() = body != null || idleFrames.isNotEmpty()
}

enum class RuneAssetStatus {
    LOADING,
    MISSING,
    READY,
}

data class RuneCharacterAssetInput(
    val bodyStatus: RuneAssetStatus = RuneAssetStatus.LOADING,
    val bodyWidth: Int = 0,
    val bodyHeight: Int = 0,
    val idleStatus: RuneAssetStatus = RuneAssetStatus.LOADING,
    val previewStatus: RuneAssetStatus = RuneAssetStatus.LOADING,
)

/**
 * Source precedence for the layered character stage. A production body is only
 * accepted at the approved master dimensions; otherwise the unchanged draft
 * idle frames and then the temporary preview remain fallbacks.
 */
object RuneCharacterAssetResolver {
    fun isValidProductionBody(width: Int, height: Int): Boolean =
        width == RuneStageSpec.BODY_MASTER_WIDTH_PX &&
            height == RuneStageSpec.BODY_MASTER_HEIGHT_PX

    fun isProductionLayered(mode: RuneCharacterRenderMode): Boolean =
        mode == RuneCharacterRenderMode.PRODUCTION_LAYERED

    fun resolve(input: RuneCharacterAssetInput): RuneCharacterRenderMode = when {
        input.bodyStatus == RuneAssetStatus.READY &&
            isValidProductionBody(input.bodyWidth, input.bodyHeight) ->
            RuneCharacterRenderMode.PRODUCTION_LAYERED
        input.bodyStatus == RuneAssetStatus.LOADING ->
            RuneCharacterRenderMode.NONE
        input.idleStatus == RuneAssetStatus.READY ->
            RuneCharacterRenderMode.DRAFT_FALLBACK
        input.idleStatus == RuneAssetStatus.LOADING ->
            RuneCharacterRenderMode.NONE
        input.previewStatus == RuneAssetStatus.READY ->
            RuneCharacterRenderMode.PREVIEW_FALLBACK
        else -> RuneCharacterRenderMode.NONE
    }
}

private fun RuneAssetState.status(): RuneAssetStatus = when (this) {
    RuneAssetState.Loading -> RuneAssetStatus.LOADING
    RuneAssetState.Missing -> RuneAssetStatus.MISSING
    is RuneAssetState.Ready -> RuneAssetStatus.READY
}

private fun RuneIdleAnimationState.status(): RuneAssetStatus = when (this) {
    RuneIdleAnimationState.Loading -> RuneAssetStatus.LOADING
    RuneIdleAnimationState.Missing -> RuneAssetStatus.MISSING
    is RuneIdleAnimationState.Ready ->
        if (frames.size == RuneStageSpec.IDLE_FRAME_COUNT &&
            frames.all { RuneAssetValidation.isValidIdleFrame(it.width, it.height) }
        ) {
            RuneAssetStatus.READY
        } else {
            RuneAssetStatus.MISSING
        }
}

@Composable
fun rememberRuneCharacterAssets(): RuneCharacterAssets {
    val bodyAsset = rememberRuneAsset(path = RuneAssetPaths.BODY_IDLE)
    val bodyImage = (bodyAsset as? RuneAssetState.Ready)?.image
    val productionBodyValid = bodyImage != null &&
        RuneCharacterAssetResolver.isValidProductionBody(bodyImage.width, bodyImage.height)
    val fallbackEnabled = bodyAsset is RuneAssetState.Missing ||
        (bodyAsset is RuneAssetState.Ready && !productionBodyValid)

    val idleAnimation = rememberRuneIdleAnimation(enabled = fallbackEnabled)
    val idleFrames = (idleAnimation as? RuneIdleAnimationState.Ready)?.frames.orEmpty()
    val idleStatus = idleAnimation.status()
    val previewEnabled = fallbackEnabled &&
        RuneTemporaryPreview.ENABLED &&
        idleStatus == RuneAssetStatus.MISSING
    val previewAsset = rememberRuneAsset(
        path = RuneTemporaryPreview.REFERENCE_PATH,
        enabled = previewEnabled,
    )
    val previewImage = (previewAsset as? RuneAssetState.Ready)?.image

    val mode = RuneCharacterAssetResolver.resolve(
        RuneCharacterAssetInput(
            bodyStatus = bodyAsset.status(),
            bodyWidth = bodyImage?.width ?: 0,
            bodyHeight = bodyImage?.height ?: 0,
            idleStatus = idleStatus,
            previewStatus = if (RuneTemporaryPreview.ENABLED) {
                previewAsset.status()
            } else {
                RuneAssetStatus.MISSING
            },
        ),
    )
    val body = when (mode) {
        RuneCharacterRenderMode.PRODUCTION_LAYERED -> bodyImage
        RuneCharacterRenderMode.PREVIEW_FALLBACK -> previewImage
        else -> null
    }
    val frames = if (mode == RuneCharacterRenderMode.DRAFT_FALLBACK) {
        idleFrames
    } else {
        emptyList()
    }
    return RuneCharacterAssets(mode = mode, body = body, idleFrames = frames)
}
