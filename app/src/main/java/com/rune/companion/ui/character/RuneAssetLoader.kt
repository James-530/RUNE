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
import java.util.concurrent.CountDownLatch

sealed interface RuneAssetState {
    data object Loading : RuneAssetState
    data object Missing : RuneAssetState
    data class Ready(val image: ImageBitmap) : RuneAssetState
}

sealed interface RuneIdleAnimationState {
    data object Loading : RuneIdleAnimationState
    data object Missing : RuneIdleAnimationState
    data class Ready(val frames: List<ImageBitmap>) : RuneIdleAnimationState
}

internal const val RUNE_CACHE_BUDGET_BYTES = 32L * 1024L * 1024L
internal const val RUNE_BYTES_PER_PIXEL = 4L
internal const val RUNE_MISSING_ENTRY_BYTES = 1L

internal fun runeSafeAddBytes(first: Long, second: Long): Long {
    val safeFirst = first.coerceAtLeast(0L)
    val safeSecond = second.coerceAtLeast(0L)
    if (safeFirst > Long.MAX_VALUE - safeSecond) return Long.MAX_VALUE
    return safeFirst + safeSecond
}

internal fun runeImageByteSize(width: Int, height: Int): Long {
    if (width <= 0 || height <= 0) return 0L
    val safeWidth = width.toLong()
    val safeHeight = height.toLong()
    if (safeWidth > Long.MAX_VALUE / safeHeight) return Long.MAX_VALUE
    val pixels = safeWidth * safeHeight
    if (pixels > Long.MAX_VALUE / RUNE_BYTES_PER_PIXEL) return Long.MAX_VALUE
    return pixels * RUNE_BYTES_PER_PIXEL
}

internal fun runeAssetByteSize(state: RuneAssetState): Long = when (state) {
    RuneAssetState.Loading,
    RuneAssetState.Missing -> RUNE_MISSING_ENTRY_BYTES
    is RuneAssetState.Ready -> runeImageByteSize(state.image.width, state.image.height)
}

internal fun runeIdleAnimationByteSize(state: RuneIdleAnimationState): Long = when (state) {
    RuneIdleAnimationState.Loading,
    RuneIdleAnimationState.Missing -> RUNE_MISSING_ENTRY_BYTES
    is RuneIdleAnimationState.Ready -> state.frames.fold(0L) { total, frame ->
        runeSafeAddBytes(total, runeImageByteSize(frame.width, frame.height))
    }
}

/**
 * Tries each extension in order. A decoder runtime failure only fails that
 * extension so the next one can still be attempted. OutOfMemoryError is not caught.
 */
internal fun <T : Any> decodeFirstAvailable(
    extensions: List<String>,
    decode: (String) -> T?,
): T? {
    for (extension in extensions) {
        val result = try {
            decode(extension)
        } catch (_: RuntimeException) {
            null
        }
        if (result != null) return result
    }
    return null
}

internal fun buildIdleAnimationState(
    loadFrame: (String) -> RuneAssetState,
): RuneIdleAnimationState {
    val frames = ArrayList<ImageBitmap>(RuneStageSpec.IDLE_FRAME_COUNT)
    for (index in 0 until RuneStageSpec.IDLE_FRAME_COUNT) {
        val state = loadFrame(RuneAssetPaths.idleFrame(index))
        val image = (state as? RuneAssetState.Ready)?.image
            ?: return RuneIdleAnimationState.Missing
        if (!RuneAssetValidation.isValidIdleFrame(image.width, image.height)) {
            return RuneIdleAnimationState.Missing
        }
        frames += image
    }
    return RuneIdleAnimationState.Ready(frames.toList())
}

/**
 * Pure-Kotlin synchronized cache with single-flight loading and byte-budgeted
 * LRU eviction. Decoding runs outside the cache lock; evicted values are only
 * dereferenced, never recycled.
 */
