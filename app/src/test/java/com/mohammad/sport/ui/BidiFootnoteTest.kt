package com.mohammad.sport.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.LayoutDirection
import com.mohammad.sport.ui.screens.GoalsScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Same defect class as #93 item 6, in the two places the device tour showed it:
 *
 * 1. the goals footnote, where "Mifflin-St Jeor" sat unisolated inside an Arabic sentence so the
 *    "+" signs around it took the wrong order, and the sentence wrapped so that "الهدف." landed
 *    alone on the last line;
 * 2. the add-food card's source citation, a fully Latin citation that inherited the Arabic
 *    paragraph alignment and laid out as a right-aligned ragged-left block.
 *
 * Both assertions are on the laid-out text, not the source string: [TextLayoutResult] reports the
 * resolved line breaks and the resolved layout direction, which is what the render shows.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
class BidiFootnoteTest {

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
    fun goalsFormulaIsItsOwnLeftToRightRunAndDoesNotOrphanTheLastWord() {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SportTheme { GoalsScreen(state = today()) }
            }
        }
        compose.waitForIdle()

        val layout = laidOut("goals-source-footnote")
        val text = layout.layoutInput.text.text

        // الصيغة مش جملة عربية: لازم تتقرأ من الشمال لليمين زي ما مكتوبة، فبدايتها
        // اللاتينية على الشمال. العزل لوحده كان بيسيبها جزيرة في فقرة RTL فبتطلع مقلوبة.
        assertEquals(
            "the formula must resolve to its own LTR run, got \"$text\"",
            LayoutDirection.Ltr,
            layout.layoutInput.layoutDirection
        )
        assertTrue(
            "the formula must begin with the Latin run, got: $text",
            text.startsWith("Mifflin-St Jeor")
        )
        assertTrue(
            "the formula must end with the Arabic target word, got: $text",
            text.trimEnd().endsWith("الهدف.")
        )

        val lastLineStart = layout.getLineStart(layout.lineCount - 1)
        val lastLineEnd = layout.getLineEnd(layout.lineCount - 1)
        val lastLine = text.substring(lastLineStart, lastLineEnd).trim()
        val words = lastLine.split(' ').filter { it.isNotBlank() }
        assertTrue(
            "the last line must carry at least two words, got \"$lastLine\" from \"$text\"",
            words.size >= 2
        )
    }

    @Test
    fun arabicCitationKeepsTheArabicDirection() {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SportTheme {
                    AddFoodContent(
                        state = AddFoodState(
                            query = "خبز",
                            candidates = listOf(
                                CandidateUi(
                                    id = "local:bread",
                                    name = "خبز بلدي",
                                    kcal100 = 244,
                                    sourceLabel = "قاعدة الأكل الأولى"
                                )
                            ),
                            selected = null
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

        val layout = laidOut("food-candidate-source-local:bread")
        assertEquals(
            "an Arabic source label must stay RTL: forcing LTR left-aligns it inside an RTL card",
            LayoutDirection.Rtl,
            layout.layoutInput.layoutDirection
        )
        assertTrue(
            "an Arabic label is isolated with U+2067…U+2069",
            layout.layoutInput.text.text.startsWith("\u2067") && layout.layoutInput.text.text.endsWith("\u2069")
        )
    }

    @Test
    fun candidateCitationLaysOutAsItsOwnLeftToRightRun() {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SportTheme {
                    AddFoodContent(
                        state = AddFoodState(
                            query = "طعمية",
                            candidates = listOf(
                                CandidateUi(
                                    id = "eg:taameya",
                                    name = "طعمية",
                                    kcal100 = 244,
                                    sourceLabel = "Zaki, Sedky & El-Magoli, Annals of Agricultural Science, Moshtohor, 1982"
                                )
                            ),
                            selected = null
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

        val layout = laidOut("food-candidate-source-eg:taameya")
        val text = layout.layoutInput.text.text

        assertEquals(
            "the citation must be its own LTR run, not a piece of the Arabic paragraph",
            LayoutDirection.Ltr,
            layout.layoutInput.layoutDirection
        )
        assertTrue(
            "the citation must be isolated, got: $text",
            text.startsWith("\u2066") && text.endsWith("\u2069")
        )
    }
}
