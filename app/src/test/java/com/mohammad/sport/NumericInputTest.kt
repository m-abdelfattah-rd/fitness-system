package com.mohammad.sport

import com.mohammad.sport.ui.OnboardingState
import com.mohammad.sport.ui.WeightInputValidation
import com.mohammad.sport.ui.validateOnboardingInput
import com.mohammad.sport.ui.validateWeightInput
import com.mohammad.sport.domain.parseLocalizedDecimal
import com.mohammad.sport.domain.parseLocalizedInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NumericInputTest {
    @Test
    fun parsesArabicIndicDigitsAndBothGroupingAndDecimalMarks() {
        assertEquals(92.4, parseLocalizedDecimal("٩٢٫٤")!!, 0.0)
        assertEquals(1234.5, parseLocalizedDecimal("١٬٢٣٤٫٥")!!, 0.0)
        assertEquals(1234.0, parseLocalizedDecimal("١٬٢٣٤")!!, 0.0)
        assertEquals(1234.5, parseLocalizedDecimal("1,234.5")!!, 0.0)
        assertEquals(1.5, parseLocalizedDecimal("1,5")!!, 0.0)
        assertEquals(12.34, parseLocalizedDecimal("12,34")!!, 0.0)
        assertEquals(1234.0, parseLocalizedDecimal("1,234")!!, 0.0)
        assertEquals(0.5, parseLocalizedDecimal("٫٥")!!, 0.0)
        assertEquals(1234, parseLocalizedInteger("١٬٢٣٤"))
        assertEquals(1234, parseLocalizedInteger("1,234"))
    }

    @Test
    fun rejectsMalformedGroupsAndFractionalIntegers() {
        assertNull(parseLocalizedDecimal("1,23.5"))
        assertNull(parseLocalizedDecimal("1.2.3"))
        assertNull(parseLocalizedDecimal("1،234"))
        assertNull(parseLocalizedDecimal("١٫٢٣٤,٥"))
        assertNull(parseLocalizedInteger("١٢٫٣"))
    }

    @Test
    fun onboardingRequiresEveryProfileChoiceAndValidNumbers() {
        val missing = validateOnboardingInput(OnboardingState(), currentYear = 2026)
        assertNull(missing.profile)
        assertTrue(missing.errors.birthYear != null)
        assertTrue(missing.errors.heightCm != null)
        assertTrue(missing.errors.selections != null)

        val valid = validateOnboardingInput(
            OnboardingState("FEMALE", "١٩٩٠", "١٦٥٫٥", "ACTIVE", "MAINTAIN"),
            currentYear = 2026
        )
        assertEquals(1990, valid.profile?.birthYear)
        assertEquals(165.5, valid.profile?.heightCm ?: 0.0, 0.0)
    }

    @Test
    fun invalidOptionalMeasurementIsReportedInsteadOfDropped() {
        val result = validateWeightInput("٩٢٫٤", "١٠١", "", "", "", "")
        assertTrue(result is WeightInputValidation.Invalid)
        assertTrue((result as WeightInputValidation.Invalid).message.contains("الدهون"))
    }

    @Test
    fun weightEntryAcceptsArabicNumbersButRejectsUnparsedOptionalValues() {
        val valid = validateWeightInput("٩٢٫٤", "٣١٫٢", "٢٨٫٤", "٤٧٫٥", "٣٫١", "١٬٨٢٠")
        assertTrue(valid is WeightInputValidation.Valid)
        assertEquals(92.4, (valid as WeightInputValidation.Valid).values.weightKg, 0.0)
        assertEquals(1820, valid.values.bmrKcal)

        val invalid = validateWeightInput("٩٢٫٤", "غير معروف", "", "", "", "")
        assertTrue(invalid is WeightInputValidation.Invalid)
    }
}
