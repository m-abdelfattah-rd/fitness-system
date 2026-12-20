package com.mohammad.sport

import com.mohammad.sport.domain.HuaweiDraft
import com.mohammad.sport.domain.parseHuaweiCsv
import com.mohammad.sport.domain.parseHuaweiJson
import com.mohammad.sport.domain.readHuaweiZip
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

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

    @Test
    fun jsonMapsDocumentedFieldsAndKeepsArabicNumbers() {
        val json = """
            {"health": [
              {"startTime": "2026-12-18 07:00", "stepCount": "٨٤٣٢", "sleepDuration": 420,
               "restingHeartRate": 58, "weight": "٨٢٫٥"},
              {"startTime": 1766102400000, "steps": 1200}
            ]}
        """.trimIndent()
        val (drafts, errors) = parseHuaweiJson(json, "export.json")
        assertTrue(errors.toString(), errors.isEmpty())
        assertEquals(2, drafts.size)
        val first = drafts.first { it.dateIso == "2026-12-18" }
        assertEquals(8432, first.steps)
        assertEquals(420, first.sleepMinutes)
        assertEquals(58, first.restingHeartRate)
        assertEquals(82.5, first.weightKg!!, 0.001)
    }

    @Test
    fun jsonReportsRowsItCannotUseInsteadOfGuessing() {
        val (drafts, errors) = parseHuaweiJson("""{"rows": [{"startTime": "2026-12-18", "weight": 999}]}""", "x.json")
        assertTrue(drafts.isEmpty())
        assertEquals(1, errors.size)
        val (none, emptyErrors) = parseHuaweiJson("""{"rows": [{"other": 1}]}""", "y.json")
        assertTrue(none.isEmpty())
        assertEquals(1, emptyErrors.size)
    }

    @Test
    fun zipEntriesAreReadAndAnUnreadableArchiveIsReported() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("health/steps.json"))
            zip.write("""[{"date": "2026-12-19", "steps": 5432}]""".toByteArray())
            zip.closeEntry()
        }
        val (documents, zipErrors) = readHuaweiZip(out.toByteArray())
        assertTrue(zipErrors.toString(), zipErrors.isEmpty())
        assertEquals(1, documents.size)
        val (drafts, _) = parseHuaweiJson(documents.single(), "health/steps.json")
        assertEquals(5432, drafts.single().steps)

        val (nothing, problems) = readHuaweiZip(byteArrayOf(1, 2, 3, 4))
        assertTrue(nothing.isEmpty())
        assertEquals(1, problems.size)
    }
}
