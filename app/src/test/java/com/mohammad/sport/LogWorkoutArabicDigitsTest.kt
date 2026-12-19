package com.mohammad.sport

import com.mohammad.sport.ui.screens.canSaveWorkout
import com.mohammad.sport.ui.screens.workoutMinutesNote
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * العيب الأول على main: خانة المدة في LogWorkoutScreen بتستعمل toDoubleOrNull العادية
 * بدل toDoubleOrNullAr، فـ"٤٥" بترجع null وcanSaveWorkout بترجع false وزرار الحفظ
 * بيفضل مقفول من غير أي رسالة.
 *
 * الاختبار ده بيفشل على main عند أول سطر: الأرقام العربية مش بتتقري خالص.
 */
class LogWorkoutArabicDigitsTest {

    @Test
    fun arabicIndicMinutesOpenTheSaveButton() {
        assertTrue(
            "٤٥ دقيقة لازم تفتح زرار الحفظ زي 45 بالظبط",
            canSaveWorkout("٤٥", "barbell-back-squat")
        )
        assertTrue(
            "۴۵ بالأرقام الفارسية لازم تتقري كمان",
            canSaveWorkout("۴۵", "barbell-back-squat")
        )
        assertTrue(
            "١٢٫٥ بالفاصلة العربية لازم تتقري كـ12.5",
            canSaveWorkout("١٢٫٥", "push-up")
        )
    }

    @Test
    fun theRulesThatAlreadyWorkStayTheSame() {
        assertFalse("مدة من غير تمرين مش جلسة", canSaveWorkout("٤٥", null))
        assertFalse("٦٠١ دقيقة مش جلسة", canSaveWorkout("٦٠١", "push-up"))
    }

    @Test
    fun anUnreadableDurationSaysWhy() {
        assertNull("المدة اللي بتتقري مش محتاجة رسالة", workoutMinutesNote("٤٥"))
        assertNull("الخانة الفاضية مش خطأ لحد ما يحاول يحفظ", workoutMinutesNote(""))
        assertTrue(
            "المدة اللي مش بتتقري لازم تطلع رسالة ظاهرة، مش زرار مقفول بس",
            workoutMinutesNote("نص ساعة") != null
        )
    }
}
