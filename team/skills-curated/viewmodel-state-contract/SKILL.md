---
name: viewmodel-state-contract
description: Use when writing or reviewing AppViewModel, UiState or any screen state holder in fitness-system: keeps one state object per screen, forbids defaults invented in the ViewModel, and makes loading, empty, error and missing-data states distinguishable.
---

# ViewModel state contract

## When to use
- Adding a screen, a field to `UiState.kt`, or a function to `AppViewModel.kt`.
- A screen shows a plausible number when it should say "not enough data".
- Reviewing a ViewModel that catches exceptions and keeps going.

**Not for**: where a computed value lives (domain-single-source-of-truth), or Compose recomposition (the third-party Compose skills).

## The state this skill exists to fix
`ui/AppViewModel.kt` holds `profileLoad`, `meals`, `foods`, `weights`, `today`, `assistantState` and more, and several paths swallow problems:
- `buildAssistantSnapshot()` wraps the target computation in `runCatching { ... }.getOrNull()`, so a failure is indistinguishable from "no profile".
- `refreshAssistantSnapshot()` catches `Exception` and keeps the last snapshot: correct policy, but nothing records that it happened.
- `computedTarget` coerces age into `12..90` and never reports that it did.
- Macros fall back to `0.0` per entry.

The UI cannot tell "the user has no weight yet" from "the calculation threw" from "the value is zero".

## The rule
One state type per screen, with an explicit branch for every condition the user can see: loading, empty, missing-input, error, and ready. A ViewModel never invents a value and never hides a failure; it maps a failure to a state the UI names.

## Steps
1. Read the current shape before adding to it:
       sed -n '1,80p' app/src/main/java/com/mohammad/sport/ui/UiState.kt
       grep -nE 'runCatching|catch \(|getOrNull|\?: 0|coerceIn' app/src/main/java/com/mohammad/sport/ui/AppViewModel.kt
2. Model the missing cases as types, not as nulls in a pair:
       sealed interface TargetState {
           data object Loading : TargetState
           data class Missing(val reasons: Set<CalorieEngine.MissingInput>) : TargetState
           data class Ready(val kcal: Int, val macros: Macros) : TargetState
           data class Failed(val message: String) : TargetState
       }
3. Replace `runCatching { }.getOrNull()` with `runCatching { }.fold(onSuccess = { ... }, onFailure = { TargetState.Failed(it.message ?: "حساب غير متاح") })`. A caught exception that becomes a silent null is a lie the screen repeats.
4. Keep pure content composables pure: `ui/Content.kt` takes state, `ui/Screens.kt` wires the ViewModel. New screens follow the same split (the project adopted it on 17 Dec for exactly this reason). A content composable never reads a ViewModel.
5. One-shot effects come from the event that caused them, not from observing derived state (that is `compose-state-integrity`'s subject; this skill only insists the effect has an event).
6. Test the state mapping, not the composable: a JVM test that constructs the ViewModel's state function and asserts `Missing(reasons)` for a profile without weight, and `Failed` when the repository throws.
7. Check the screen can render each branch: one Roborazzi render per branch (see roborazzi-verify-not-record for how to keep them honest).

## Failure modes this prevents
- A dashboard showing 1,600 kcal for a user who never entered a weight.
- A crash inside a calculation turning into a blank card with no explanation.
- A silent `coerceIn` changing an age and therefore a target, with no record.
- Tests that pass because they assert the happy branch the ViewModel was built around.

## Evidence required before done
- The state type before and after, quoted.
- Every `runCatching`/`getOrNull`/`?: 0` the PR removes, listed.
- A test per branch with its name, and the test count delta.
- The render or screenshot for each branch, or a note that the branch is not yet reachable.

## Relation to the existing library
- Extends team/skills/compose-state-integrity and team/skills/compose-state-hoisting: they own state ownership and hoisting in this app; **this skill wins** on what the state must contain (missing and failed as first-class), and it names the current offenders. Use theirs for hoisting decisions.
- Extends .github/skills/ui/android-state-management and .github/skills/ui/android-compose-state-effects for the general patterns.
