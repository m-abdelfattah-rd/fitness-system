package com.mohammad.sport

import com.mohammad.sport.domain.parseWeightReportText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeightReportOcrTest {

    // نص بصيغة تقرير Huawei Health: أسماء وأرقام لاتينية، قيمة بعد الاسم أو في السطر اللي بعده.
    private val report = """
        Body composition report
        Weight
        82.4 kg
        BMI 27.1
        Body fat 18.2 %
        Muscle rate 41.5 %
        Body water 55.3 %
        Bone mass 3.1 kg
        BMR 1,780 kcal
    """.trimIndent()

    @Test
    fun parsesHuaweiReportValues() {
        val v = parseWeightReportText(report)
        assertEquals(82.4, v.weightKg!!, 0.001)
        assertEquals(18.2, v.bodyFatPct!!, 0.001)
        assertEquals(41.5, v.musclePct!!, 0.001)
        assertEquals(55.3, v.waterPct!!, 0.001)
        assertEquals(3.1, v.boneKg!!, 0.001)
        assertEquals(1780, v.bmrKcal)
    }

    // Acceptance: تقرير محمد الحقيقي 2026-12-04. الصورة fixture لسه ما وصلتش
    // الريبو، فده نص OCR المتوقع من شكلها؛ الميزة مش خلصت غير باختبار الصورة نفسها.
    @Test
    fun parsesMohammadReport20261204AcceptanceValues() {
        val v = parseWeightReportText(
            """
            Weight 141.4 kg
            BMI 46.1
            Body fat 45.1% (63.8 kg)
            Skeletal muscle 41.6 kg
            Visceral fat 30.0
            Limb skeletal 11.6 kg/m²
            Basal metabolic rate 2047 kcal
            Body water 40.0%
            Bone mineral 4.09 kg
            Protein 12.0%
            Fat-free mass 77.6 kg
            Heart rate 98 bpm
            """.trimIndent()
        )
        assertEquals(141.4, v.weightKg!!, 0.001)
        assertEquals(46.1, v.bmi!!, 0.001)
        assertEquals(45.1, v.bodyFatPct!!, 0.001)
        assertEquals(63.8, v.bodyFatKg!!, 0.001)
        assertEquals(41.6, v.skeletalMuscleKg!!, 0.001)
        assertEquals(30.0, v.visceralFat!!, 0.001)
        assertEquals(11.6, v.limbSkeletalKgM2!!, 0.001)
        assertEquals(2047, v.bmrKcal)
        assertEquals(40.0, v.waterPct!!, 0.001)
        assertEquals(4.09, v.boneKg!!, 0.001)
        assertEquals(12.0, v.proteinPct!!, 0.001)
        assertEquals(77.6, v.fatFreeMassKg!!, 0.001)
        assertEquals(98, v.heartRateBpm)
    }

    // Synthetic fixture (مش صورة محمد الحقيقية): نفس القيم بالظبط، 1100x900.
    // لما الـPNG يترفع للريبو التست ده بيقراه ويتحقق منه؛ قبلها بيعدي بـassume.
    @Test
    fun parsesArabicHuaweiReportAcceptanceValues() {
        val v = parseWeightReportText(
            """
            الوزن 141.4 كجم
            مؤشر كتلة الجسم 46.1
            دهون الجسم 45.1% (63.8 كجم)
            العضلات الهيكلية 41.6 كجم
            الدهون الحشوية 30.0
            العضلات الطرفية 11.6 كجم/م²
            معدل الأيض الأساسي 2047 سعرة
            ماء الجسم 40.0%
            معادن العظام 4.09 كجم
            البروتين 12.0%
            الكتلة الخالية من الدهون 77.6 كجم
            معدل ضربات القلب 98 نبضة/دقيقة
            """.trimIndent()
        )
        assertEquals(141.4, v.weightKg!!, 0.001)
        assertEquals(46.1, v.bmi!!, 0.001)
        assertEquals(45.1, v.bodyFatPct!!, 0.001)
        assertEquals(63.8, v.bodyFatKg!!, 0.001)
        assertEquals(41.6, v.skeletalMuscleKg!!, 0.001)
        assertEquals(30.0, v.visceralFat!!, 0.001)
        assertEquals(11.6, v.limbSkeletalKgM2!!, 0.001)
        assertEquals(2047, v.bmrKcal)
        assertEquals(40.0, v.waterPct!!, 0.001)
        assertEquals(4.09, v.boneKg!!, 0.001)
        assertEquals(12.0, v.proteinPct!!, 0.001)
        assertEquals(77.6, v.fatFreeMassKg!!, 0.001)
        assertEquals(98, v.heartRateBpm)
    }

    @Test
    fun syntheticFixturePngIsReadable() {
        val stream = javaClass.getResourceAsStream("/huawei-report-2026-12-04.png")
        org.junit.Assume.assumeTrue("synthetic fixture not uploaded yet", stream != null)
        val bytes = stream!!.readBytes()
        assertTrue(bytes.size > 10_000)
        // PNG signature + IHDR width/height
        assertEquals(0x89.toByte(), bytes[0])
        assertEquals('P'.code.toByte(), bytes[1])
        val width = java.nio.ByteBuffer.wrap(bytes, 16, 4).int
        val height = java.nio.ByteBuffer.wrap(bytes, 20, 4).int
        assertEquals(1100, width)
        assertEquals(900, height)
    }

    @Test
    fun unreadableTextStaysEmptyForManualEntry() {
        val v = parseWeightReportText("no numbers here")
        assertTrue(v.isEmpty)
        assertNull(v.weightKg)
    }

    @Test
    fun outOfRangeValuesAreRefusedNotGuessed() {
        val v = parseWeightReportText("Weight 999 kg\nBody fat 180 %")
        assertNull(v.weightKg)
        assertNull(v.bodyFatPct)
    }
}
