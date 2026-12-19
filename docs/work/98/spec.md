# #98 (P0-8) — the day's burn reaches TodayState and the assistant

**Slice:** one PR, `slice(98): burnedToday into TodayState and the assistant snapshot`

## Problem

`WorkoutRepository.burnedToday(date)` exists and is tested (#118), and `AppRepository` exposes
it, but nothing above it reads the value: `TodayState` has no burn field and
`AppViewModel.buildAssistantSnapshot` passes no `burnedKcal`, so the assistant answer added in
#126 never counts a burn and no surface can show it. The comment in the view model says as
much: "No workout-history accessor exists on main's AppRepository yet, so lastWorkout stays
null".

## Outcome

The burn for the selected day flows from the repository into `TodayState.burnedKcal` and into
`AssistantSnapshot.burnedKcal`, so the assistant answer counts it today and #99 has a field to
render instead of inventing one.

## Non-goals

- No visible change on Today, Dashboard, Diary or Goals — that is #99.
- No logging UI — that is #100.
- No change to the burn arithmetic (`ExerciseCalories`) or to the repository.

## Acceptance criteria

1. `TodayState` carries `burnedKcal: Int` (default 0), populated from `repository.burnedToday`
   for the selected day.
2. `AppViewModel.burnedTodayKcal` is a `StateFlow<Int>` that follows the selected day, not a
   one-shot read at construction.
3. `AppViewModel.buildAssistantSnapshot` sets `burnedKcal`, so `Assistant.answer(CALORIES, …)`
   counts it through the #126 path.
4. No existing screen changes its numbers: the burn is in state, and nothing renders it yet.

## Evidence

- This slice adds no behaviour of its own; the behaviour it enables is tested in #118
  (repository contract) and #126 (`caloriesLeftCountsBurned`). What it owes is that the value
  actually arrives: `burnedTodayKcal` is a flow over `today`, and the snapshot reads the same
  repository call for the same date.
- CI `android` green on the head: the three touched files compile and the existing suite,
  including `ScreenshotTest`'s Today renders, stays green.

## Rollback

Revert the commit: `TodayState.burnedKcal` disappears, the view model stops exposing the flow,
and the assistant snapshot goes back to no burn — which is exactly today's behaviour.
