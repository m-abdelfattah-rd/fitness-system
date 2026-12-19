---
name: compose-state-integrity
description: Use when writing or reviewing a ViewModel, a screen's state holder, or a Compose effect in this app — loading flags, one-shot messages, celebration or haptic effects, a value derived from data already collected. Covers conflation making write order a correctness question, deriving instead of storing a guess, and firing one-shot effects from the click rather than from a state edge. Reach for it when a spinner sits over loaded content, a toast fires by itself, a screen shows the state that was true one step ago, or an effect is swallowed on the first tap after returning to a screen.
---

# State is a claim about now; effects are things that happened once

Our screens split `UiState.kt` (state models), `Content.kt` (pure composables) and `Screens.kt` (a thin ViewModel wrapper). That split is good and this skill is how to keep it honest.

**Source.** Traps adapted from `maxrave-dev/kotlin-footguns`: `state-and-background-footguns/references/stateflow-conflation-inverts-state.md`, `derive-the-flag-dont-store-and-correct-it.md`, `compose-screens-footguns/references/event-not-state-edge-for-one-shot-effects.md`. Rewritten for `com.mohammad.sport`.

## Rules

- One write per event. A callback that sets `_state.value` twice publishes only the last write, and the last write is whichever branch ran last, not the one that was right.
- Anything that is a pure function of state already collected is derived at read time (`derivedStateOf` or a computed property). It is never stored and patched.
- A one-shot effect (haptic, toast, burst, sound) is fired from the click that caused it, judged before the toggle round-trips. It is never watched as a boolean edge.
- Collect state with `collectAsStateWithLifecycle()` in the wrapper, not inside `Content` composables.

## Traps

**A loading flag written twice in one callback.** Set `Loading` unconditionally, then `Ready` on one path, then let a canceller write `Loading` again: the screen keeps a spinner over content that is already there. Write the terminal state once, at the end of the event.

**A boolean stored with a guess and corrected a frame later.** `var x by rememberSaveable { mutableStateOf(true) }` plus a `LaunchedEffect` that copies a derived answer in: the first frame renders the guess, and editing the seed does nothing for a process that already saved the old value. Derive it instead.

**A one-shot effect watching state.** An effect keyed on a boolean fires on the false→true edge, which also happens when data arrives a beat later or when navigating to an already-marked record. The user gets a celebration they did not cause, and the first genuine tap after returning is swallowed.

**Two sources of truth for the same fact.** A `previousValue` variable next to the real state is a second truth that drifts. If you need to know what changed, compare against the value captured at the moment of the action.

**Collecting a `StateFlow` inside `Content.kt`.** The pure composable stops being pure and becomes untestable without a ViewModel, which is exactly what `ScreenshotTest.kt` relies on not happening.

## Verifying it

```bash
# 1. Effects that could be watching state edges
grep -rn 'LaunchedEffect' app/src/main --include=*.kt
# pass: each one either does setup work keyed on an identity, or is justified in a comment
```

```bash
# 2. Stored-and-patched state
grep -rn 'rememberSaveable { mutableStateOf' app/src/main --include=*.kt
# pass: no stored value that is a pure function of another collected state
```

```bash
# 3. Multiple writes to the same state holder in one function
grep -n '\.value =' app/src/main/java/com/mohammad/sport/ui/AppViewModel.kt
# pass: read the surrounding function; one write per event
```

```bash
# 4. The screens still render without a ViewModel
gradle :app:testDebugUnitTest --no-daemon
# pass: ScreenshotTest passes and the count is in the PR body
```
