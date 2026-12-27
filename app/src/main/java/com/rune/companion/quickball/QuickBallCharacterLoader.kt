package com.rune.companion.quickball

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import com.rune.companion.ui.character.RuneAssetPaths
import com.rune.companion.ui.character.RuneAssetValidation
import com.rune.companion.ui.character.RuneCharacterAssetResolver
import com.rune.companion.ui.character.RuneExpression
import com.rune.companion.ui.character.RuneStageSpec
import com.rune.companion.ui.character.RuneTemporaryPreview
import java.io.IOException
import java.util.Collections
import java.util.IdentityHashMap
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import kotlin.math.roundToInt

class QuickBallProductionLayers(
    val body: Bitmap,
    val neutralEyes: Bitmap? = null,
    val blinkEyes: Bitmap? = null,
    val glyphGlow: Bitmap? = null,
    val hoverStrip: Bitmap? = null,
    val ringViolet: Bitmap? = null,
    val ringCyan: Bitmap? = null,
)

class QuickBallCharacter(
    val production: QuickBallProductionLayers? = null,
    val frames: List<Bitmap> = emptyList(),
    val fallbackBitmap: Bitmap? = null,
) {
    private val recycler = QuickBallRecycleBag<Bitmap>(
        isRecycled = { it.isRecycled },
        recycleValue = { it.recycle() },
    )

    fun recycle() {
        production?.let { layers ->
            recycler.recycle(layers.body)
            recycler.recycle(layers.neutralEyes)
            recycler.recycle(layers.blinkEyes)
            recycler.recycle(layers.glyphGlow)
            recycler.recycle(layers.hoverStrip)
            recycler.recycle(layers.ringViolet)
            recycler.recycle(layers.ringCyan)
        }
        frames.forEach { recycler.recycle(it) }
        recycler.recycle(fallbackBitmap)
    }
}

internal class QuickBallRecycleBag<T : Any>(
    private val isRecycled: (T) -> Boolean,
    private val recycleValue: (T) -> Unit,
) {
    private val seen = Collections.newSetFromMap(IdentityHashMap<T, Boolean>())

    fun recycle(value: T?) {
        if (value == null || !seen.add(value)) return
        if (!isRecycled(value)) recycleValue(value)
    }
}

internal class QuickBallDeliveryGate<T : Any>(
    private val recycle: (T) -> Unit,
) {
    @Volatile
    private var released = false
    private var current: T? = null

    fun deliver(value: T?, onLoaded: (T?) -> Unit) {
        if (released) {
            value?.let(recycle)
            return
        }
        current?.let(recycle)
        current = value
        onLoaded(value)
    }

    fun release() {
        if (released) return
        released = true
        current?.let(recycle)
        current = null
    }
}

internal enum class QuickBallCharacterKind {
    PRODUCTION_LAYERED,
    DRAFT_FALLBACK,
    STATIC_BODY_FALLBACK,
    PREVIEW_FALLBACK,
}

internal data class QuickBallCharacterSelection<T : Any>(
    val kind: QuickBallCharacterKind,
    val value: T,
)

internal inline fun <T : Any> selectQuickBallCharacter(
    loadProduction: () -> T?,
    loadDraft: () -> T?,
    loadStaticBody: () -> T?,
    loadPreview: () -> T?,
): QuickBallCharacterSelection<T>? {
    loadProduction()?.let {
        return QuickBallCharacterSelection(QuickBallCharacterKind.PRODUCTION_LAYERED, it)
    }
    loadDraft()?.let {
        return QuickBallCharacterSelection(QuickBallCharacterKind.DRAFT_FALLBACK, it)
    }
    loadStaticBody()?.let {
        return QuickBallCharacterSelection(QuickBallCharacterKind.STATIC_BODY_FALLBACK, it)
    }
    loadPreview()?.let {
        return QuickBallCharacterSelection(QuickBallCharacterKind.PREVIEW_FALLBACK, it)
    }
    return null
}

internal class QuickBallProductionSet<T : Any>(
    val body: T,
    val neutralEyes: T?,
    val blinkEyes: T?,
    val glyphGlow: T?,
    val hoverStrip: T?,
    val ringViolet: T?,
    val ringCyan: T?,
)

internal inline fun <T : Any> loadProductionSet(
    loadBody: () -> T?,
    loadNeutralEyes: () -> T?,
    loadBlinkEyes: () -> T?,
    loadGlyphGlow: () -> T?,
    loadHoverStrip: () -> T?,
    loadRingViolet: () -> T?,
    loadRingCyan: () -> T?,
): QuickBallProductionSet<T>? {
    val body = loadBody() ?: return null
    return QuickBallProductionSet(
        body = body,
        neutralEyes = loadNeutralEyes(),
        blinkEyes = loadBlinkEyes(),
        glyphGlow = loadGlyphGlow(),
        hoverStrip = loadHoverStrip(),
        ringViolet = loadRingViolet(),
        ringCyan = loadRingCyan(),
    )
}

