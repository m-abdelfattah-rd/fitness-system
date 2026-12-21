package com.mohammad.sport.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.LayoutDirection
import com.mohammad.sport.ui.screens.DashboardScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Issue #93, the content items that are left after items 1 and 3 landed in #119: the add-food kcal
 * line (item 2), the unisolated Latin runs (item 6), the bare percent labels (item 7) and the
 * weight history's second date format with its raw enum (item 5).
 *
 * The string assertions are exact on purpose. Each defect is a text defect with one right answer:
 * no lone "/" between two numbers, every Latin run wrapped in U+2066…U+2069, "٪" instead of a
 * detached "%", and one date format with the source in Arabic.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
class RtlContentLinesTest {

    @get:Rule
    val compose = createComposeRule()

    private fun selectedFood(sourceLabel: String? = "FAO/USDA Near East Table I") = SelectedFoodUi(
        name = "عدس",
        kcal100 = 165,
        gramsText = "100",
        meal = "غدا",
        kcalForGrams = 165,
        sourceLabel = sourceLabel,
        exactKcal100 = 165.0
    )

    private fun showAddFood(selected: SelectedFoodUi) {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SportTheme {
                    AddFoodContent(
                        state = AddFoodState(
                            query = "",
                            candidates = emptyList(),
                            selected = selected
                        ),
                        onQuery = {},
                        onPick = {},
                        onGrams = {},
                        onMeal = {},
                        onSave = {},
                        onBack = {}
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun kcalLineReadsAsWordsNotASlash() {
        showAddFood(selectedFood())
        compose.onNodeWithText("165 سعرة لكل 100 جم").assertExists()
        // The old line was "165 سعرة / 100 جم": a lone slash between two numbers reorders them.
        compose.onNodeWithText("165 سعرة / 100 جم").assertDoesNotExist()
    }

    @Test
    fun sourceLineIsolatesTheLatinRun() {
        showAddFood(selectedFood())
        compose.onNodeWithText("المصدر: \u2066FAO/USDA Near East Table I\u2069").assertExists()
    }

    @Test
    fun licenceLineIsolatesTheFaoToken() {
        showAddFood(selectedFood())
        compose.onNodeWithText("ترخيص \u2066FAO\u2069: استخدام غير تجاري").assertExists()
        compose.onNodeWithText("ترخيص FAO: استخدام غير تجاري").assertDoesNotExist()
    }

    @Test
    fun percentLabelsUseTheArabicPercentSign() {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SportTheme {
                    WeightContent(
                        state = WeightState(),
                        onWeight = {},
                        onFat = {},
                        onMuscle = {},
                        onWater = {},
                        onBone = {},
                        onBmr = {},
                        onPickImage = {},
                        onSave = {}
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("نسبة الدهون (٪)").assertExists()
        compose.onNodeWithText("العضلات (٪)").assertExists()
        compose.onNodeWithText("المياه (٪)").assertExists()
        compose.onNodeWithText("نسبة الدهون %").assertDoesNotExist()
    }

    @Test
    fun bodyDescriptionIsolatesTheProductName() {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SportTheme {
                    WeightContent(
                        state = WeightState(),
                        onWeight = {},
                        onFat = {},
                        onMuscle = {},
                        onWater = {},
                        onBone = {},
                        onBmr = {},
                        onPickImage = {},
                        onSave = {}
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText(
            "الوزن من الميزان، وباقي الأرقام من تقرير \u2066Huawei Health\u2069. كل رقم بيتأكد قبل الحفظ."
        ).assertExists()
    }

    @Test
    fun macroValueAndGoalOnSeparateLines() {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SportTheme {
                    DashboardScreen(
                        state = TodayState(
                            dateLabel = "2026-12-19", consumedKcal = 1240, targetKcal = 1950,
                            proteinG = 96, carbsG = 118, fatG = 42,
                            targetProteinG = 160, targetCarbsG = 206, targetFatG = 54,
                            meals = emptyList(), currentWeightKg = 92.4
                        )
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("96 جم").assertExists()
        compose.onNodeWithText("من الهدف 160 جم").assertExists()
        compose.onNodeWithText("96 من 160 جم").assertDoesNotExist()
    }

    @Test
    fun weightHistoryUsesOneDateFormatAndArabicSource() {
        // 2026-12-17 as an epoch day, 80 kg, 18% fat, stored from a Huawei report image.
        val epochDay = 20804L
        val line = weightHistoryLine(epochDay, 80.0, 18.0, "HUAWEI_IMAGE")
        assertEquals("2026/12/17 · 80 كجم · دهون 18٪ · من صورة هواوي", line)
        assertFalse("the ISO date must be gone", line.contains("2026-12-17"))
        assertFalse("the raw enum must be gone", line.contains("HUAWEI_IMAGE"))
    }

    @Test
    fun weightHistoryKeepsWesternDigitsAndHandlesAMissingFatReading() {
        val line = weightHistoryLine(20804L, 92.4, null, "MANUAL")
        assertEquals("2026/12/17 · 92.4 كجم · دهون - · يدوي", line)
        assertTrue("Western digits only", line.none { it in '\u0660'..'\u0669' })
    }
}
