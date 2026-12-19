# #100 (P0-10) — log a workout from the exercise library

**Slice:** one PR, `slice(100): log-workout entry point, screen and route`

## Problem

`WorkoutRepository.log` and `AppRepository.logWorkout` exist and are tested (#118), but nothing
in the UI calls them: there is no entry point in the exercise library, no screen to pick an
exercise, an intensity and a duration, and no route to such a screen. The feature is
unreachable, so no burn can ever be recorded from the phone.

## Outcome

A button in the exercise library opens a log screen: pick an exercise from the offline catalog,
pick one of three intensities, type the minutes, save. The entry saves through the view model
into the repository for the selected day, and the day's burn then flows through #98's hook.

## Non-goals

- No burned line on Today/Dashboard/Diary/Goals (#99) — this slice is independent of it.
- No editing or deleting a logged workout.
- No new dependency, no network, no schema change.

## Acceptance criteria

1. `canSaveWorkout(minutes, exerciseId)` is true only with an exercise selected and a duration
   between 0 and 600 minutes; unreadable text and an empty selection are false.
2. The library shows a button tagged `exercise-log-button` that calls `onLogWorkout`; the
   screen keeps its old signature by defaulting the callback to `{}`.
3. The `log-workout` route renders `LogWorkoutScreen(vm)` and its back action returns to
   `exercises`.
4. Saving calls `AppViewModel.logWorkout(exerciseId, category, level, minutes)`, which logs
   against the selected day.
5. `LogWorkoutTest` covers the guard: no exercise, unreadable minutes, zero, a real session,
   and over 600.

## Evidence

- `LogWorkoutTest`: four test methods, five assertions.
- CI `android` green on the head; `ScreenRendersTest`/`ScreenshotTest` still render the
  library, which now carries one extra button.
- Byte-identical check of every pushed file against the contents API.

## Rollback

Revert the commit: the button, the screen, the route and the view-model call disappear and the
library renders exactly as it does today.
