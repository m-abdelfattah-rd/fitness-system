package com.mohammad.sport.ui

import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * الحذف مش بضغطة: تأكيد الأول، وبعده Snackbar فيها تراجع.
 * الحذف الفعلي ما بيتنفذش غير لما الرسالة تخلص من غير تراجع.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
class DeleteUndoTest {

    @get:Rule
    val compose = createComposeRule()

    private fun content(deleted: MutableList<String>) {
        // ساعة التست واقفة: الـSnackbar ما تخلصش لوحدها قبل التراجع،
        // وتست الانتهاء بيقدّمها يدويًا.
        compose.mainClock.autoAdvance = false
        compose.setContent {
            SportTheme {
                TodayContent(
                    state = TodayState(
                        dateLabel = "النهاردة",
                        consumedKcal = 330,
                        targetKcal = 2000,
                        proteinG = 62,
                        carbsG = 0,
                        fatG = 7,
                        targetProteinG = 150,
                        targetCarbsG = 200,
                        targetFatG = 60,
                        meals = listOf(MealRowUi("1", "فراخ مشوية", 200, "غدا", 330)),
                        currentWeightKg = 86.0
                    ),
                    onDelete = { deleted += it }
                )
            }
        }
    }

    @Test
    fun deleteAsksFirstAndCancelKeepsTheRow() {
        val deleted = mutableListOf<String>()
        content(deleted)
        compose.onNodeWithTag("meal-delete-1").performScrollTo().performClick()
        compose.onNodeWithTag("delete-confirm-dialog").assertExists()
        assertEquals(emptyList<String>(), deleted)
        compose.onNodeWithTag("delete-cancel").performClick()
        compose.onNodeWithTag("delete-confirm-dialog").assertDoesNotExist()
        compose.onNodeWithText("فراخ مشوية").assertExists()
        assertEquals(emptyList<String>(), deleted)
    }

    @Test
    fun confirmHidesTheRowAndUndoBringsItBackWithoutDeleting() {
        val deleted = mutableListOf<String>()
        content(deleted)
        compose.onNodeWithTag("meal-delete-1").performScrollTo().performClick()
        compose.onNodeWithTag("delete-confirm").performClick()
        compose.onNodeWithText("فراخ مشوية").assertDoesNotExist()
        compose.onNodeWithText("تراجع").assertExists().performClick()
        compose.onNodeWithText("فراخ مشوية").assertExists()
        assertEquals(emptyList<String>(), deleted)
    }

    @Test
    fun deleteCommitsOnlyAfterTheSnackbarExpires() {
        val deleted = mutableListOf<String>()
        content(deleted)
        compose.onNodeWithTag("meal-delete-1").performScrollTo().performClick()
        compose.onNodeWithTag("delete-confirm").performClick()
        compose.onNodeWithText("تراجع").assertExists()
        assertEquals(emptyList<String>(), deleted)
        compose.mainClock.advanceTimeBy(11_000)
        compose.waitForIdle()
        assertEquals(listOf("1"), deleted)
    }
}
