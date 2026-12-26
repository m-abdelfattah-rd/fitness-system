---
name: domain-single-source-of-truth
description: Use when a number on a screen is computed anywhere other than the tested domain object, when two places compute the same value, or when a ViewModel re-derives totals. Makes one tested function the only source of every computed value and bans the silent-zero fallbacks that hide missing data.
---

# One source of truth per computed number

## When to use
- Adding or changing a computed value: calorie target, macros, day totals, burn, water goal, trends.
- Reviewing a screen or ViewModel that sums, multiplies or defaults nutrition numbers.
- Two code paths produce the same figure and you must pick one.
- Before reporting a nutrition number as correct.

**Not for**: the visual form of a number (arabic-numeral-format-contract), or state ownership in Compose (viewmodel-state-contract).

## The state this skill exists to fix
`domain/CalorieEngine.kt` is the tested implementation: `dailyTargets(...)` returns a sealed `TargetResult` (`Computed` or `Missing(reasons)`), and `dayTotals(...)` returns `DayTotals` including `entriesWithMissingValues`. It has 17 tests across `CalorieEngineTest.kt` (10) and `EnergyModelTest.kt` (7).

It has no production caller for targets. Instead, `ui/AppViewModel.kt` computes the same thing in five lines:

    fun computedTarget(p: ProfileEntity, weightKg: Double): Pair<Int, Macros> {
        val age = (Year.now().value - p.birthYear).coerceIn(12, 90)
        val bmr = Nutrition.bmrMifflin(p.sex, weightKg, p.heightCm, age)
        val tdee = Nutrition.tdee(bmr, p.activity)
        val target = p.targetKcalOverride?.toDouble() ?: Nutrition.baseTargetKcal(tdee, p.goal)
        return target.toInt() to Nutrition.macros(target, weightKg, p.goal)
    }

and `buildAssistantSnapshot()` recomputes the day's consumed kcal and macros inline, with `entry.proteinG ?: 0.0` on every macro and a bare `incomplete` flag that nothing downstream reads. `AppRepositories.dayNutrition(...)` (which does call `CalorieEngine.dayTotals`) is called only from tests: `DayNutritionTest.kt`, `CopyFoodTest.kt`, `ManualFoodTest.kt`, `UserCopy202Test.kt`.

So the app ships two implementations of the most important number in it, the tested one unused, the untested one on screen, with silent zeros where data is missing.

## The rule
Each computed value has exactly one implementation, in `domain/`, covered by tests, and every screen reads it through the repository or the ViewModel that calls it. A UI file never multiplies `kcal100 * grams / 100`. A missing input is `null` or a named `Missing`, never `0.0`.

## Steps
1. Map every computed value to its implementations:
       grep -rn "kcal100\|protein100\|carbs100\|fat100" app/src/main --include=*.kt | grep -v domain/
       grep -rn "?: 0\.0\|?: 0\b\|sumOf\|/ 100\.0" app/src/main/java/com/mohammad/sport/ui --include=*.kt
   Anything in `ui/` that does arithmetic on nutrition columns is a second implementation.
2. Pick the domain owner. For targets it is `CalorieEngine.dailyTargets`; for day totals it is `CalorieEngine.dayTotals` behind `AppRepositories.dayNutrition`. Write the choice in a comment at the call site, with the issue or PR that made it.
3. Replace the duplicate at the call site, and let the sealed result reach the UI:
       when (val r = CalorieEngine.dailyTargets(profile, weightKg, currentYear = year, isFastingDay = fasting)) {
           is TargetResult.Computed -> UiTarget(kcal = r.kcal, proteinG = r.proteinG, carbsG = r.carbsG, fatG = r.fatG)
           is TargetResult.Missing  -> UiTarget.Missing(r.reasons)   // the screen names what is missing
       }
4. Delete the old path in the same PR. A "kept for compatibility" second implementation is how this defect returns. If a caller cannot be migrated yet, it must call the domain function and not its own copy.
5. Ban the silent fallback: `?: 0.0` on a nutrition column becomes `?: continue` with the entry counted as incomplete, or a `null` that the UI renders as غير معروف. Grep the PR for `?: 0` before submitting.
6. Prove the wiring, not just the function: a Robolectric or repository test that goes through the UI-facing path and asserts the number the screen would show. `DayNutritionTest.kt` is the model: it asserts `repository.dayNutrition(day).first()`.
7. Add a guard test that fails when a duplicate appears: assert that `ui/` contains no reference to `kcal100`, `protein100`, `carbs100`, `fat100` (a simple source-scanning test, in the style of `NetworkPolicyTest.kt`).

## Failure modes this prevents
- A tested engine that never runs, while the screen shows an untested number (the current state).
- Macros silently added as zero for entries whose values are unknown, so the day reads complete when it is not.
- A fasting day or a missing weight producing a plausible-looking target instead of an explicit "not enough data".
- Two answers to "how many calories today" depending on which screen you open.

## Evidence required before done
- The list of duplicate call sites found, and the diff that removes each.
- Test counts before and after, with the new test names.
- The guard test (or its absence, stated as a follow-up) and its run id.
- One assertion showing the screen-facing path returns the domain value, quoted.

## Relation to the existing library
- Extends team/skills/compose-state-integrity (state ownership and effects in this app): **this skill wins** on where a computed number lives. Use theirs for state flow and one-shot effects.
- Extends .github/skills/process/android-clean-architecture and .github/skills/process/android-architecture-clean: they define layer boundaries in the abstract; this skill names the boundary this repo has already crossed, with the files.
