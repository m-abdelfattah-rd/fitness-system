---
name: silent-input-contract
description: Use when adding or reviewing any numeric, date or free-text input in this app — weight, height, grams, minutes, body-fat percent, a food name, a barcode. Covers the rule that an unparseable or empty required value blocks the action and says why, the Arabic-digit parsing contract, and ranges sized from stored data. Reach for it when a value "does nothing", when a save button is inert, when a default appears out of nowhere, or when a screen shows 175 cm or 2003 for a user who never typed it.
---

# An input is a contract, not a best effort

Two failures have already cost this project real trust: a weight defaulted silently to 80.0 kg for a user at 141.4 kg (worth roughly 845 kcal/day of wrong targets), and Eastern-Arabic digits quietly failing to parse so a save button did nothing with no message. Both are the same bug: a value that cannot be read is treated as a value.

**Source.** Traps adapted from `maxrave-dev/kotlin-footguns` — `compose-screens-footguns/references/control-range-must-cover-stored-values.md` and `state-and-background-footguns/references/derive-the-flag-dont-store-and-correct-it.md`. The Arabic-digit and default findings are ours, read from this repo on 2026-12-19.

## The contract

- Every numeric field goes through one parsing entry point: `toDoubleOrNullAr()` / `toIntOrNullAr()` in `app/src/main/java/com/mohammad/sport/ui/Screens.kt`, which converts Eastern-Arabic digits and normalises the comma.
- A failed parse returns null, and null blocks the action with a visible reason. It never becomes `0.0`, `175.0`, `2003`, or today's date.
- A default exists only where a product decision put it, and the code says which decision in one line.
- A range (`valueRange`, `coerceIn`, a max-min check) is sized from every value the field can be handed: typed, imported from a backup, migrated from an older schema, or read from the 235-row food dataset.

## Traps

**`?: <literal>` on a user input.** A fallback turns "I did not understand you" into a plausible wrong number. Present in the onboarding form today: `birthYear = state.birthYear.toIntOrNullAr() ?: 2003` and `heightCm = state.heightCm.toDoubleOrNullAr() ?: 175.0` (`ui/Screens.kt:331-332`, the two lines inside `OnboardingScreen`'s `vm.saveProfile(...)` call). An empty form silently becomes a 2003 birth year and 175 cm, and every downstream calorie target inherits it.

**The wrong parser on the right screen.** `ui/screens/LogWorkoutScreen.kt:47` calls plain `toDoubleOrNull()` on the workout-minutes field while the rest of the app uses `toDoubleOrNullAr()`. Typing ٤٥ returns null, `canSaveWorkout` returns false, and the button does nothing — no error, no highlight. Any new field must reuse the existing entry point, not re-implement parsing.

**A fallback that looks like a valid answer.** `?: 0.0` for grams silently books a 0 kcal meal; `?: 0.0` for a percentage records "0% body fat" as data. Zero is a real value, so the fallback is invisible downstream.

**A range copied from the neighbouring control.** A slider or a max-check sized from the field next to it parks the thumb at the end while the readout shows a different number, and the first touch rewrites the stored value.

**Storing a derived guess and correcting it later.** A `remember { mutableStateOf(...) }` seeded with a guess and patched by a `LaunchedEffect` renders the guess first and never updates for a process that already saved it. Derive it from the state you already collect.

**Empty string treated as zero.** `"".toDoubleOrNullAr() ?: 0.0` and a deliberate `0` must not be the same path.

## Verifying it

```bash
# 1. Every silent fallback on a parsed input, with file and line
grep -rn 'toDoubleOrNullAr() ?:\|toIntOrNullAr() ?:' app/src/main --include=*.kt
# pass: each hit is either removed or has a one-line comment naming the product decision
```

```bash
# 2. Parsers that bypass the Arabic-digit entry point
grep -rln 'toDoubleOrNull()\|toIntOrNull()' app/src/main --include=*.kt
# pass: ui/ files do not appear; domain/ hits are documented as non-user input
```

```bash
# 3. The behaviour is pinned by a test, not by reading
gradle :app:testDebugUnitTest --no-daemon
# pass: a test name mentions the field and the Arabic input, and the count is in the PR body
```

When a hit is legitimate — a barcode, a machine field, a value already normalised upstream — write the reason on the line above it. An unannotated exception is indistinguishable from the bug.
