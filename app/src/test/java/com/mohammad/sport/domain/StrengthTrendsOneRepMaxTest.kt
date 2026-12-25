package com.mohammad.sport.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * #241: عرض تقدير 1RM. الحساب نفسه متغطي في StrengthTrendsTest؛ اللي هنا هو الترتيب
 * والصياغة اللي الشاشة بتستخدمهم، عشان الرقم اللي المستخدم بيشوفه يبقى متستّد عليه.
 */
class StrengthTrendsOneRepMaxTest {

    @Test
    fun oneRmLineUsesWesternDigitsAndArabicLabels() {
        val summary = OneRmSummary(
            exerciseName = "بنش",
            bestKg = 116.666,
            latestKg = 120.0,
            direction = TrendDirection.UP
        )
        val line = StrengthTrends.oneRmLine(summary)
        assertTrue("السطر لازم يحمل اسم التمرين: $line", line.contains("بنش"))
        assertTrue("أعلى تقدير بعدد عشري واحد: $line", line.contains("116.7"))
        assertTrue("آخر جلسة بالوزن الصحيح: $line", line.contains("120"))
        assertTrue("الوحدة عربية: $line", line.contains("كجم"))
        assertTrue("الاتجاه بالعربي: $line", line.contains("تحسن"))
        assertFalse("مفيش أرقام عربي-هندي: $line", Regex("[٠-٩]").containsMatchIn(line))
    }

    @Test
    fun oneRmBestIsTheHighestNotTheLast() {
        val sets = listOf(
            GymSetPoint("بنش", 5, 80.0, 0L),
            GymSetPoint("بنش", 3, 100.0, 0L),
            // آخر مجموعة وأضعفها: التقدير لازم ياخد الأعلى مش الأخيرة.
            GymSetPoint("بنش", 8, 60.0, 0L)
        )
        val summary = StrengthTrends.oneRmSummaries(StrengthTrends.analyze(sets)).single()
        assertEquals("بنش", summary.exerciseName)
        assertEquals("100 × (1 + 3/30) = 110", 110.0, summary.bestKg!!, 0.001)
    }

    @Test
    fun noEstimateForBodyweightOrLongSets() {
        val sets = listOf(
            GymSetPoint("عقلة", 8, 0.0, 0L),
            GymSetPoint("سكوات", 20, 50.0, 0L),
            // الوحيد اللي ليه تقدير: القايمة لازم تطلع فيه هو بس، مش فاضية.
            GymSetPoint("بنش", 5, 100.0, 0L)
        )
        assertEquals(
            "مفيش تقدير لوزن الجسم ولا لأكتر من 12 عدة، واللي ليه تقدير بيفضل",
            listOf("بنش"),
            StrengthTrends.oneRmSummaries(StrengthTrends.analyze(sets)).map { it.exerciseName }
        )
    }

    @Test
    fun directionLabelsAreArabic() {
        assertEquals("في تحسن", StrengthTrends.directionLabel(TrendDirection.UP))
        assertEquals("ثابت", StrengthTrends.directionLabel(TrendDirection.FLAT))
        assertEquals("في نزول", StrengthTrends.directionLabel(TrendDirection.DOWN))
        assertEquals("محتاج بيانات أكتر", StrengthTrends.directionLabel(TrendDirection.NOT_ENOUGH_DATA))
    }

    @Test
    fun summariesAreSortedByBestEstimate() {
        val sets = listOf(
            GymSetPoint("سكوات", 5, 60.0, 0L),
            GymSetPoint("بنش", 5, 100.0, 0L),
            GymSetPoint("ديدليفت", 5, 80.0, 0L)
        )
        assertEquals(
            listOf("بنش", "ديدليفت", "سكوات"),
            StrengthTrends.oneRmSummaries(StrengthTrends.analyze(sets)).map { it.exerciseName }
        )
    }
}
