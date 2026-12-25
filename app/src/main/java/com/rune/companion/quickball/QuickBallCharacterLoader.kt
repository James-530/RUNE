package com.rune.companion.quickball

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import com.rune.companion.ui.character.RuneAssetPaths
import com.rune.companion.ui.character.RuneStageSpec
import com.rune.companion.ui.character.RuneTemporaryPreview
import java.io.IOException
import java.util.concurrent.Executors
import kotlin.math.roundToInt

class QuickBallCharacter(
    val frames: List<Bitmap>,
    val fallbackBitmap: Bitmap?,
) {
    fun recycle() {
        frames.forEach { bitmap ->
            if (!bitmap.isRecycled) bitmap.recycle()
        }
        fallbackBitmap?.let { bitmap ->
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }
}

class QuickBallCharacterLoader(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()
    @Volatile
    private var released = false
    private var currentCharacter: QuickBallCharacter? = null

    fun load(onLoaded: (QuickBallCharacter?) -> Unit) {
        if (released) {
            onLoaded(null)
            return
        }
        executor.execute {
            val character = decodeCharacter()
            mainHandler.post {
                if (released) {
                    character?.recycle()
                    return@post
                }
                currentCharacter?.recycle()
                currentCharacter = character
                onLoaded(character)
            }
        }
    }

    fun release() {
        released = true
        mainHandler.removeCallbacksAndMessages(null)
        executor.shutdownNow()
        currentCharacter?.recycle()
        currentCharacter = null
    }

    private fun decodeCharacter(): QuickBallCharacter? {
        decodeIdleFrames()?.let { frames ->
            return QuickBallCharacter(frames = frames, fallbackBitmap = null)
        }
        decodeFallbackBitmap()?.let { bitmap ->
            return QuickBallCharacter(frames = emptyList(), fallbackBitmap = bitmap)
        }
        return null
    }

    private fun decodeIdleFrames(): List<Bitmap>? {
        val frames = ArrayList<Bitmap>(RuneStageSpec.IDLE_FRAME_COUNT)
        val targetDimension = quickBallTargetDimension()
        for (index in 0 until RuneStageSpec.IDLE_FRAME_COUNT) {
            val bitmap = decodeFirstAvailable(
                basePath = RuneAssetPaths.idleFrame(index),
                targetMaxDimension = targetDimension,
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

    private fun decodeFallbackBitmap(): Bitmap? {
        val candidates = buildList {
            add(RuneAssetPaths.BODY_IDLE)
            if (RuneTemporaryPreview.ENABLED) add(RuneTemporaryPreview.REFERENCE_PATH)
        }
        for (basePath in candidates) {
            decodeFirstAvailable(basePath, TARGET_FALLBACK_MAX_DIMENSION)?.let { return it }
        }
        return null
    }

    private fun decodeFirstAvailable(
        basePath: String,
        targetMaxDimension: Int,
    ): Bitmap? {
        for (extension in RuneAssetPaths.EXTENSIONS) {
            val path = "$basePath.$extension"
            val bitmap = try {
                decodeBounds(path)?.let { bounds ->
                    decodeSampled(path, bounds.first, bounds.second, targetMaxDimension)
                }
            } catch (_: IOException) {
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
        var sampleSize = 1
        val longest = maxOf(width, height)
        while (longest / sampleSize > targetMaxDimension) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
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
