package com.rune.companion.ui.character

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

sealed interface RuneAssetState {
    data object Loading : RuneAssetState
    data object Missing : RuneAssetState
    data class Ready(val image: ImageBitmap) : RuneAssetState
}

/** Process-wide cache so recomposition never loads or decodes the same asset twice. */
object RuneAssetCache {
    private val entries = ConcurrentHashMap<String, RuneAssetState>()

    fun get(path: String): RuneAssetState? = entries[path]

    fun load(context: Context, path: String): RuneAssetState {
        entries[path]?.let { return it }
        val result = decode(context.applicationContext, path)
        entries[path] = result
        return result
    }

    private fun decode(context: Context, path: String): RuneAssetState {
        for (extension in RuneAssetPaths.EXTENSIONS) {
            try {
                val bitmap = context.assets.open("$path.$extension").use { stream ->
                    BitmapFactory.decodeStream(
                        stream,
                        null,
                        BitmapFactory.Options().apply {
                            inPreferredConfig = Bitmap.Config.ARGB_8888
                        },
                    )
                }
                if (bitmap != null) {
                    return RuneAssetState.Ready(bitmap.asImageBitmap())
                }
            } catch (_: IOException) {
                // Try the next supported extension.
            }
        }
        return RuneAssetState.Missing
    }
}

@Composable
fun rememberRuneAsset(path: String, enabled: Boolean = true): RuneAssetState {
    val context = LocalContext.current.applicationContext
    var state by remember(path) {
        mutableStateOf(RuneAssetCache.get(path) ?: RuneAssetState.Loading)
    }
    LaunchedEffect(path, enabled) {
        if (enabled && state is RuneAssetState.Loading) {
            state = withContext(Dispatchers.IO) {
                RuneAssetCache.load(context, path)
            }
        }
    }
    return state
}
