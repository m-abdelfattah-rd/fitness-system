package com.mohammad.sport.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/** WCAG 2.x contrast gate for text-on-accent tokens (audit T1). */
class ContrastTest {
    private fun luminance(c: Color): Double {
        fun lin(v: Float): Double {
            val s = v.toDouble()
            return if (s <= 0.04045) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * lin(c.red) + 0.7152 * lin(c.green) + 0.0722 * lin(c.blue)
    }

    private fun ratio(fg: Color, bg: Color): Double {
        val (hi, lo) = listOf(luminance(fg), luminance(bg)).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test fun primaryButtonLabelMeetsWcagAa() {
        val r = ratio(SportDarkScheme.onPrimary, SportDarkScheme.primary)
        assertTrue("onPrimary/primary contrast $r < 4.5", r >= 4.5)
    }

    @Test fun pillTextMeetsWcagAa() {
        val r = ratio(SportDarkExtended.pillText, SportDarkExtended.pillBackground)
        assertTrue("pillText/pillBackground contrast $r < 4.5", r >= 4.5)
    }

    @Test fun lightPrimaryLabelMeetsWcagAa() {
        val r = ratio(SportLightScheme.onPrimary, SportLightScheme.primary)
        assertTrue("light onPrimary/primary contrast $r < 4.5", r >= 4.5)
    }
}
