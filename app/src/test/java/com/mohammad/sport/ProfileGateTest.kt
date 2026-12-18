package com.mohammad.sport

import androidx.compose.material3.Text
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.ProfileEntity
import com.mohammad.sport.ui.AddFoodForm
import com.mohammad.sport.ui.OnboardingForm
import com.mohammad.sport.ui.OnboardingProfile
import com.mohammad.sport.ui.ProfileGate
import com.mohammad.sport.ui.ProfileLoadState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProfileGateTest {
    @get:Rule val compose = createComposeRule()

    @Test fun loadingSavedProfileNeverShowsAnOnboardingFrame() {
        val state = mutableStateOf<ProfileLoadState>(ProfileLoadState.Loading)
        var onboardingFrames = 0
        compose.setContent {
            ProfileGate(
                state = state.value,
                onboarding = { SideEffect { onboardingFrames++ }; Text("Onboarding") },
                home = { Text("Home") }
            )
        }
        compose.onNodeWithText("Onboarding").assertDoesNotExist()
        compose.onNodeWithText("Home").assertDoesNotExist()
        compose.runOnIdle {
            state.value = ProfileLoadState.Loaded(ProfileEntity(sex = "MALE", birthYear = 2000,
                heightCm = 175.0, activity = "LIGHT", goal = "CUT"))
        }
        compose.onNodeWithText("Home").assertIsDisplayed()
        compose.onNodeWithText("Onboarding").assertDoesNotExist()
        compose.runOnIdle { assertEquals(0, onboardingFrames) }
    }

    @Test fun onboardingAppearsOnlyAfterEmptyRead() {
        val state = mutableStateOf<ProfileLoadState>(ProfileLoadState.Loading)
        compose.setContent {
            ProfileGate(state.value, onboarding = { Text("Onboarding") }, home = { Text("Home") })
        }
        compose.onNodeWithText("Onboarding").assertDoesNotExist()
        compose.runOnIdle { state.value = ProfileLoadState.Loaded(null) }
        compose.onNodeWithText("Onboarding").assertIsDisplayed()
        compose.onNodeWithText("Home").assertDoesNotExist()
    }
    @Test fun registrationFieldsSurviveStateRestoration() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { OnboardingForm(onStart = {}) }
        compose.onNodeWithTag("onboarding-year").performTextReplacement("1998")
        compose.onNodeWithTag("onboarding-height").performTextReplacement("181")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("onboarding-year").assertTextContains("1998")
        compose.onNodeWithTag("onboarding-height").assertTextContains("181")
    }

    @Test fun onboardingDoesNotSaveMissingProfileValues() {
        var saved: OnboardingProfile? = null
        compose.setContent { OnboardingForm { saved = it } }

        compose.onNodeWithTag("onboarding-start").performScrollTo()
            .performSemanticsAction(SemanticsActions.OnClick) { action -> assertTrue(action()) }

        compose.onNodeWithText("اكتب سنة الميلاد.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("اكتب الطول بالسنتيمتر.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("اختار النوع ومستوى النشاط والهدف.").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertNull(saved) }
    }

    @Test fun onboardingAcceptsArabicIndicNumbersAfterExplicitChoices() {
        var saved: OnboardingProfile? = null
        compose.setContent { OnboardingForm { saved = it } }
        compose.onNodeWithText("ذكر").performScrollTo().performClick()
        compose.onNodeWithTag("onboarding-year").performScrollTo().performTextReplacement("١٩٩٠")
        compose.onNodeWithTag("onboarding-height").performScrollTo().performTextReplacement("١٧٨٫٥")
        compose.onNodeWithText("متوسط").performScrollTo().performClick()
        compose.onNodeWithText("ثبات").performScrollTo().performClick()
        compose.onNodeWithTag("onboarding-start").performScrollTo()
            .performSemanticsAction(SemanticsActions.OnClick) { action -> assertTrue(action()) }

        compose.runOnIdle {
            assertEquals(OnboardingProfile("MALE", 1990, 178.5, "MODERATE", "MAINTAIN"), saved)
        }
    }

    @Test fun invalidFoodWeightIsVisibleAndDoesNotSave() {
        val foods = listOf(FoodEntity(id = "chicken", nameAr = "فراخ مشوية", kcal100 = 165.0,
            protein100 = 31.0, carbs100 = 0.0, fat100 = 3.6))
        var saved: Double? = null
        compose.setContent {
            AddFoodForm(foods) { _, grams, _ -> saved = grams }
        }
        compose.onNodeWithTag("food-query").performTextReplacement("200 جرام فراخ")
        compose.onNodeWithTag("food-candidate-chicken").performClick()
        compose.onNodeWithTag("food-grams").performTextReplacement("جرام")
        compose.onNodeWithText("سجل").performSemanticsAction(SemanticsActions.OnClick) { action ->
            assertTrue(action())
        }

        compose.onNodeWithText("اكتب وزنًا صحيحًا أكبر من صفر.").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertNull(saved) }
    }

    @Test fun foodWeightAcceptsArabicThousandsAndDecimalSeparators() {
        val foods = listOf(FoodEntity(id = "chicken", nameAr = "فراخ مشوية", kcal100 = 165.0,
            protein100 = 31.0, carbs100 = 0.0, fat100 = 3.6))
        var saved: Double? = null
        compose.setContent {
            AddFoodForm(foods) { _, grams, _ -> saved = grams }
        }
        compose.onNodeWithTag("food-query").performTextReplacement("200 جرام فراخ")
        compose.onNodeWithTag("food-candidate-chicken").performClick()
        compose.onNodeWithTag("food-grams").performTextReplacement("١٬٢٣٤٫٥")
        compose.onNodeWithText("سجل").performSemanticsAction(SemanticsActions.OnClick) { action ->
            assertTrue(action())
        }

        compose.runOnIdle { assertEquals(1234.5, saved!!, 0.0) }
    }

    // "1,5" is a decimal quantity, not an ambiguous one: LocalizedNumber reads a single
    // comma followed by one or two digits as the decimal mark, so it means 1.5 grams.
    // The thousands rule is untouched: a comma followed by three digits ("1,234") is 1234.
    @Test fun commaDecimalFoodQuantityIsReadAsDecimal() {
        val foods = listOf(FoodEntity(id = "egg", nameAr = "بيض مسلوق", kcal100 = 155.0,
            protein100 = 13.0, carbs100 = 1.1, fat100 = 11.0))
        var saved: Double? = null
        compose.setContent {
            AddFoodForm(foods) { _, grams, _ -> saved = grams }
        }
        compose.onNodeWithTag("food-query").performTextReplacement("بيض")
        compose.onNodeWithTag("food-candidate-egg").performClick()
        compose.onNodeWithTag("food-grams").performTextReplacement("1,5")
        compose.onNodeWithText("سجل").performSemanticsAction(SemanticsActions.OnClick) { action ->
            assertTrue(action())
        }

        compose.runOnIdle { assertEquals(1.5, saved!!, 0.0) }
    }

    @Test fun foodWithoutDatasetPortionRequiresUserWeight() {
        val foods = listOf(FoodEntity(id = "egg", nameAr = "بيض مسلوق", kcal100 = 155.0,
            protein100 = 13.0, carbs100 = 1.1, fat100 = 11.0, defaultPortionGrams = null))
        var saved: Double? = null
        compose.setContent {
            AddFoodForm(foods) { _, grams, _ -> saved = grams }
        }

        compose.onNodeWithTag("food-query").performTextReplacement("بيض")
        compose.onNodeWithTag("food-candidate-egg").performClick()
        compose.onNodeWithText("أدخل وزن الطعام لحساب السعرات.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("سجل").performSemanticsAction(SemanticsActions.OnClick) { action ->
            assertTrue(action())
        }
        compose.onNodeWithText("اكتب وزنًا صحيحًا أكبر من صفر.").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertNull(saved) }
    }
    @Test fun pendingFoodEntrySurvivesStateRestoration() {
        val restoration = StateRestorationTester(compose)
        val foods = listOf(FoodEntity(id = "chicken", nameAr = "فراخ مشوية", kcal100 = 165.0,
            protein100 = 31.0, carbs100 = 0.0, fat100 = 3.6))
        var saved: Pair<Double, String>? = null
        restoration.setContent { AddFoodForm(foods) { _, grams, meal -> saved = grams to meal } }
        compose.onNodeWithTag("food-query").performTextReplacement("200 جرام فراخ")
        compose.onNodeWithTag("food-candidate-chicken").performClick()
        compose.onNodeWithTag("food-grams").performTextReplacement("175")
        val dinner = compose.onNodeWithText("عشا")
        dinner.performScrollTo()
        dinner.performSemanticsAction(SemanticsActions.OnClick) { action -> assertTrue(action()) }
        dinner.assertIsSelected()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("food-query").assertTextContains("200 جرام فراخ")
        compose.onNodeWithTag("food-grams").assertTextContains("175")
        dinner.assertIsSelected()
        // Exercise the restored form's save action without depending on IME/pointer routing.
        compose.onNodeWithText("سجل").performSemanticsAction(SemanticsActions.OnClick) { action ->
            assertTrue(action())
        }
        compose.runOnIdle { assertEquals(175.0 to "DINNER", saved) }
    }
}