internal fun quickBallSampleSize(
    sourceWidth: Int,
    sourceHeight: Int,
    targetMaxDimension: Int,
): Int {
    if (sourceWidth <= 0 || sourceHeight <= 0 || targetMaxDimension <= 0) return 1
    var sampleSize = 1
    val longest = maxOf(sourceWidth, sourceHeight)
    while (longest / sampleSize > targetMaxDimension) {
        sampleSize *= 2
    }
    return sampleSize
}

internal fun quickBallAssetTargetDimension(
    characterTargetDimension: Int,
    designWidth: Float,
    designHeight: Float,
): Int {
    val designMax = maxOf(designWidth, designHeight)
    if (characterTargetDimension <= 0 || designMax <= 0f) return 1
    return (characterTargetDimension * (designMax / RuneStageSpec.BODY_HEIGHT))
        .roundToInt()
        .coerceAtLeast(1)
}

class QuickBallCharacterLoader(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()
    @Volatile
    private var released = false
    private val delivery = QuickBallDeliveryGate<QuickBallCharacter> { it.recycle() }

    fun load(onLoaded: (QuickBallCharacter?) -> Unit) {
        if (released) {
            onLoaded(null)
            return
        }
        try {
            executor.execute {
                val character = decodeCharacter()
                mainHandler.post {
                    if (released) {
                        character?.recycle()
                        return@post
                    }
                    delivery.deliver(character, onLoaded)
                }
            }
        } catch (_: RejectedExecutionException) {
            onLoaded(null)
        }
    }

    fun release() {
        released = true
        executor.shutdownNow()
        delivery.release()
    }

    private fun decodeCharacter(): QuickBallCharacter? {
        val selection = selectQuickBallCharacter(
            loadProduction = { decodeProductionCharacter() },
            loadDraft = {
                decodeIdleFrames()?.let { frames ->
                    QuickBallCharacter(frames = frames)
                }
            },
            loadStaticBody = {
                decodeFallbackCandidate(RuneAssetPaths.BODY_IDLE)?.let { bitmap ->
                    QuickBallCharacter(fallbackBitmap = bitmap)
                }
            },
            loadPreview = {
                if (!RuneTemporaryPreview.ENABLED) {
                    null
                } else {
                    decodeFallbackCandidate(RuneTemporaryPreview.REFERENCE_PATH)?.let { bitmap ->
                        QuickBallCharacter(fallbackBitmap = bitmap)
                    }
                }
            },
        )
        return selection?.value
    }

    private fun decodeProductionCharacter(): QuickBallCharacter? {
        val characterTarget = quickBallTargetDimension()
        val set = loadProductionSet(
            loadBody = {
                decodeValidatedAsset(
                    basePath = RuneAssetPaths.BODY_IDLE,
                    targetMaxDimension = quickBallAssetTargetDimension(
                        characterTargetDimension = characterTarget,
                        designWidth = RuneStageSpec.BODY_WIDTH,
                        designHeight = RuneStageSpec.BODY_HEIGHT,
                    ),
                    isValidDimensions = { width, height ->
                        RuneCharacterAssetResolver.isValidProductionBody(width, height)
                    },
                )
            },
            loadNeutralEyes = {
                decodeOptionalOverlay(
                    basePath = RuneAssetPaths.expression(RuneExpression.Neutral),
                    characterTarget = characterTarget,
                    designWidth = RuneStageSpec.EXPRESSION_WIDTH,
                    designHeight = RuneStageSpec.EXPRESSION_HEIGHT,
                    isValidDimensions = RuneAssetValidation::isValidExpression,
                )
            },
            loadBlinkEyes = {
                decodeOptionalOverlay(
                    basePath = RuneAssetPaths.EYES_BLINK,
                    characterTarget = characterTarget,
                    designWidth = RuneStageSpec.EXPRESSION_WIDTH,
                    designHeight = RuneStageSpec.EXPRESSION_HEIGHT,
                    isValidDimensions = RuneAssetValidation::isValidExpression,
                )
            },
            loadGlyphGlow = {
                decodeOptionalOverlay(
                    basePath = RuneAssetPaths.GLYPH_GLOW,
                    characterTarget = characterTarget,
                    designWidth = RuneStageSpec.GLYPH_GLOW_SIZE,
                    designHeight = RuneStageSpec.GLYPH_GLOW_SIZE,
                    isValidDimensions = RuneAssetValidation::isValidGlyphGlow,
                )
            },
            loadHoverStrip = {
                decodeOptionalOverlay(
                    basePath = RuneAssetPaths.HOVER_CORE_STRIP,
                    characterTarget = characterTarget,
                    designWidth = RuneStageSpec.HOVER_FRAME_WIDTH * RuneStageSpec.HOVER_FRAME_COUNT,
                    designHeight = RuneStageSpec.HOVER_FRAME_HEIGHT,
                    isValidDimensions = RuneAssetValidation::isValidHoverCoreStrip,
                )
            },
            loadRingViolet = {
                decodeOptionalOverlay(
                    basePath = RuneAssetPaths.RING_VIOLET,
                    characterTarget = characterTarget,
                    designWidth = RuneStageSpec.RING_WIDTH,
                    designHeight = RuneStageSpec.RING_HEIGHT,
                    isValidDimensions = RuneAssetValidation::isValidRing,
                )
            },
            loadRingCyan = {
                decodeOptionalOverlay(
                    basePath = RuneAssetPaths.RING_CYAN,
                    characterTarget = characterTarget,
                    designWidth = RuneStageSpec.RING_WIDTH,
                    designHeight = RuneStageSpec.RING_HEIGHT,
                    isValidDimensions = RuneAssetValidation::isValidRing,
                )
            },
        ) ?: return null
        return QuickBallCharacter(
            production = QuickBallProductionLayers(
                body = set.body,
                neutralEyes = set.neutralEyes,
                blinkEyes = set.blinkEyes,
                glyphGlow = set.glyphGlow,
                hoverStrip = set.hoverStrip,
                ringViolet = set.ringViolet,
                ringCyan = set.ringCyan,
            ),
        )
    }

    private fun decodeOptionalOverlay(
        basePath: String,
        characterTarget: Int,
        designWidth: Float,
        designHeight: Float,
        isValidDimensions: (Int, Int) -> Boolean,
    ): Bitmap? = decodeValidatedAsset(
        basePath = basePath,
        targetMaxDimension = quickBallAssetTargetDimension(
            characterTargetDimension = characterTarget,
            designWidth = designWidth,
            designHeight = designHeight,
        ),
        isValidDimensions = isValidDimensions,
    )

    private fun decodeIdleFrames(): List<Bitmap>? {
        val frames = ArrayList<Bitmap>(RuneStageSpec.IDLE_FRAME_COUNT)
        val targetDimension = quickBallTargetDimension()
        for (index in 0 until RuneStageSpec.IDLE_FRAME_COUNT) {
            val bitmap = decodeValidatedAsset(
                basePath = RuneAssetPaths.idleFrame(index),
                targetMaxDimension = targetDimension,
                isValidDimensions = RuneAssetValidation::isValidIdleFrame,
            )
            if (bitmap == null) {
                frames.forEach { it.recycle() }
                return null
            }
            frames += bitmap
        }
        return frames
    }

    private fun quickBallTargetDimension(): Int {
        val density = appContext.resources.displayMetrics.density
        return (QuickBallWheelGeometry.CHARACTER_HEIGHT_DP * density * DENSITY_MARGIN)
            .roundToInt()
            .coerceAtLeast(1)
    }

    private fun decodeFallbackCandidate(basePath: String): Bitmap? =
        decodeFirstAvailable(basePath, TARGET_FALLBACK_MAX_DIMENSION)

    private fun decodeValidatedAsset(
        basePath: String,
        targetMaxDimension: Int,
        isValidDimensions: (Int, Int) -> Boolean,
    ): Bitmap? = decodeFirstAvailable(
        basePath = basePath,
        targetMaxDimension = targetMaxDimension,
        isValidDimensions = isValidDimensions,
    )

    private fun decodeFirstAvailable(
        basePath: String,
        targetMaxDimension: Int,
        isValidDimensions: ((Int, Int) -> Boolean)? = null,
    ): Bitmap? {
        for (extension in RuneAssetPaths.EXTENSIONS) {
            val path = "$basePath.$extension"
            val bounds = try {
                decodeBounds(path)
            } catch (_: IOException) {
                null
            } catch (_: RuntimeException) {
                null
            } ?: continue
            if (isValidDimensions != null &&
                !isValidDimensions(bounds.first, bounds.second)
            ) {
                continue
            }
            val bitmap = try {
                decodeSampled(path, bounds.first, bounds.second, targetMaxDimension)
            } catch (_: IOException) {
                null
            } catch (_: RuntimeException) {
                null
            }
            if (bitmap != null) return bitmap
        }
        return null
    }

    private fun decodeBounds(path: String): Pair<Int, Int>? {
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        appContext.assets.open(path).use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
        if (options.outWidth <= 0 || options.outHeight <= 0) return null
        return options.outWidth to options.outHeight
    }

    private fun decodeSampled(
        path: String,
        width: Int,
        height: Int,
        targetMaxDimension: Int,
    ): Bitmap? {
        val options = BitmapFactory.Options().apply {
            inSampleSize = quickBallSampleSize(width, height, targetMaxDimension)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return appContext.assets.open(path).use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
    }

    private companion object {
        const val TARGET_FALLBACK_MAX_DIMENSION = 768
        const val DENSITY_MARGIN = 1.5f
    }
}
