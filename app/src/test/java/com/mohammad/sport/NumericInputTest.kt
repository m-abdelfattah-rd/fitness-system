package com.mohammad.sport

import com.mohammad.sport.domain.parseLocalizedDecimal
import com.mohammad.sport.domain.parseLocalizedInteger
import com.mohammad.sport.ui.WeightInputValidation
import com.mohammad.sport.ui.toDoubleOrNullAr
import com.mohammad.sport.ui.toIntOrNullAr
import com.mohammad.sport.ui.validateWeightInput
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
        assertNull(parseLocalizedDecimal("١٫٢٣٤,٥"))
        assertNull(parseLocalizedInteger("١٢٫٣"))
    }

    @Test
    fun screenEntryPointUsesTheSameRulesAsTheParser() {
        // اللي الشاشات بتستعمله: الأرقام العربية والفاصلة الألفية والفاصلة العشرية كلها مسار واحد.
        assertEquals(1234.0, "١٬٢٣٤".toDoubleOrNullAr()!!, 0.0)
        assertEquals(1.5, "1,5".toDoubleOrNullAr()!!, 0.0)
        assertEquals(1234, "١٬٢٣٤".toIntOrNullAr())
        assertNull("غير معروف".toDoubleOrNullAr())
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

    @Test
    fun invalidOptionalMeasurementIsReportedInsteadOfDropped() {
        val result = validateWeightInput("٩٢٫٤", "١٠١", "", "", "", "")
        assertTrue(result is WeightInputValidation.Invalid)
        assertTrue((result as WeightInputValidation.Invalid).message.contains("الدهون"))
    }
}
