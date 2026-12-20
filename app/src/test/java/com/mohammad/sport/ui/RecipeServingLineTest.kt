package com.mohammad.sport.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * سطر الحصة في قايمة الوصفات: أرقام غربية زي كل شاشات التطبيق.
 * كان بيطبع أرقام مشرقية هنا وبس، فحصة واحدة كانت بتتقري بشكلين.
 */
class RecipeServingLineTest {

    @Test
    fun theServingLinePrintsWesternDigits() {
        val line = servingLine(150.0, 20.0)
        assertEquals("الحصة: 150 سعرة · 20 جم بروتين", line)
        assertFalse("مفيش أرقام مشرقية في السطر", line.any { it in '٠'..'٩' })
    }

    @Test
    fun aMissingServingSaysUnavailableInsteadOfZero() {
        assertEquals("الحصة: غير متاح سعرة · غير متاح جم بروتين", servingLine(null, null))
    }
}
