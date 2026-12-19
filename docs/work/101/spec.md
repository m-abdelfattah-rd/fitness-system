# #101 (P0-11) — burned calories in the assistant's calories answer

**Slice:** one PR, `slice(101): assistant counts burned calories`
**Priority:** P0 (the answer under-states what he can still eat on a training day)

## Problem

`Assistant.answer(CALORIES, …)` computes `left = targetKcal - consumedKcal`. Exercise is
already modelled (`ExerciseCalories.netRemainingKcal` does `target - eaten + burned`), so the
assistant contradicts the rest of the app on any day with a workout: it tells him he has less
room than he does. The handoff in #101 carries the exact change from PR #77, which was trimmed
to the model file only.

## Outcome

The calories answer counts burned calories, names the burned amount on its own line, and the
incomplete-data flag stays the last argument so the screen's existing check is untouched.

## Non-goals

- No wiring into `TodayState` — that is #98 (`burnedToday` flow, `logWorkout`,
  `TodayState.burnedKcal`). Until it lands, callers pass no `burnedKcal` and the answer is
  exactly what it is today: this slice is the assistant half of the stack.
- No change to `ExerciseCalories`, no UI restyle, no new screen.

## Acceptance criteria

1. `burnedKcal = 300` on consumed 1500 / target 2200 gives `assistant_calories_left` with
   remaining `1000` and burned `300` in args[3].
2. The incomplete flag stays the last argument (`a.last() == "1"` when set).
3. With no burn the answer is unchanged: remaining `700`, burned `0`.
4. `AssistantScreen` appends `assistant_calories_burned` only when args[3] > 0, and the string
   carries `%1$s` so the number actually prints.

## Evidence

- `AssistantTest`: `caloriesLeftCountsBurned`, `burnedKeepsTheIncompleteFlagLast`,
  `noBurnKeepsTheOldAnswer`, plus the four tests already there.
- The string before this slice is `<string name="assistant_calories_burned">اتحرق</string>` —
  no format argument, so the screen's `getString(id, burned)` would print a bare word.
- CI `android` green on the head.

## Rollback

Revert the commit: `burnedKcal` disappears from the snapshot, the answer returns to
`target - consumed`, and the extra screen line never renders.
