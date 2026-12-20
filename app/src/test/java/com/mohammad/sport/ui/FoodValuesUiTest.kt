package com.mohammad.sport.ui

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * تصحيح قيم صنف من شاشة إضافة الأكل: المحرر بيفتح على القيم الحالية،
 * بيقرا الأرقام العربية، وبيمنع الحفظ لو رقم مش مقروء.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
class FoodValuesUiTest {

    @get:Rule
    val compose = createComposeRule()

    private fun content(onSaveValues: (FoodNutritionInput) -> Unit) {
        compose.setContent {
            SportTheme {
                AddFoodContent(
                    state = AddFoodState(
                        query = "200 جرام فراخ",
                        candidates = emptyList(),
                        selected = SelectedFoodUi(
                            name = "فراخ مشوية",
                            kcal100 = 165,
                            gramsText = "200",
                            meal = "LUNCH",
                            kcalForGrams = 330,
                            exactKcal100 = 165.0,
                            protein100 = 31.0,
                            carbs100 = 0.0,
                            fat100 = 3.6
                        )
                    ),
                    onQuery = {},
                    onPick = {},
                    onGrams = {},
                    onMeal = {},
                    onSave = {},
                    onBack = {},
                    onSaveValues = onSaveValues
                )
            }
        }
    }

    @Test
    fun theEditorOpensOnTheCurrentValuesAndSavesArabicDigits() {
        var saved: FoodNutritionInput? = null
        content { saved = it }
        compose.onNodeWithTag("food-values-editor").assertDoesNotExist()
        compose.onNodeWithTag("food-edit-values").performClick()
        compose.onNodeWithTag("food-values-editor").assertExists()
        compose.onNodeWithTag("food-values-kcal").performTextReplacement("١٥٠")
        compose.onNodeWithTag("food-values-save").performClick()
        assertEquals(150.0, saved!!.kcal100, 0.001)
        assertEquals(31.0, saved!!.protein100, 0.001)
    }

    @Test
    fun anUnreadableValueKeepsTheSaveDisabled() {
        var saved: FoodNutritionInput? = null
        content { saved = it }
        compose.onNodeWithTag("food-edit-values").performClick()
        compose.onNodeWithTag("food-values-kcal").performTextReplacement("كيلو")
        compose.onNodeWithTag("food-values-error").assertExists()
        compose.onNodeWithTag("food-values-save").assertIsNotEnabled()
        assertNull(saved)
    }
}
