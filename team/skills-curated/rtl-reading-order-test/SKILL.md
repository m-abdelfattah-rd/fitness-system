---
name: rtl-reading-order-test
description: Use when a line mixes Arabic and numbers or Latin text, when a value and its label appear in the wrong order, or when adding a test for RTL correctness. Asserts the laid-out order of glyphs inside an RTL paragraph instead of comparing strings.
---

# RTL reading order: test the layout, not the string

## When to use
- A screen line contains a number, a unit, a percentage, a date, or a Latin word inside Arabic text.
- A reviewer says "the value shows before the label".
- You are adding a Compose test for anything RTL.
- Issue #93 items 1-6 are in scope.

**Not for**: numeral formatting policy (arabic-numeral-format-contract), layout mirroring and direction (team RTL skills), or screenshot baselines (roborazzi-verify-not-record).

## The state this skill exists to fix
`app/src/test/java/com/mohammad/sport/ui/RtlReadingOrderTest.kt` already proves the technique for two lines: the dashboard macro tile that printed goal before consumed, and the workout set row that printed weight before reps. It reads the laid-out text with `SemanticsActions.GetTextLayoutResult`, asserts `LayoutDirection.Rtl`, and then compares `getBoundingBox` x-positions of the characters the reader meets first and second. The comment in the file says it plainly: a string comparison would pass while the screen still reads backwards.

The remaining defects (#93 items 4-6) are exactly the ones a string test cannot see: two numeral systems, two date formats, unisolated Latin runs.

## The rule
An RTL order claim is proved on the laid-out text, in an RTL paragraph, in an `ar` qualifier. A test that compares strings, or runs in the default LTR configuration, proves nothing about order.

## Steps
1. Copy the harness from `RtlReadingOrderTest.kt`: `@RunWith(RobolectricTestRunner::class)`, `@GraphicsMode(NATIVE)`, `@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")`, `createComposeRule()`.
2. Read the layout, not the string:
       val layout = mutableListOf<TextLayoutResult>()
       compose.onNodeWithTag(tag, useUnmergedTree = true)
           .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layout) }
       assertEquals(LayoutDirection.Rtl, layout.first().layoutInput.layoutDirection)
3. Find the first and last non-space character boxes and assert the order:
       val text = layout.first().layoutInput.text.text
       val first = text.indexOfFirst { !it.isWhitespace() }
       val last = text.indexOfLast { !it.isWhitespace() }
       val a = layout.first().getBoundingBox(first)
       val b = layout.first().getBoundingBox(last)
       assertTrue("first glyph must sit right of last in RTL", a.left > b.left)
4. Assert the semantic content separately: the reader must meet the label before the value, so assert both the x-order and the substring identity (`"الهدف"` before `"السعرات"` in logical order, x-order per step 3).
5. Cover the four shapes that break: number + unit (`٨٠ كجم`), value + label (`١٬٦٠٠ / الهدف`), Latin run inside Arabic (dataset ids), and date with a slash or dash separator.
6. Add a positive control: the same assertion in an `en` qualifier where order is reversed, so a broken harness cannot pass by accident.
7. When a case is fixed, keep the test named after the defect (`#93 item 4: two numeral systems in the water line`) so the next person can trace it.

## Failure modes this prevents
- A string test that passes while the macro tile reads "160 / 96" (goal before consumed), the exact defect in #93 item 1.
- A Latin run dragging adjacent punctuation to the wrong side of an Arabic sentence.
- A test that silently runs in LTR and proves nothing.
- Two numeral systems in one line, invisible to any string comparison.

## Evidence required before done
- The test file path, the case names, and the assertion quoted.
- The `qualifiers` line proving `ar-rEG`, and the positive control in `en`.
- The red proof: revert the fix locally, show the test failing, restore (gate-red-proof).
- A render or device capture of the screen in the same qualifiers.

## Relation to the existing library
- Extends team/skills/arabic-rtl-mobile, team/skills/arabic-rtl-best-practices and team/skills/rtl-localization: they cover direction, mirroring and content; **this skill wins** on how to test reading order in Compose. Use theirs for what the layout should look like.
- Extends team/skills/compose-ui-testing-patterns and .github/skills/testing/android-compose-ui-testing for the test mechanics beyond the layout read.
