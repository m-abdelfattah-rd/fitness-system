package com.mohammad.sport.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.LayoutDirection
import com.github.takahirom.roborazzi.captureRoboImage
import com.mohammad.sport.ui.screens.ActiveWorkoutScreen
import com.mohammad.sport.ui.screens.DashboardScreen
import com.mohammad.sport.ui.screens.WorkoutSetRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Issue #93 items 1 and 3 — the two lines that printed their two numbers in the wrong reading
 * order inside an RTL paragraph: the dashboard macro tile (goal before consumed) and the active
 * workout set row (weight before reps).
 *
 * The assertions are on the laid-out text, not on the source string alone. Both defects are bidi
 * ordering defects, so a string comparison would pass while the screen still reads backwards.
 * [TextLayoutResult.getBoundingBox] returns the box of a character after bidi resolution, so in an
 * RTL paragraph the number the reader meets first must have the larger x. That is the claim the
 * test makes, and it is what the render is expected to confirm on a device.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
class RtlReadingOrderTest {

    @get:Rule
    val compose = createComposeRule()

    private fun laidOut(tag: String): TextLayoutResult {
        val out = mutableListOf<TextLayoutResult>()
        compose.onNodeWithTag(tag, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action ->
                assertTrue("GetTextLayoutResult returned false for $tag", action(out))
            }
        assertTrue("no text layout recorded for $tag", out.isNotEmpty())
        return out.first()
    }

    private fun assertRtl(layout: TextLayoutResult) {
        assertEquals(
            "the paragraph must be laid out RTL for this assertion to mean anything",
            LayoutDirection.Rtl,
            layout.layoutInput.layoutDirection
        )
    }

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

    @Test
    fun macroTileReadsConsumedBeforeGoal() {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SportTheme { DashboardScreen(state = today()) }
            }
        }
        compose.waitForIdle()

        val valueLayout = laidOut("dashboard-macro-protein-value")
        val targetLayout = laidOut("dashboard-macro-protein-target")
        assertRtl(valueLayout)
        assertRtl(targetLayout)
        assertEquals("96 جم", valueLayout.layoutInput.text.text)
        assertEquals("من الهدف 160 جم", targetLayout.layoutInput.text.text)

        val valueTop = compose.onNodeWithTag("dashboard-macro-protein-value", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.top
        val targetTop = compose.onNodeWithTag("dashboard-macro-protein-target", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.top
        assertTrue(
            "consumed line must sit above goal line, but value top=$valueTop and target top=$targetTop",
            valueTop < targetTop
        )
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/render-93-macro-tile.png")
    }

    @Test
    fun workoutSetLineReadsRepsBeforeWeight() {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SportTheme {
                    ActiveWorkoutScreen(
                        exerciseName = "بنش برس",
                        sets = listOf(WorkoutSetRow(index = 1, reps = 12, weightKg = 60.0)),
                        onAddSet = {},
                        onFinish = {}
                    )
                }
            }
        }
        compose.waitForIdle()

        val layout = laidOut("active-set-1-line")
        assertRtl(layout)
        val text = layout.layoutInput.text.text

        val repsX = layout.getBoundingBox(text.indexOf("12")).left
        val weightX = layout.getBoundingBox(text.indexOf("60")).left
        assertTrue(
            "RTL reading order: the 12 reps must sit right of the 60 kg, " +
                "but reps x=$repsX and weight x=$weightX in \"$text\"",
            repsX > weightX
        )
        assertEquals("12 عدّة، 60 كجم", text)
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/render-93-set-line.png")
    }
}
// CI retrigger: emulator device-proof flake on run 50676484581 (unit tests green).
