package com.rune.companion.ui.character

import org.junit.Assert.assertEquals
import org.junit.Test

class RuneExpressionRenderingTest {
    @Test
    fun withoutBlinkImage_expressionNeverFadesDuringBlinkWindow() {
        for (blinkAmount in listOf(-1f, 0f, 0.25f, 0.5f, 0.75f, 1f, 2f)) {
            assertEquals(
                1f,
                expressionAlphaForBlink(blinkAmount = blinkAmount, hasBlinkImage = false),
                0f,
            )
        }
    }

    @Test
    fun withBlinkImage_expressionCrossfadesWithClampedBlinkAmount() {
        assertEquals(1f, expressionAlphaForBlink(0f, hasBlinkImage = true), 0f)
        assertEquals(0.5f, expressionAlphaForBlink(0.5f, hasBlinkImage = true), 0f)
        assertEquals(0f, expressionAlphaForBlink(1f, hasBlinkImage = true), 0f)
        assertEquals(1f, expressionAlphaForBlink(-0.5f, hasBlinkImage = true), 0f)
        assertEquals(0f, expressionAlphaForBlink(1.5f, hasBlinkImage = true), 0f)
    }
}
