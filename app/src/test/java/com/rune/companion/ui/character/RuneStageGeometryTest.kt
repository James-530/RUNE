package com.rune.companion.ui.character

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuneStageGeometryTest {
    @Test
    fun stageSizedCanvas_mapsOneToOne() {
        val fit = RuneStageGeometry.fit(768f, 900f)

        assertNotNull(fit)
        assertEquals(1f, fit?.scale)
        assertEquals(0f, fit?.originX)
        assertEquals(0f, fit?.originY)

        val point = RuneStageGeometry.toStagePoint(768f, 900f, 100f, 200f)
        assertNotNull(point)
        assertEquals(100f, point?.x)
        assertEquals(200f, point?.y)
    }

    @Test
    fun wideCanvas_centersStageHorizontally() {
        val fit = RuneStageGeometry.fit(1536f, 900f)

        assertNotNull(fit)
        assertEquals(1f, fit?.scale)
        assertEquals(384f, fit?.originX)
        assertEquals(0f, fit?.originY)

        val point = RuneStageGeometry.toStagePoint(1536f, 900f, 484f, 200f)
        assertEquals(100f, point?.x)
        assertEquals(200f, point?.y)
        assertTrue(RuneStageGeometry.hitsBody(1536f, 900f, 768f, 400f))
        assertFalse(RuneStageGeometry.hitsBody(1536f, 900f, 100f, 400f))
    }

    @Test
    fun tallCanvas_centersStageVertically() {
        val fit = RuneStageGeometry.fit(768f, 1800f)

        assertNotNull(fit)
        assertEquals(1f, fit?.scale)
        assertEquals(0f, fit?.originX)
        assertEquals(450f, fit?.originY)

        val point = RuneStageGeometry.toStagePoint(768f, 1800f, 100f, 550f)
        assertEquals(100f, point?.x)
        assertEquals(100f, point?.y)
        assertTrue(RuneStageGeometry.hitsBody(768f, 1800f, 384f, 858f))
        assertFalse(RuneStageGeometry.hitsBody(768f, 1800f, 384f, 100f))
    }

    @Test
    fun scaledCanvas_usesUniformScale() {
        val fit = RuneStageGeometry.fit(384f, 450f)

        assertNotNull(fit)
        assertEquals(0.5f, fit?.scale)
        assertEquals(0f, fit?.originX)
        assertEquals(0f, fit?.originY)

        val point = RuneStageGeometry.toStagePoint(384f, 450f, 50f, 100f)
        assertEquals(100f, point?.x)
        assertEquals(200f, point?.y)
        assertTrue(RuneStageGeometry.hitsBody(384f, 450f, 192f, 204f))
    }

    @Test
    fun bodyHitTest_includesInteriorBoundariesAndBobRange() {
        assertTrue(RuneStageGeometry.containsBody(RuneStagePoint(384f, 408f)))
        assertTrue(RuneStageGeometry.containsBody(RuneStagePoint(128f, 408f)))
        assertTrue(RuneStageGeometry.containsBody(RuneStagePoint(640f, 408f)))
        assertTrue(RuneStageGeometry.containsBody(RuneStagePoint(384f, 14f)))
        assertTrue(RuneStageGeometry.containsBody(RuneStagePoint(384f, 802f)))

        assertFalse(RuneStageGeometry.containsBody(RuneStagePoint(127.9f, 408f)))
        assertFalse(RuneStageGeometry.containsBody(RuneStagePoint(640.1f, 408f)))
        assertFalse(RuneStageGeometry.containsBody(RuneStagePoint(384f, 13.9f)))
        assertFalse(RuneStageGeometry.containsBody(RuneStagePoint(384f, 802.1f)))

        assertTrue(RuneStageGeometry.hitsBody(768f, 900f, 384f, 408f))
        assertTrue(RuneStageGeometry.hitsBody(768f, 900f, 384f, 14f))
        assertFalse(RuneStageGeometry.hitsBody(768f, 900f, 384f, 13.9f))
    }

    @Test
    fun marginLetterboxAndOutsidePoints_areRejected() {
        assertFalse(RuneStageGeometry.hitsBody(768f, 900f, 10f, 400f))
        assertFalse(RuneStageGeometry.hitsBody(768f, 900f, 384f, 10f))
        assertFalse(RuneStageGeometry.hitsBody(768f, 900f, 384f, 850f))
        assertFalse(RuneStageGeometry.hitsBody(768f, 900f, 700f, 400f))
        assertFalse(RuneStageGeometry.hitsBody(768f, 900f, -20f, 400f))
        assertFalse(RuneStageGeometry.hitsBody(1536f, 900f, 383f, 400f))
        assertFalse(RuneStageGeometry.hitsBody(768f, 1800f, 384f, 449f))
    }

    @Test
    fun invalidCanvasSizes_areRejectedSafely() {
        assertNull(RuneStageGeometry.fit(0f, 900f))
        assertNull(RuneStageGeometry.fit(768f, 0f))
        assertNull(RuneStageGeometry.fit(-1f, 900f))
        assertNull(RuneStageGeometry.fit(768f, -1f))
        assertNull(RuneStageGeometry.fit(Float.NaN, 900f))
        assertNull(RuneStageGeometry.fit(Float.POSITIVE_INFINITY, 900f))
        assertNull(RuneStageGeometry.fit(768f, Float.NaN))
        assertNull(RuneStageGeometry.toStagePoint(0f, 900f, 100f, 100f))
        assertNull(RuneStageGeometry.toStagePoint(768f, 900f, Float.NaN, 100f))
        assertFalse(RuneStageGeometry.hitsBody(0f, 0f, 100f, 100f))
        assertFalse(RuneStageGeometry.hitsBody(768f, 900f, Float.NaN, 400f))
    }
}