internal class RuneAssetCacheCore<K : Any, V : Any>(
    maxBytes: Long,
    private val sizeOf: (V) -> Long,
) {
    private data class CachedValue<V>(val value: V, val bytes: Long)

    private class InFlight<V : Any> {
        private val latch = CountDownLatch(1)

        @Volatile
        private var outcome: Result<V>? = null

        fun complete(value: V) {
            outcome = Result.success(value)
            latch.countDown()
        }

        fun completeExceptionally(error: Throwable) {
            outcome = Result.failure(error)
            latch.countDown()
        }

        fun await(): V {
            var interrupted = false
            while (true) {
                try {
                    latch.await()
                    break
                } catch (_: InterruptedException) {
                    interrupted = true
                }
            }
            if (interrupted) {
                Thread.currentThread().interrupt()
            }
            val result = outcome ?: error("In-flight load completed without a result")
            return result.getOrThrow()
        }
    }

    private val maxBytes: Long

    init {
        require(maxBytes > 0L) { "Cache budget must be positive" }
        this.maxBytes = maxBytes
    }

    private val lock = Any()
    private val entries = LinkedHashMap<K, CachedValue<V>>(16, 0.75f, true)
    private val inFlight = HashMap<K, InFlight<V>>()
    private var cachedBytes = 0L

    val currentBytes: Long
        get() = synchronized(lock) { cachedBytes }

    fun get(key: K): V? = synchronized(lock) { entries[key]?.value }

    fun getOrLoad(key: K, load: () -> V): V {
        var ownerFlight: InFlight<V>? = null
        var existingFlight: InFlight<V>? = null
        synchronized(lock) {
            entries[key]?.let { return it.value }
            val flight = inFlight[key]
            if (flight == null) {
                val created = InFlight<V>()
                inFlight[key] = created
                ownerFlight = created
            } else {
                existingFlight = flight
            }
        }

        existingFlight?.let { return it.await() }

        val flight = ownerFlight ?: error("Missing in-flight load entry")
        val value = try {
            load()
        } catch (error: Exception) {
            synchronized(lock) {
                if (inFlight[key] === flight) {
                    inFlight.remove(key)
                }
            }
            flight.completeExceptionally(error)
            throw error
        }

        synchronized(lock) {
            putLocked(key, value)
            if (inFlight[key] === flight) {
                inFlight.remove(key)
            }
        }
        flight.complete(value)
        return value
    }

    private fun putLocked(key: K, value: V) {
        entries.remove(key)?.let { cachedBytes -= it.bytes }
        val bytes = sizeOf(value).coerceAtLeast(0L)
        if (bytes > maxBytes) return
        entries[key] = CachedValue(value, bytes)
        cachedBytes = runeSafeAddBytes(cachedBytes, bytes)
        val iterator = entries.entries.iterator()
        while (cachedBytes > maxBytes && iterator.hasNext()) {
            val entry = iterator.next()
            cachedBytes -= entry.value.bytes
            iterator.remove()
        }
    }
}

private sealed interface RuneCacheKey {
    data class Asset(val path: String) : RuneCacheKey
    data object IdleAnimation : RuneCacheKey
}

private sealed interface RuneCacheValue {
    val bytes: Long
}

private class AssetCacheValue(val state: RuneAssetState) : RuneCacheValue {
    override val bytes: Long = runeAssetByteSize(state)
}

private class IdleCacheValue(
    val idleState: RuneIdleAnimationState,
) : RuneCacheValue {
    override val bytes: Long = runeIdleAnimationByteSize(idleState)
}

internal class RuneAssetCacheStore(
    maxBytes: Long = RUNE_CACHE_BUDGET_BYTES,
) {
    private val core = RuneAssetCacheCore<RuneCacheKey, RuneCacheValue>(
        maxBytes = maxBytes,
        sizeOf = { it.bytes },
    )

    val currentBytes: Long
        get() = core.currentBytes

    fun getAsset(path: String): RuneAssetState? =
        (core.get(RuneCacheKey.Asset(path)) as? AssetCacheValue)?.state

    fun loadAsset(path: String, decode: (String) -> RuneAssetState): RuneAssetState {
        val value = core.getOrLoad(RuneCacheKey.Asset(path)) {
            AssetCacheValue(decode(path))
        }
        return (value as AssetCacheValue).state
    }

    fun getIdleAnimation(): RuneIdleAnimationState? =
        (core.get(RuneCacheKey.IdleAnimation) as? IdleCacheValue)?.idleState

    fun loadIdleAnimation(decode: (String) -> RuneAssetState): RuneIdleAnimationState {
        val value = core.getOrLoad(RuneCacheKey.IdleAnimation) {
            IdleCacheValue(buildIdleAnimationState(decode))
        }
        return (value as IdleCacheValue).idleState
    }
}

/** Process-wide cache so recomposition never loads or decodes the same asset twice. */
object RuneAssetCache {
    private val store = RuneAssetCacheStore(maxBytes = RUNE_CACHE_BUDGET_BYTES)

    fun get(path: String): RuneAssetState? = store.getAsset(path)

    fun load(context: Context, path: String): RuneAssetState {
        val appContext = context.applicationContext
        return store.loadAsset(path) { assetPath -> decodeAsset(appContext, assetPath) }
    }

    fun getIdleAnimation(): RuneIdleAnimationState? = store.getIdleAnimation()

    fun loadIdleAnimation(context: Context): RuneIdleAnimationState {
        val appContext = context.applicationContext
        return store.loadIdleAnimation { assetPath -> decodeAsset(appContext, assetPath) }
    }

    private fun decodeAsset(context: Context, path: String): RuneAssetState {
        val image = decodeFirstAvailable(RuneAssetPaths.EXTENSIONS) { extension ->
            decodeBitmap(context, "$path.$extension")?.asImageBitmap()
        }
        return if (image != null) RuneAssetState.Ready(image) else RuneAssetState.Missing
    }

    private fun decodeBitmap(context: Context, path: String): Bitmap? {
        return try {
            context.assets.open(path).use { stream ->
                BitmapFactory.decodeStream(
                    stream,
                    null,
                    BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    },
                )
            }
        } catch (_: IOException) {
            null
        }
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

@Composable
fun rememberRuneIdleAnimation(enabled: Boolean = true): RuneIdleAnimationState {
    val context = LocalContext.current.applicationContext
    var state by remember {
        mutableStateOf(
            RuneAssetCache.getIdleAnimation() ?: RuneIdleAnimationState.Loading,
        )
    }
    LaunchedEffect(enabled) {
        if (enabled && state is RuneIdleAnimationState.Loading) {
            state = withContext(Dispatchers.IO) {
                RuneAssetCache.loadIdleAnimation(context)
            }
        }
    }
    return state
}
