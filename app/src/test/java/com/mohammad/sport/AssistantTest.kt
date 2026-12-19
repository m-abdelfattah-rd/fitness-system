package com.mohammad.sport

import com.mohammad.sport.domain.*
import org.junit.Assert.*
import org.junit.Test

class AssistantTest {
    private val s = AssistantSnapshot(consumedKcal = 1500, targetKcal = 2200,
        proteinG = 90, carbsG = 180, fatG = 50, targetProteinG = 160,
        waterMl = 1200, waterGoalMl = 2800,
        weightHistoryKg = listOf(92.0, 91.0, 90.5),
        lastWorkoutLabel = "صدر وتراي", lastWorkoutDaysAgo = 1)

    @Test fun caloriesLeft() {
        val (k, a) = Assistant.answer(AssistantTopic.CALORIES, s)
        assertEquals("assistant_calories_left", k); assertEquals("700", a[2])
    }
    @Test fun caloriesLeftCountsBurned() {
        val (k, a) = Assistant.answer(AssistantTopic.CALORIES, s.copy(burnedKcal = 300))
        assertEquals("assistant_calories_left", k); assertEquals("1000", a[2]); assertEquals("300", a[3])
    }
    @Test fun burnedKeepsTheIncompleteFlagLast() {
        val (_, a) = Assistant.answer(AssistantTopic.CALORIES, s.copy(burnedKcal = 300, totalIncomplete = true))
        assertEquals("1", a.last()); assertEquals("300", a[3])
    }
    @Test fun noBurnKeepsTheOldAnswer() {
        val (_, a) = Assistant.answer(AssistantTopic.CALORIES, s)
        assertEquals("700", a[2]); assertEquals("0", a[3])
    }
    @Test fun noDataNeverInvented() {
        assertEquals("assistant_no_food",
            Assistant.answer(AssistantTopic.CALORIES, AssistantSnapshot()).first)
        assertEquals("assistant_no_weight",
            Assistant.answer(AssistantTopic.WEIGHT, AssistantSnapshot()).first)
    }
    @Test fun weightTrendDown() {
        val (k, a) = Assistant.answer(AssistantTopic.WEIGHT, s)
        assertEquals("assistant_weight_down", k); assertEquals("1.5", a[1])
    }
    @Test fun arabicTopicMatching() {
        assertEquals(AssistantTopic.WATER, Assistant.topicOf("شربت ميه قد إيه؟"))
        assertEquals(AssistantTopic.UNKNOWN, Assistant.topicOf("الطقس عامل إيه"))
    }
    @Test fun modelAbsentOrNumericDegradesToRules() {
        assertEquals("base", Assistant.withOptionalModel("base", null, "x"))
        assertEquals("base", Assistant.withOptionalModel("base", { "كل 500 سعر" }, "x"))
        assertEquals("base\nأحسنت", Assistant.withOptionalModel("base", { "أحسنت" }, "x"))
        assertEquals("base", Assistant.withOptionalModel("base",
            { throw RuntimeException("offline") }, "x"))
    }
}
