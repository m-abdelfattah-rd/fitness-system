package com.mohammad.sport

import com.mohammad.sport.domain.Nutrition
import com.mohammad.sport.ui.screens.COACH_MIN_LOGGED_DAYS
import com.mohammad.sport.ui.screens.weeklyCoachMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اقتراح الأسبوع على شاشة الأهداف: النص لازم يتبع نفس حواجز محرك التغذية
 * (10 أيام مسجلة + ميل وزن)، ويقول الحقيقة لما البيانات مش كفاية، وأرقامه غربية.
 */
class WeeklyCoachTest {

    @Test
    fun beforeTenLoggedDaysItSaysSoInsteadOfShowingZero() {
        val msg = weeklyCoachMessage(adjustmentKcal = 0, trendKgPerWeek = -0.4, loggedDays = 3)
        assertTrue(msg.contains(COACH_MIN_LOGGED_DAYS.toString()))
        assertTrue(msg.contains("3"))
        assertFalse("مش المفروض يدّعي اقتراح", msg.contains("بنقترح"))
    }

    @Test
    fun withoutAWeightTrendItSaysSoEvenWithPlentyOfDays() {
        val msg = weeklyCoachMessage(adjustmentKcal = 0, trendKgPerWeek = null, loggedDays = 40)
        assertTrue(msg.contains(COACH_MIN_LOGGED_DAYS.toString()))
        assertFalse(msg.contains("بنقترح"))
    }

    @Test
    fun losingWeightAsksToEatMore() {
        // ميل -0.9 كجم/أسبوع ⇒ المحرك بيقترح زيادة (surplus سلبي ⇒ -(-) موجب).
        val adjustment = Nutrition.weeklyAdjustmentKcal(-0.9, 30)
        assertTrue(adjustment > 0)
        val msg = weeklyCoachMessage(adjustment, -0.9, 30)
        assertTrue(msg.contains("بنقترح نزود"))
        assertTrue(msg.contains(adjustment.toString()))
        assertTrue(msg.contains("0.9"))
    }

    @Test
    fun gainingWeightAsksToEatLess() {
        val adjustment = Nutrition.weeklyAdjustmentKcal(1.5, 30)
        assertTrue(adjustment < 0)
        val msg = weeklyCoachMessage(adjustment, 1.5, 30)
        assertTrue(msg.contains("بنقترح نقلل"))
        assertTrue(msg.contains((-adjustment).toString()))
        assertTrue(msg.contains("1.5"))
    }

    @Test
    fun aFlatTrendGetsNoAdjustmentSentence() {
        val msg = weeklyCoachMessage(0, 0.0, 30)
        assertTrue(msg.contains("ثابت"))
        assertFalse(msg.contains("بنقترح"))
    }

    @Test
    fun everyMessageUsesWesternDigitsOnly() {
        val messages = listOf(
            weeklyCoachMessage(0, -0.4, 3),
            weeklyCoachMessage(0, null, 40),
            weeklyCoachMessage(Nutrition.weeklyAdjustmentKcal(-0.9, 30), -0.9, 30),
            weeklyCoachMessage(Nutrition.weeklyAdjustmentKcal(1.5, 30), 1.5, 30),
            weeklyCoachMessage(0, 0.0, 30)
        )
        for (m in messages) {
            val arabicIndic = m.any { it in '\u0660'..'\u0669' || it in '\u06F0'..'\u06F9' }
            assertFalse("نص فيه أرقام عربية-هندية: $m", arabicIndic)
        }
    }

    @Test
    fun theGuardrailMatchesTheEngine() {
        // تسعة أيام ⇒ صفر، عشرة أيام + ميل ⇒ اقتراح. النص بيعتمد على نفس الرقم.
        assertEquals(0, Nutrition.weeklyAdjustmentKcal(-1.0, COACH_MIN_LOGGED_DAYS - 1))
        assertTrue(Nutrition.weeklyAdjustmentKcal(-1.0, COACH_MIN_LOGGED_DAYS) > 0)
    }
}
