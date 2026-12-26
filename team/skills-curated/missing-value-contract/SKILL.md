---
name: missing-value-contract
description: Use when a field can be absent, unknown or unparseable, and when a default would look like data. Defines how fitness-system represents "we do not know" from the parser to the screen, and how tests prove nothing was invented.
---

# Missing values: never invent a number

## When to use
- A form field, import, OCR result, BLE reading or backup can produce nothing.
- You are about to write `?: 0`, `?: 80.0`, `orEmpty()` or `coerceIn` on a value that has meaning.
- A screen has to show a value that may not exist.
- Reviewing a parser, an importer or a migration.

**Not for**: input validation rules for typed text (team/skills/silent-input-contract), or number formatting (arabic-numeral-format-contract).

## The rule (`.github/copilot-instructions.md`, which outranks every skill)
No silent defaults: a missing value is asked for, never assumed. An uncertain parse goes to the confirmation screen. `kcal` comes from the data source and is never recomputed from macros.

## The pattern this repo already uses
- `CalorieEngine.dailyTargets` returns `TargetResult.Missing(reasons: Set<MissingInput>)` rather than a number.
- `CalorieEngine.DayTotals` carries `entriesWithMissingValues`, so a day can be partially known.
- `domain/FoodParser.kt` sends uncertain input to confirmation instead of guessing grams.
- `WeightReportOcr` produces values that must be confirmed before saving.
- `LocalizedNumber.parseLocalizedDecimal` returns `Double?`, and the UI is expected to handle the null.

Every one of these exists because a default once shipped: an 80 kg body weight, a 2000 ml water goal, invented grams for food candidates, NaN and infinite durations producing a burn number.

## Steps
1. Find the defaults in the code you are touching:
       grep -rnE '\?: 0(\.0)?\b|\?: 80|\?: 2000|orEmpty\(\)|coerceIn\(|coerceAtLeast\(' app/src/main --include=*.kt
   Each hit is a decision: either the zero is genuinely zero (a count of zero entries), or it is an invented value.
2. Classify the field: required (ask), optional (null is a real state the UI shows), derived (recompute from a source), or imported (confirm before saving).
3. Represent absence in the type, at the boundary where it appears:
   - parser: `Double?` plus the raw text that failed, so the confirmation screen can show it
   - domain: a sealed result or a `List<Missing>`
   - entity: nullable column, never a sentinel like `-1.0` or `0`
   - UI: an explicit "غير معروف" line, not a dash in a number slot
4. Keep the reason. A `Missing` that carries only `null` forces the UI to guess why. `Set<MissingInput>` is the model: weight, height, birth year, activity.
5. Test the absence, not only the presence: one test per missing input asserting the named reason, and one asserting the screen branch. `CalorieEngineTest` has `missingProfileReasons`-style tests; follow that shape.
6. Never let a missing value flow into arithmetic silently: `sumOf` over entries with unknown grams must produce `incomplete = true` (or the `DayTotals` equivalent), and something must read that flag. Today `buildAssistantSnapshot()` sets `totalIncomplete` and no screen consumes it: wire it or drop it.
7. Check the round trip: a value that is null in the app must survive backup and restore as null, not as 0 (see backup-format-compatibility).

## Failure modes this prevents
- An 80 kg default producing a confident calorie target for a user who never weighed in (fixed once, in PR #12, and reintroduced in spirit by every `?: 0.0`).
- A 2000 ml water goal that looked like a plan.
- A macro total that sums unknown entries as zero, so the day reads complete.
- OCR or BLE numbers saved without confirmation.
- A backup restore turning "unknown" into "zero" and nobody noticing.

## Evidence required before done
- The list of defaults found, with the decision for each (real zero, or replaced by absence).
- The type-level representation added, quoted.
- Tests: name per missing case, plus the count delta.
- A statement of which UI branch shows the missing state, with a render name if one exists.

## Relation to the existing library
- Extends team/skills/silent-input-contract: that skill covers typed input (Arabic digits, ranges, parse failures); **this skill wins** on how absence travels through domain, entity, backup and UI. Use theirs for the input widget rules.
- Extends .github/skills/other/android-kotlin-core for nullability idioms, and .github/skills/data/android-serialization-offline-sync for how nulls survive serialization.
