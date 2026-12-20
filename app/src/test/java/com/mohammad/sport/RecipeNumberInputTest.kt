package com.mohammad.sport

import com.mohammad.sport.domain.parseLocalizedDecimal
import com.mohammad.sport.ui.parseRecipeDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecipeNumberInputTest {
    @Test
    fun parsesArabicDigitsAndSeparators() {
        assertEquals(1234.5, requireNotNull(parseRecipeDecimal("١٬٢٣٤٫٥")), 0.0)
        assertEquals(1234.5, requireNotNull(parseRecipeDecimal("1,234.5")), 0.0)
        assertEquals(1.5, requireNotNull(parseRecipeDecimal("1,5")), 0.0)
    }

    @Test
    fun rejectsMalformedGroupingAndRepeatedDecimals() {
        assertNull(parseRecipeDecimal("12,34.5"))
        assertNull(parseRecipeDecimal("1.2٫3"))
        assertNull(parseRecipeDecimal("غير معروف"))
    }

    @Test
    fun recipeEntryIsTheSamePathAsEveryOtherNumberInTheApp() {
        assertEquals(parseLocalizedDecimal("٩٢٫٤"), parseRecipeDecimal("٩٢٫٤"))
    }
}
