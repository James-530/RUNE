package com.rune.companion.quickball

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

class QuickBallScreenshotSaver(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()
    private var released = false

    fun save(bitmap: Bitmap, onResult: (Boolean) -> Unit) {
        try {
            executor.execute {
                val saved = writeBitmap(bitmap)
                mainHandler.post {
                    if (!released) onResult(saved)
                }
            }
        } catch (_: RejectedExecutionException) {
            bitmap.recycle()
            if (!released) onResult(false)
        }
    }

    fun release() {
        released = true
        mainHandler.removeCallbacksAndMessages(null)
        executor.shutdownNow()
    }

    private fun writeBitmap(bitmap: Bitmap): Boolean {
        val resolver = appContext.contentResolver
        val fileName = "RUNE_${TIMESTAMP_FORMAT.format(Date())}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_PICTURES}/$ALBUM_NAME",
            )
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = try {
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        } catch (_: RuntimeException) {
            bitmap.recycle()
            return false
        }
        if (uri == null) {
            bitmap.recycle()
            return false
        }

        var saved = false
        try {
            val wroteBytes = resolver.openOutputStream(uri)?.use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            } == true
            bitmap.recycle()
            if (wroteBytes) {
                val finished = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, finished, null, null)
                saved = true
            } else {
                resolver.delete(uri, null, null)
            }
        } catch (_: RuntimeException) {
            bitmap.recycle()
            try {
                resolver.delete(uri, null, null)
            } catch (_: RuntimeException) {
                // Leave the pending item for the system to clean up.
            }
        }
        return saved
    }

    private companion object {
        const val ALBUM_NAME = "RUNE"
        val TIMESTAMP_FORMAT = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
    }
}
