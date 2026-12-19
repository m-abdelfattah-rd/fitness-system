package com.mohammad.sport

import com.mohammad.sport.ui.screens.canSaveWorkout
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** شرط حفظ التمرين: تمرين مختار + مدة موجبة معقولة. */
class LogWorkoutTest {

    @Test
    fun needsAnExercise() {
        assertFalse(canSaveWorkout("30", null))
    }

    @Test
    fun needsAReadableDuration() {
        assertFalse(canSaveWorkout("", "barbell-back-squat"))
        assertFalse(canSaveWorkout("نص ساعة", "barbell-back-squat"))
        assertFalse(canSaveWorkout("0", "barbell-back-squat"))
    }

    @Test
    fun acceptsARealSession() {
        assertTrue(canSaveWorkout("30", "barbell-back-squat"))
        assertTrue(canSaveWorkout(" 12.5 ", "push-up"))
    }

    @Test
    fun refusesADurationThatIsNotASession() {
        assertFalse(canSaveWorkout("601", "push-up"))
    }
}
