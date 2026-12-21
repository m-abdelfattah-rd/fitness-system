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
