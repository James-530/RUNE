package com.rune.companion.ui.character

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.colorspace.ColorSpace
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class RuneAssetCacheTest {
    @Test
    fun cacheBudget_is32MiB() {
        assertEquals(33_554_432L, RUNE_CACHE_BUDGET_BYTES)
    }

    @Test
    fun imageByteSize_usesArgb8888AndSafeLongMath() {
        assertEquals(4L, RUNE_BYTES_PER_PIXEL)
        assertEquals(1_048_576L, runeImageByteSize(512, 512))
        assertEquals(6_291_456L, runeImageByteSize(1024, 1536))
        assertEquals(0L, runeImageByteSize(0, 512))
        assertEquals(0L, runeImageByteSize(512, 0))
        assertEquals(0L, runeImageByteSize(-1, 512))
        assertEquals(Long.MAX_VALUE, runeImageByteSize(Int.MAX_VALUE, Int.MAX_VALUE))
        assertEquals(Long.MAX_VALUE, runeSafeAddBytes(Long.MAX_VALUE - 10, 11))
        assertEquals(Long.MAX_VALUE, runeSafeAddBytes(Long.MAX_VALUE, 1))
        assertEquals(10L, runeSafeAddBytes(4, 6))
    }

    @Test
    fun idleSequenceByteSize_sumsFramesSafely() {
        val frames = List(6) { FakeImageBitmap(512, 512) }

        assertEquals(
            6L * 1_048_576L,
            runeIdleAnimationByteSize(RuneIdleAnimationState.Ready(frames)),
        )
        assertEquals(
            RUNE_MISSING_ENTRY_BYTES,
            runeIdleAnimationByteSize(RuneIdleAnimationState.Missing),
        )
        assertEquals(
            Long.MAX_VALUE,
            runeIdleAnimationByteSize(
                RuneIdleAnimationState.Ready(
                    listOf(
                        FakeImageBitmap(Int.MAX_VALUE, Int.MAX_VALUE),
                        FakeImageBitmap(1, 1),
                    ),
                ),
            ),
        )
    }

    @Test
    fun cacheHit_returnsSameResultWithoutDecodingAgain() {
        val store = RuneAssetCacheStore()
        val decodeCount = AtomicInteger(0)
        val image = FakeImageBitmap(1024, 1536)

        val first = store.loadAsset("rune/character/rune_body_idle") {
            decodeCount.incrementAndGet()
            RuneAssetState.Ready(image)
        }
        val second = store.loadAsset("rune/character/rune_body_idle") {
            error("Cache hit must not decode again")
        }

        assertSame(first, second)
        assertSame(image, (first as RuneAssetState.Ready).image)
        assertSame(first, store.getAsset("rune/character/rune_body_idle"))
        assertEquals(1, decodeCount.get())
        assertEquals(6_291_456L, store.currentBytes)
    }

    @Test
    fun negativeCaching_storesMissingWithNegligibleCost() {
        val store = RuneAssetCacheStore()
        val decodeCount = AtomicInteger(0)

        val first = store.loadAsset("missing") {
            decodeCount.incrementAndGet()
            RuneAssetState.Missing
        }
        val second = store.loadAsset("missing") {
            error("Cached Missing must not decode again")
        }

        assertSame(RuneAssetState.Missing, first)
        assertSame(RuneAssetState.Missing, second)
        assertSame(RuneAssetState.Missing, store.getAsset("missing"))
        assertEquals(1, decodeCount.get())
        assertEquals(RUNE_MISSING_ENTRY_BYTES, store.currentBytes)
    }

    @Test
    fun concurrentLoads_shareOneDecodedResult() {
        val store = RuneAssetCacheStore()
        val image = FakeImageBitmap(512, 512)
        val decodeCount = AtomicInteger(0)
        val ownerStarted = CountDownLatch(1)
        val releaseOwner = CountDownLatch(1)
        val waiterStarted = CountDownLatch(1)
        val results = Collections.synchronizedList(mutableListOf<RuneAssetState>())
        val errors = Collections.synchronizedList(mutableListOf<Throwable>())

        val decode: (String) -> RuneAssetState = {
            decodeCount.incrementAndGet()
            ownerStarted.countDown()
            assertTrue(releaseOwner.await(5, TimeUnit.SECONDS))
            RuneAssetState.Ready(image)
        }

        val owner = startThread(errors) {
            results += store.loadAsset("same", decode)
        }
        try {
            assertTrue(ownerStarted.await(5, TimeUnit.SECONDS))
            val waiter = startThread(errors) {
                waiterStarted.countDown()
                results += store.loadAsset("same", decode)
            }
            assertTrue(waiterStarted.await(5, TimeUnit.SECONDS))
            Thread.sleep(50)
            releaseOwner.countDown()
            waiter.join(5_000)
            owner.join(5_000)
            assertFalse(waiter.isAlive)
        } finally {
            releaseOwner.countDown()
            owner.join(5_000)
        }

        assertTrue("Concurrent errors: $errors", errors.isEmpty())
        assertEquals(1, decodeCount.get())
        assertEquals(2, results.size)
        assertSame(results[0], results[1])
        assertSame(image, (results[0] as RuneAssetState.Ready).image)
    }

    @Test
    fun concurrentIdleLoads_decodeEachFrameOnceAndShareResult() {
        val store = RuneAssetCacheStore()
        val frames = List(6) { FakeImageBitmap(512, 512) }
        val framesByPath = (0 until 6).associate { index ->
            RuneAssetPaths.idleFrame(index) to frames[index]
        }
        val decodeCount = AtomicInteger(0)
        val ownerStarted = CountDownLatch(1)
        val releaseOwner = CountDownLatch(1)
        val waiterStarted = CountDownLatch(1)
        val results = Collections.synchronizedList(
            mutableListOf<RuneIdleAnimationState>(),
        )
        val errors = Collections.synchronizedList(mutableListOf<Throwable>())

        val decode: (String) -> RuneAssetState = { path ->
            val count = decodeCount.incrementAndGet()
            if (count == 1) {
                ownerStarted.countDown()
                assertTrue(releaseOwner.await(5, TimeUnit.SECONDS))
            }
            RuneAssetState.Ready(framesByPath.getValue(path))
        }

        val owner = startThread(errors) {
            results += store.loadIdleAnimation(decode)
        }
        try {
            assertTrue(ownerStarted.await(5, TimeUnit.SECONDS))
            val waiter = startThread(errors) {
                waiterStarted.countDown()
                results += store.loadIdleAnimation(decode)
            }
            assertTrue(waiterStarted.await(5, TimeUnit.SECONDS))
            Thread.sleep(50)
            releaseOwner.countDown()
            waiter.join(5_000)
            owner.join(5_000)
            assertFalse(waiter.isAlive)
        } finally {
            releaseOwner.countDown()
            owner.join(5_000)
        }

        assertTrue("Concurrent errors: $errors", errors.isEmpty())
        assertEquals(6, decodeCount.get())
        assertEquals(2, results.size)
        assertSame(results[0], results[1])
        val ready = results[0] as RuneIdleAnimationState.Ready
        assertEquals(frames, ready.frames)
        assertEquals(6L * 1_048_576L, store.currentBytes)
    }

    @Test
    fun cacheOperations_areNotBlockedWhileAnotherKeyDecodes() {
        val store = RuneAssetCacheStore()
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val errors = Collections.synchronizedList(mutableListOf<Throwable>())
        val slowImage = FakeImageBitmap(512, 512)
        val fastImage = FakeImageBitmap(256, 256)

        val slowThread = startThread(errors) {
            store.loadAsset("slow") {
                started.countDown()
                assertTrue(release.await(5, TimeUnit.SECONDS))
                RuneAssetState.Ready(slowImage)
            }
        }
        try {
            assertTrue(started.await(5, TimeUnit.SECONDS))
            assertNull(store.getAsset("slow"))
            val fast = store.loadAsset("fast") { RuneAssetState.Ready(fastImage) }
            assertSame(fastImage, (fast as RuneAssetState.Ready).image)
            assertNotNull(store.getAsset("fast"))
        } finally {
            release.countDown()
            slowThread.join(5_000)
        }

        assertFalse(slowThread.isAlive)
        assertTrue("Concurrent errors: $errors", errors.isEmpty())
    }

    @Test
    fun decoderRuntimeException_skipsFailedExtensionAndTriesNext() {
        val attempted = mutableListOf<String>()

        val result = decodeFirstAvailable(listOf("png", "webp")) { extension ->
            attempted += extension
            if (extension == "png") {
                throw IllegalStateException("corrupt png")
            }
            "decoded webp"
        }

        assertEquals("decoded webp", result)
        assertEquals(listOf("png", "webp"), attempted)

        val fallbackAttempts = mutableListOf<String>()
        val fallback = decodeFirstAvailable(listOf("png", "webp")) { extension ->
            fallbackAttempts += extension
            if (extension == "png") null else "decoded webp"
        }
        assertEquals("decoded webp", fallback)
        assertEquals(listOf("png", "webp"), fallbackAttempts)

        val allFailed = decodeFirstAvailable<String>(listOf("png", "webp")) {
            throw RuntimeException("decode failure")
        }
        assertNull(allFailed)
    }

    @Test
    fun decoderOutOfMemoryError_isNotCaught() {
        var propagated = false
        try {
            decodeFirstAvailable<String>(listOf("png", "webp")) {
                throw OutOfMemoryError("test")
            }
        } catch (_: OutOfMemoryError) {
            propagated = true
        }

        assertTrue(propagated)
    }

    @Test
    fun validIdleSequence_isCachedOnlyAfterAllSixValidFrames() {
        val store = RuneAssetCacheStore()
        val frames = List(6) { FakeImageBitmap(512, 512) }
        val framesByPath = (0 until 6).associate { index ->
            RuneAssetPaths.idleFrame(index) to frames[index]
        }
        val decodeCount = AtomicInteger(0)

        val first = store.loadIdleAnimation { path ->
            decodeCount.incrementAndGet()
            RuneAssetState.Ready(framesByPath.getValue(path))
        }
        val second = store.loadIdleAnimation {
            error("Cached idle animation must not decode again")
        }

        assertTrue(first is RuneIdleAnimationState.Ready)
        assertEquals(frames, (first as RuneIdleAnimationState.Ready).frames)
        assertSame(first, second)
        assertSame(first, store.getIdleAnimation())
        assertEquals(6, decodeCount.get())
        assertEquals(6L * 1_048_576L, store.currentBytes)
    }

    @Test
    fun idleSequenceFailure_publishesMissingWithoutPartialFrameEntries() {
        val store = RuneAssetCacheStore()
        val frames = List(6) { FakeImageBitmap(512, 512) }
        val visitedPaths = mutableListOf<String>()
        val decodeCount = AtomicInteger(0)

        val result = store.loadIdleAnimation { path ->
            decodeCount.incrementAndGet()
            visitedPaths += path
            val index = idleIndexFor(path)
            if (index == 2) RuneAssetState.Missing else RuneAssetState.Ready(frames[index])
        }

        assertSame(RuneIdleAnimationState.Missing, result)
        assertSame(RuneIdleAnimationState.Missing, store.getIdleAnimation())
        assertEquals(3, decodeCount.get())
        assertEquals((0..2).map(RuneAssetPaths::idleFrame), visitedPaths)
        assertEquals(RUNE_MISSING_ENTRY_BYTES, store.currentBytes)
        for (index in 0..5) {
            assertNull(store.getAsset(RuneAssetPaths.idleFrame(index)))
        }

        val retry = store.loadIdleAnimation {
            error("Cached Missing idle animation must not decode again")
        }
        assertSame(RuneIdleAnimationState.Missing, retry)
        assertEquals(3, decodeCount.get())
    }

    @Test
    fun idleSequenceValidation_rejectsWrongSizedFrameWithoutPartialEntries() {
        val store = RuneAssetCacheStore()
        val visitedPaths = mutableListOf<String>()

        val result = store.loadIdleAnimation { path ->
            visitedPaths += path
            val index = idleIndexFor(path)
            if (index == 2) {
                RuneAssetState.Ready(FakeImageBitmap(512, 511))
            } else {
                RuneAssetState.Ready(FakeImageBitmap(512, 512))
            }
        }

        assertSame(RuneIdleAnimationState.Missing, result)
        assertSame(RuneIdleAnimationState.Missing, store.getIdleAnimation())
        assertEquals((0..2).map(RuneAssetPaths::idleFrame), visitedPaths)
        assertEquals(RUNE_MISSING_ENTRY_BYTES, store.currentBytes)
        for (index in 0..2) {
            assertNull(store.getAsset(RuneAssetPaths.idleFrame(index)))
        }
    }

    @Test
    fun lruEviction_dropsLeastRecentlyUsedAndKeepsByteAccounting() {
        val oneMiB = 1_048_576L
        val store = RuneAssetCacheStore(maxBytes = 2L * oneMiB)
        val images = mapOf(
            "a" to FakeImageBitmap(512, 512),
            "b" to FakeImageBitmap(512, 512),
            "c" to FakeImageBitmap(512, 512),
        )

        fun load(key: String): RuneAssetState = store.loadAsset(key) { path ->
            RuneAssetState.Ready(images.getValue(path))
        }

        load("a")
        load("b")
        assertEquals(2L * oneMiB, store.currentBytes)

        assertNotNull(store.getAsset("a"))
        load("c")

        assertNull(store.getAsset("b"))
        assertNotNull(store.getAsset("a"))
        assertNotNull(store.getAsset("c"))
        assertEquals(2L * oneMiB, store.currentBytes)
    }

    @Test
    fun oversizedAsset_isReturnedButNotCached() {
        val store = RuneAssetCacheStore(maxBytes = 1024L)
        val decodeCount = AtomicInteger(0)
        val image = FakeImageBitmap(512, 512)

        val first = store.loadAsset("large") {
            decodeCount.incrementAndGet()
            RuneAssetState.Ready(image)
        }
        val second = store.loadAsset("large") {
            decodeCount.incrementAndGet()
            RuneAssetState.Ready(image)
        }

        assertSame(image, (first as RuneAssetState.Ready).image)
        assertSame(image, (second as RuneAssetState.Ready).image)
        assertNull(store.getAsset("large"))
        assertEquals(0L, store.currentBytes)
        assertEquals(2, decodeCount.get())
    }

    private fun idleIndexFor(path: String): Int =
        path.substringAfterLast("idle_").toInt() - 1

    private fun startThread(
        errors: MutableList<Throwable>,
        block: () -> Unit,
    ): Thread = Thread {
        try {
            block()
        } catch (error: Throwable) {
            errors += error
        }
    }.also { it.start() }

    private class FakeImageBitmap(
        override val width: Int,
        override val height: Int,
    ) : ImageBitmap {
        override val colorSpace: ColorSpace
            get() = ColorSpaces.Srgb
        override val hasAlpha: Boolean = true
        override val config: ImageBitmapConfig
            get() = ImageBitmapConfig.Argb8888

        override fun readPixels(
            buffer: IntArray,
            startX: Int,
            startY: Int,
            width: Int,
            height: Int,
            bufferOffset: Int,
            stride: Int,
        ) = Unit

        override fun prepareToDraw() = Unit
    }
}
