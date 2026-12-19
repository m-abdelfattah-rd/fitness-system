# #100 (P0-10) — plan

## Files (4 code + 1 test + the spec pair)

| # | File | Change |
|---|---|---|
| 1 | `ui/screens/LogWorkoutScreen.kt` (new) | the screen: exercise list, three intensity chips, minutes field, save button; `canSaveWorkout` guard |
| 2 | `ui/Exercises.kt` | `onLogWorkout` parameter with a `{}` default, button tagged `exercise-log-button` |
| 3 | `ui/Screens.kt` | `"exercises"` passes the callback, new `"log-workout"` route |
| 4 | `ui/AppViewModel.kt` | `logWorkout(...)` delegating to the repository for the selected day |
| 5 | `test/LogWorkoutTest.kt` (new) | the guard |

## Order of work

1. The guard and its test (red: `canSaveWorkout` does not exist).
2. The screen, using the same catalog-loading pattern as the library.
3. The entry button and the route.
4. The view-model call.
5. Push, CI, review, merge.

## Why the guard is a separate function

Compose needs a device to test; a pure function does not. The only decision the screen makes
that can be wrong is "may this be saved", so that is the part with a test.

## Risks

- **The library screen is shared with #123.** This slice adds a button to the same file; it is
  written on top of the merged chips so it does not revert them.
- **A very long duration is accepted up to 600 minutes** because a long hike is a workout; the
  cut-off is a sanity bound, not a policy.
