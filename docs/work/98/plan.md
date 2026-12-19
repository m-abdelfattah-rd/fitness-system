# #98 (P0-8) — plan

## Files (3 code + the spec pair)

| # | File | Change |
|---|---|---|
| 1 | `app/src/main/java/com/mohammad/sport/ui/UiState.kt` | `TodayState.burnedKcal: Int = 0` |
| 2 | `app/src/main/java/com/mohammad/sport/ui/AppViewModel.kt` | `burnedTodayKcal: StateFlow<Int>` over `today`; `burnedKcal` in `buildAssistantSnapshot` |
| 3 | `app/src/main/java/com/mohammad/sport/ui/Screens.kt` | `rememberTodayState` collects the flow and passes it |

## Order of work

1. Field on `TodayState` (the surface every later slice reads).
2. The flow in the view model, keyed on `today` so it follows the selected day.
3. The snapshot line, so #126's answer starts counting.
4. Push, CI, review, merge.

## Why no new test

The slice adds no behaviour a test could fail on: it moves an already-tested value
(`burnedToday`, #118) into a state object and a snapshot field whose arithmetic is already
covered (#126). The visible assertion belongs to #99, which renders the line. Writing a test
that asserts "nothing changed on screen" would be a test of the absence of a feature.

## Risks

- **Two reads of the same day.** `burnedTodayKcal` and `buildAssistantSnapshot` each call
  `repository.burnedToday(date)`. They agree because both take the date from the same source;
  if that ever diverges, the assistant and the screen would disagree, so #99 should render from
  `TodayState.burnedKcal` and not re-read.
- **`unknownEntries` is dropped.** The flow exposes only `totalKcal`; an entry with no weight
  contributes zero, which is what #118's contract says. #99 may want the count for a "some
  workouts not counted" note.
