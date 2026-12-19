# #101 (P0-11) — plan

## Files (4 code/resources + the spec pair)

| # | File | Change |
|---|---|---|
| 1 | `app/src/main/java/com/mohammad/sport/domain/Assistant.kt` | `AssistantSnapshot.burnedKcal: Int? = null`; CALORIES branch adds burn and puts it in args[3] |
| 2 | `app/src/main/java/com/mohammad/sport/ui/AssistantScreen.kt` | append `assistant_calories_burned` when args[3] > 0, before the incomplete line |
| 3 | `app/src/main/res/values/strings_assistant.xml` | `assistant_calories_burned` gains `%1$s` |
| 4 | `app/src/test/java/com/mohammad/sport/AssistantTest.kt` | three tests: burn counted, flag stays last, no-burn unchanged |

## Order of work

1. Three tests in `AssistantTest` (red: `burnedKcal` does not exist on the snapshot).
2. `burnedKcal` + the CALORIES arithmetic.
3. The screen line and the string format.
4. Push, CI, review, merge.

## The test that proves each criterion

| Criterion | Test |
|---|---|
| 1 | `caloriesLeftCountsBurned` |
| 2 | `burnedKeepsTheIncompleteFlagLast` |
| 3 | `noBurnKeepsTheOldAnswer` |
| 4 | the string diff plus `AssistantScreen`'s `burned > 0` guard; a UI assertion is not possible until #98 supplies a real value |

## Risks

- **The slice is invisible until #98 lands.** Stated in the spec and the PR body so nobody
  reads it as shipped behaviour on the Today screen.
- **args[3] is positional.** The issue fixes that order deliberately; the last-argument flag
  keeps the existing check working.
