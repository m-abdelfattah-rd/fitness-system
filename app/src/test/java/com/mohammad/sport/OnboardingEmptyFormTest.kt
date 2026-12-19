package com.mohammad.sport

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextReplacement
import com.mohammad.sport.ui.OnboardingForm
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * العيب التاني على main: فورم الأونبوردينج الفاضي بيتحفظ بـ2003 سنة ميلاد و175 سم طول
 * (ui/Screens.kt:331-332 — `?: 2003` و`?: 175.0`)، فكل أهداف السعرات بعدها مبنية على رقم
 * محدش كتبه. المطلوب: القيمة اللي مش بتتقري تمنع الحفظ وتقول السبب، مش تتحول لرقم.
 *
 * الاختبار ده بيفشل على main عند أول assert: الفورم بيحفظ برقمين مخترعين.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OnboardingEmptyFormTest {

    @get:Rule val compose = createComposeRule()

    @Test
    fun anEmptyFormNeverSavesTheSilent2003And175() {
        var saves = 0
        compose.setContent { OnboardingForm(onStart = { saves++ }) }

        compose.onNodeWithTag("onboarding-year").performTextClearance()
        compose.onNodeWithTag("onboarding-height").performTextClearance()
        compose.onNodeWithText("يلا نبدأ").performScrollTo().performClick()

        compose.runOnIdle {
            assertEquals(
                "فورم فاضي مينفعش يحفظ 2003 سنة و175 سم من غير ما حد يكتبهم",
                0,
                saves
            )
        }
        compose.onNodeWithTag("onboarding-error").assertIsDisplayed()
    }

    @Test
    fun arabicDigitsInTheFormAreStillReadable() {
        var saves = 0
        compose.setContent { OnboardingForm(onStart = { saves++ }) }

        compose.onNodeWithTag("onboarding-year").performTextReplacement("٢٠٠٣")
        compose.onNodeWithTag("onboarding-height").performTextReplacement("١٧٥")
        compose.onNodeWithText("يلا نبدأ").performScrollTo().performClick()

        compose.runOnIdle { assertEquals("الأرقام العربية في الفورم لازم تتقري", 1, saves) }
    }
}
