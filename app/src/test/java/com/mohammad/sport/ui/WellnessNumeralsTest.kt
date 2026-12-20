package com.mohammad.sport.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.mohammad.sport.data.repo.WaterEntryUi
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * نظام أرقام واحد في التطبيق: شاشات الماء والصيام كانت بتطبع أرقام مشرقية
 * بينما لوحة اليوم واليوميات والأهداف بتطبع غربية، فرقم واحد كان بيتقري
 * بشكلين على تابين متجاورين (عيب #93 بند 4).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
class WellnessNumeralsTest {

    @get:Rule
    val compose = createComposeRule()

    private fun water(entries: List<WaterEntryUi>, goalMl: Int?, computedGoal: Boolean = false) {
        val day = LocalDate.of(2026, 12, 20)
        compose.setContent {
            SportTheme {
                WaterTrackerContent(
                    date = day,
                    today = day,
                    entries = entries,
                    goalMl = goalMl,
                    isComputedGoal = computedGoal,
                    error = null,
                    showHistory = false,
                    historyPeriod = "week",
                    history = emptyList(),
                    onBack = {},
                    onToggleHistory = {},
                    onHistoryPeriod = {},
                    onSelectDate = {},
                    onAdd = { _, _ -> 1L },
                    onUndo = {},
                    onDelete = {},
                    onSetGoal = {}
                )
            }
        }
    }

    @Test
    fun theWaterScreenPrintsWesternDigitsLikeTheRestOfTheApp() {
        water(listOf(WaterEntryUi(1L, "2026-12-20", 10_000L, 250, "quick")), 2800)
        compose.onNodeWithText("250 مل من 2800 مل", substring = true).assertExists()
        compose.onNodeWithText("٢٥٠", substring = true).assertDoesNotExist()
        compose.onNodeWithText("٢٨٠٠", substring = true).assertDoesNotExist()
    }

    @Test
    fun theComputedGoalNoteUsesTheSameDigits() {
        water(emptyList(), 2800, computedGoal = true)
        compose.onNodeWithText("2800 مل (35 مل/كجم)", substring = true).assertExists()
    }
}
