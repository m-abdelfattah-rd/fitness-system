---
name: arabic-numeral-format-contract
description: Use when a number, date or percentage is shown or typed in this Arabic-first app: one formatter for Eastern-Arabic digits, Latin digits, separators and decimals, applied per surface, with tests that prove no second format leaked in.
---

# Arabic numerals: one formatter, one rule

## When to use
- Adding any numeric text to a screen (kcal, grams, weight, percent, time, dates).
- A user report says numbers read backwards, mixed, or with a bare percent sign.
- Reviewing a screen that builds a number with `String.format`, `toString()` or string templates.
- Before a release, as part of the RTL sweep.

**Not for**: input parsing (team/skills/silent-input-contract covers Arabic-Indic input), or reading order inside a sentence (rtl-reading-order-test).

## The state this skill exists to fix
Issue #93 records seven Arabic/RTL and numeral defects in the ported shell, and the numeral half is still open: two numeral systems on screen, two date formats, unisolated Latin runs, bare percent signs. The existing tests (`WesternDigitsRenderedTest.kt`, `WellnessNumeralsTest.kt`, `LogWorkoutArabicDigitsTest.kt`) each pin one surface; nothing pins the rule.

## The rule
Every displayed number goes through one formatter that decides, from the surface, whether to print Eastern-Arabic (٠١٢٣٤٥٦٧٨٩) or Latin digits, how to group thousands, and which decimal mark to use. The choice is written down per surface, and a test asserts the rendered text, not the source string.

Decide once, and record it here when you change it:
- **Eastern-Arabic digits** for values the user reads as their own data: weight, grams, kcal, water ml, minutes, body fat, dates in the Arabic calendar.
- **Latin digits** for values that are technical or copied out of the app: barcodes, dataset ids, version strings, URLs, file names, and any number the user may need to read aloud into another system.
- **Grouping**: Arabic thousands separator (٬ U+066C) with Eastern digits, comma with Latin. A mixed string is a defect.
- **Percent**: always with a space and the Arabic percent sign ٪, never a bare `%` glued to a Latin number inside an Arabic sentence.

## Steps
1. Inventory how numbers are printed today:
       grep -rnE 'String\.format|"%\.|\$\{.*\.toInt\(\)\}|NumberFormat|Locale\.' app/src/main/java/com/mohammad/sport/ui --include=*.kt | head -50
       grep -rn "LocalizedNumber\|parseLocalizedDecimal\|parseLocalizedInteger" app/src/main --include=*.kt
   `domain/LocalizedNumber.kt` owns parsing. Formatting needs the same single owner.
2. Add the formatter next to the parser (`domain/LocalizedNumber.kt` or a `domain/ArabicNumberFormat.kt`), with an explicit enum for the surface policy, not a boolean flag named `arabic`.
3. Replace call sites one surface at a time, and keep the change mechanical: no layout changes in the same commit, so a regression is attributable.
4. Isolate embedded Latin runs inside Arabic text with Unicode isolates (U+2066..U+2069) or by splitting the text, so a Latin id does not drag neighbouring punctuation.
5. Assert on the laid-out or rendered text: a Compose test that reads the semantics text of the node (as `WesternDigitsRenderedTest.kt` does) and compares against the expected glyphs. A test on the source string cannot see bidi.
6. Add the guard: a test that scans `ui/` for `String.format("%.` and `Locale.US` on user-facing strings and fails, so the second format cannot come back quietly.
7. Record the per-surface decision in the PR body; when the decision changes, this skill's list changes with it.

## Failure modes this prevents
- A weight printed ٨٠ in one place and 80 in another on the same screen (issue #93).
- A thousands separator read as a decimal point, which the parser side already hit (finding F-03).
- A percent sign detached from its number, or a Latin number glued to Arabic text and reordered by bidi.
- A date shown in two formats in one list.

## Evidence required before done
- The formatter's path and signature.
- The per-surface policy table in the PR body.
- One rendered-text assertion per surface touched, quoted with the expected string.
- The guard test, its name and run id.
- A render or screenshot of at least one affected screen, in `ar-rEG` qualifiers.

## Relation to the existing library
- Extends team/skills/arabic-rtl-best-practices, team/skills/arabic-rtl-mobile and team/skills/rtl-localization: they cover layout direction, mirroring and translation; **this skill wins** on numerals, separators and percent in this app. Use theirs for layout and direction.
- Extends .github/skills/ui/android-localization-per-app-language for resource and locale plumbing (it does not cover numeral policy).
