package com.rune.companion.quickball

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import com.rune.companion.ui.character.RuneAssetPaths
import com.rune.companion.ui.character.RuneTemporaryPreview
import java.io.IOException
import java.util.concurrent.Executors

class QuickBallCharacterLoader(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()
    @Volatile
    private var released = false
    private var currentBitmap: Bitmap? = null

    fun load(onLoaded: (Bitmap?) -> Unit) {
        if (released) {
            onLoaded(null)
            return
        }
        executor.execute {
            val bitmap = decodeBestCharacter()
            mainHandler.post {
                if (released) {
                    bitmap?.recycle()
                    return@post
                }
                currentBitmap?.recycle()
                currentBitmap = bitmap
                onLoaded(bitmap)
            }
        }
    }

    fun release() {
        released = true
        mainHandler.removeCallbacksAndMessages(null)
        executor.shutdownNow()
        currentBitmap?.recycle()
        currentBitmap = null
    }

    private fun decodeBestCharacter(): Bitmap? {
        val candidates = buildList {
            add(RuneAssetPaths.BODY_IDLE)
            if (RuneTemporaryPreview.ENABLED) add(RuneTemporaryPreview.REFERENCE_PATH)
        }
        for (basePath in candidates) {
            for (extension in RuneAssetPaths.EXTENSIONS) {
                val path = "$basePath.$extension"
                val bitmap = try {
                    decodeBounds(path)?.let { bounds ->
                        decodeSampled(path, bounds.first, bounds.second)
                    }
                } catch (_: IOException) {
                    null
                }
                if (bitmap != null) return bitmap
            }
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

    private fun decodeSampled(path: String, width: Int, height: Int): Bitmap? {
        var sampleSize = 1
        var longest = maxOf(width, height)
        while (longest / sampleSize > TARGET_MAX_DIMENSION) {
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
        const val TARGET_MAX_DIMENSION = 768
    }
}
