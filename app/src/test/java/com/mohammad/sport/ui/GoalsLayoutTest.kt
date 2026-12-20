package com.mohammad.sport.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mohammad.sport.ui.screens.GoalsScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * الشاشة بعد ما الفوتر بقى سطرين: محتواها بقى أطول من المساحة اللي فوق شريط التنقل،
 * فآخر سطر كان بيتقطع. التيست ده بيثبت الحاجتين اللي بيمنعوا ده: الشاشة بقت بتسكرول،
 * والفوتر كامل جوه المساحة المتاحة من غير سكرول على ارتفاع الجهاز اللي التور بيصور عليه.
 *
 * ارتفاع شريط التنقل في التور بيتحاكى هنا بـ80dp من تحت، فالمقاس اللي بيتقاس عليه
 * هو اللي المستخدم شايفه فعلًا.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
class GoalsLayoutTest {

    @get:Rule
    val compose = createComposeRule()

    private fun today() = TodayState(
        dateLabel = "النهارده",
        consumedKcal = 1240,
        targetKcal = 1950,
        proteinG = 96,
        carbsG = 120,
        fatG = 44,
        targetProteinG = 160,
        targetCarbsG = 200,
        targetFatG = 60,
        meals = emptyList(),
        currentWeightKg = 92.4
    )

    private val tabBarHeight: Dp = 80.dp

    private fun renderAboveTabBar() {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SportTheme {
                    Box(Modifier.fillMaxSize().padding(bottom = tabBarHeight)) {
                        GoalsScreen(state = today())
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun theGoalsScreenScrolls() {
        renderAboveTabBar()
        compose.onNodeWithTag("goals-screen").assert(hasScrollAction())
    }

    @Test
    fun theFormulaLineClearsTheTabBarWithoutScrolling() {
        renderAboveTabBar()
        val screenBottom = compose.onNodeWithTag("goals-screen").getUnclippedBoundsInRoot().bottom
        val formulaBottom = compose.onNodeWithTag("goals-source-footnote").getUnclippedBoundsInRoot().bottom
        assertTrue(
            "آخر سطر في الفوتر لازم يبان كامل من غير سكرول: " +
                "آخره $formulaBottom والمتاح $screenBottom",
            formulaBottom <= screenBottom
        )
    }
}
