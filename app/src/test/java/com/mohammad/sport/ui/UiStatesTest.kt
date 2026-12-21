package com.mohammad.sport.ui

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mohammad.sport.ui.theme.SportEmptyState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UiStatesTest {
    @get:Rule val compose = createComposeRule()

    @Test fun profileLoadingShowsArabicLoadingState() {
        compose.setContent {
            SportTheme {
                ProfileGate(ProfileLoadState.Loading, onboarding = { Text("Onboarding") }, home = { Text("Home") })
            }
        }
        compose.onNodeWithTag("profile-loading").assertIsDisplayed()
        compose.onNodeWithText("بنجهز بياناتك…").assertIsDisplayed()
        compose.onNodeWithText("Onboarding").assertDoesNotExist()
    }

    @Test fun emptyStateActionIsClickable() {
        var clicks = 0
        compose.setContent {
            SportTheme {
                SportEmptyState(title = "سجّل وزنك الأول", actionText = "سجّل الوزن", onAction = { clicks++ })
            }
        }
        compose.onNodeWithText("سجّل الوزن").performClick()
        compose.runOnIdle { assertEquals(1, clicks) }
    }

    @Test fun navIconsHaveArabicContentDescriptions() {
        compose.setContent { SportTheme { AppNavBar(selectedTab = "today", onSelect = {}) } }
        compose.onNodeWithContentDescription("اليوم").assertIsDisplayed()
        compose.onNodeWithContentDescription("الجسم").assertIsDisplayed()
        compose.onNodeWithContentDescription("خيارات").assertIsDisplayed()
    }
}
