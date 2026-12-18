package com.mohammad.sport

import com.mohammad.sport.domain.HuaweiDraft
import com.mohammad.sport.domain.parseHuaweiCsv
import org.junit.Assert.*
import org.junit.Test

class HuaweiImportTest {
    @Test fun csvParsesArabicAndLatinNumbers() {
        val (drafts, errors) = parseHuaweiCsv(
            "date,weight_kg,steps,sleep_min,resting_hr\n2026-12-18,٨٢٫٥,\"1,234\",420,58", "export.csv")
        assertTrue(errors.toString(), errors.isEmpty())
        assertEquals(82.5, drafts.single().weightKg!!, 0.001)
        assertEquals(1234, drafts.single().steps)
        assertFalse(drafts.single().confirmed)
    }
    @Test fun badRowsReportedNotGuessed() {
        val (drafts, errors) = parseHuaweiCsv("date,weight_kg\n2026-12-18,999\nbad,80", "x.csv")
        assertTrue(drafts.isEmpty()); assertEquals(2, errors.size)
    }
    @Test fun saveRequiresExplicitConfirm() {
        val d = HuaweiDraft("2026-12-18", weightKg = 82.5, sourceName = "صورة")
        assertFalse(d.confirmed)
        assertTrue(d.confirm()!!.confirmed)
        assertNull(HuaweiDraft("2026-12-18", sourceName = "x").confirm())
    }
}
