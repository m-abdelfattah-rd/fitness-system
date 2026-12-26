package com.mohammad.sport.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** #208: قراءة صفوف التعديل الجماعي — الخطأ بيرجع بمعرّف الصف واسمه. */
class BulkFoodRowValidationTest {

    @Test
    fun invalidBulkRowErrorCarriesTheFoodNameAndBlocksTheRest() {
        val (edits, errors) = readBulkFoodRows(
            listOf(
                BulkFoodRowText("fdc:1", "صنف سليم", "180", "12", "18", "4"),
                BulkFoodRowText("manual:1", "صنف غلط", "0", "6", "9", "2")
            )
        )
        assertEquals(1, edits.size)
        assertEquals(setOf("manual:1"), errors.keys)
        assertTrue(errors.getValue("manual:1").contains("صنف غلط"))
    }
}
