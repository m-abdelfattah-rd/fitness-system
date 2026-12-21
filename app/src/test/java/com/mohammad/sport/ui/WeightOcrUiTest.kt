package com.mohammad.sport.ui

import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.mohammad.sport.domain.parseWeightReportText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** نتيجة OCR مزيّفة بتتملى في فورم الوزن للتأكيد/التعديل قبل الحفظ. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
class WeightOcrUiTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun fakeOcrResultPrefillsWeightForm() {
        val values = parseWeightReportText(
            "Weight 82.4 kg\nBody fat 18.2 %\nMuscle rate 41.5 %\nBMR 1,780 kcal"
        )
        compose.setContent {
            SportTheme {
                WeightContent(
                    state = WeightState(
                        weight = values.weightKg.toString(),
                        fat = values.bodyFatPct.toString(),
                        muscle = values.musclePct.toString(),
                        bmr = values.bmrKcal.toString(),
                    ),
                    onWeight = {}, onFat = {}, onMuscle = {}, onWater = {},
                    onBone = {}, onBmr = {}, onPickImage = {}, onSave = {},
                )
            }
        }
        compose.onNodeWithTag("weight-kg").assertTextContains("82.4", substring = true)
        compose.onNodeWithTag("weight-fat").assertTextContains("18.2", substring = true)
        compose.onNodeWithTag("weight-muscle").assertTextContains("41.5", substring = true)
        compose.onNodeWithTag("weight-bmr").assertTextContains("1780", substring = true)
        compose.onNodeWithTag("weight-pick-report").assertExists()
        compose.onNodeWithTag("weight-take-report").assertExists()
    }
}
