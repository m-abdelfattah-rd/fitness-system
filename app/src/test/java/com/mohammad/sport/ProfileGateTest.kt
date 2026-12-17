package com.mohammad.sport

import androidx.compose.material3.Text
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.mohammad.sport.data.ProfileEntity
import com.mohammad.sport.ui.OnboardingForm
import com.mohammad.sport.ui.ProfileGate
import com.mohammad.sport.ui.ProfileLoadState
import org.junit.Assert.assertEquals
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
}
