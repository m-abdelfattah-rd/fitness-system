package com.mohammad.sport

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * #274: النص التاني من المجسّ. الملف ده لوحده بيترجم (التعريف الوحيد لـTrialMergeProbe في الفرع)،
 * لكن بعد الدمج مع main بيبقى فيه تعريفين لنفس الاسم في نفس الـpackage → نتيجة الدمج مش بتترجم.
 * الملف بيتشال بعد ما الرن الأحمر يتسجّل.
 */
object TrialMergeProbe {
    fun value(): Int = 2
}

class TrialMergeProbeBTest {
    @Test
    fun probeValueIsTwo() {
        assertEquals(2, TrialMergeProbe.value())
    }
}
