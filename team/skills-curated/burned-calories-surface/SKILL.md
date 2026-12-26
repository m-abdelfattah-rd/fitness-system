---
name: burned-calories-surface
description: Use when putting exercise burn on screen, wiring ExerciseCalories into Today, Dashboard, Diary or Goals, or adding the workout logging entry point. Covers the budget hook, the burned line, net remaining, and the tests that prove the number reaches the UI.
---

# Burned calories on the surfaces

## When to use
- Working any of the handoffs #98 (budget hook), #99 (burned line on four surfaces), #100 (logging entry point), #101 (assistant answer).
- Changing `domain/ExerciseCalories.kt` or `repository.burnedToday(...)`.
- A user asks why the burn shows zero after logging a workout.

**Not for**: the nutrition target (domain-single-source-of-truth), or workout persistence itself (workout-logging-persistence).

## The state this skill exists to fix
`domain/ExerciseCalories.kt` exists with a MET table, a burn estimate and a net-remaining calculation, tested by `ExerciseCaloriesTest.kt` (including the finiteness guards: non-finite duration, weight or MET must produce a named missing, not a number). `AppViewModel.buildAssistantSnapshot()` already reads `repository.burnedToday(todayDate).first().totalKcal` inside a `runCatching`, and the comment in `ExerciseCalories.kt` says the budget hook "calls it there". But the four surfaces that should show the line have no burned line, and the logging entry point is not wired. So the model is on main, the number never reaches a screen a user reads, and a `runCatching` around it can turn a failure into a silent zero.

## The rule
One burn number per day, computed by `ExerciseCalories`, read through the repository, shown on every surface that shows a calorie budget, with the same rounding and the same missing-value behaviour. Net remaining is a derived value, never a second computation.

## Steps
1. Read what exists:
       sed -n '1,120p' app/src/main/java/com/mohammad/sport/domain/ExerciseCalories.kt
       grep -n "burnedToday\|totalKcal" app/src/main/java/com/mohammad/sport/data/repo/AppRepositories.kt app/src/main/java/com/mohammad/sport/ui/AppViewModel.kt
2. Fix the source of the day's burn first: `burnedToday(day)` must sum the day's logged sets through `ExerciseCalories`, with the MET lookup by exercise id, and return a result that distinguishes "no workouts" from "workouts with unknown duration or weight".
3. Decide the rounding once (whole kcal) and the display rule once (no burn line when there are no workouts, not "0 kcal burned").
4. Add the line to the four surfaces from one shared composable, so the four cannot drift:
       // ui/screens/… or ui/Content.kt
       BurnedLine(burned = state.burnedKcal, remaining = state.remainingKcal)
5. Net remaining: `target + burned - consumed`, computed in `domain/`, asserted in a unit test with a fixed set of inputs. Do not let each screen do its own arithmetic.
6. Wire the logging entry point (#100) so a logged workout actually lands: screen -> ViewModel -> `WorkoutRepository` -> `workoutDao`. Without this, the burn is always zero and the surfaces are decoration.
7. Replace the `runCatching { }.getOrNull()` in the snapshot with an explicit state, so a failure reads as "burn unavailable" rather than 0.
8. Test at the level that would catch the regression: one repository test (burnedToday over logged sets), one state test (net remaining), one UI assertion per surface that the line shows the same number.
9. Check the Arabic line: the number, the unit and the label must pass rtl-reading-order-test and arabic-numeral-format-contract.

## Failure modes this prevents
- A burn model that is tested and never called (the current state).
- Four screens each computing remaining differently.
- A workout logged but not persisted, so burn stays zero and nobody can tell why.
- NaN or infinite duration producing a burn number instead of a named missing (#111).

## Evidence required before done
- The four surfaces, each with the test or render showing the burned line.
- One unit test for net remaining with fixed inputs, quoted.
- A repository test asserting the day's burn from logged sets, with the row count.
- The missing-value behaviour, stated and tested.
- Run ids for the suite.

## Relation to the existing library
- Extends team/skills/fitness-nutrition (workout and macro reference): **this skill wins** on wiring burn into this app's screens. Use theirs for the physiological formulas.
- Extends team/skills/compose-state-integrity for the state that carries the number, and .github/skills/ui/android-ui-engineering for the component itself.
