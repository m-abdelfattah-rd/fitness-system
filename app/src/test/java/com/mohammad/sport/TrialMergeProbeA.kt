package com.mohammad.sport

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * #274: مجسّ مؤقت لإثبات إن بوابة نتيجة الدمج بتمسك تعارض دلالي.
 * الكائن ده موجود هنا بس؛ فرع الشريحة #274 بيعرّف نفس الاسم في ملف تاني، وكل فرع لوحده بيترجم،
 * وبعد الدمج بيتعارضوا. الملف ده بيتشال بعد الإثبات.
 */
object TrialMergeProbe {
    fun value(): Int = 1
}

class TrialMergeProbeATest {
    @Test
    fun probeValueIsOne() {
        assertEquals(1, TrialMergeProbe.value())
    }
}
