---
name: device-capture-budget
description: Use when deciding which screens earn a real device screenshot, when a capture harness is expensive or flaky, or when someone asks for full device coverage. Allocates captures by risk instead of by screen count, so a 30-screen run does not stall at one frame.
---

# Device capture budget: which screens earn a capture

## When to use
- Planning visual evidence for a release.
- The capture harness is slow, flaky, or stopped working.
- Someone asks for "a screenshot of every screen on the device".
- After a device run produced fewer frames than expected.

**Not for**: the render harness itself (rtl-render-matrix, roborazzi-verify-not-record), or the install proof (device-install-proof).

## The state this skill exists to fix
`docs/ui/captures/README.md` records the truth: 24 renders from the `android` workflow, and **1 of 30** device rows captured (`tab-launch`). The rest read "not captured: harness label matching unresolved". Three fixes went in (#83 reading the dump with `adb exec-out cat`, #84 forcing a UTF-8 locale, #85 passing the label through a file) and the Arabic label comparison still missed. The team stopped there on cost, which was the right call made without a rule: the rule is what was missing.

## The rule
A device capture is bought only where a render cannot answer the question. Renders are free and cover layout, text and state. Device captures are expensive and cover four things only: first launch on real hardware, real touch input, real rendering (font, GPU), and real device data (a real database, a real sensor). Budget one capture per risk class, not one per screen.

## Steps
1. State the risk classes this app actually has, and give each a capture:
   - **first launch on a clean install** (onboarding, no database): 1 capture
   - **the dashboard with a real logged day**: 1 capture
   - **the busiest list** (diary or food search with results): 1 capture
   - **the numeric keypad and an Arabic number entry**: 1 capture
   - **video playback offline** (airplane mode): 1 capture, already covered by `ExercisePlaybackTest`
   - **a dialog with Arabic text and a number** (water amount, fasting end): 1 capture
   That is six, and each answers a question a render cannot.
2. Everything else stays a render. If a screen is only in the device set for completeness, drop it: completeness is what made 30 rows look reasonable and 1 row real.
3. Fix the harness by removing the fragile part, not by adding retries. The label comparison is the fragile part: prefer stable test tags over Arabic text for tapping, and keep label matching only where a human would look at the label. `ScreenTourTest.kt` already drives the app through Compose; a UIAutomator dump plus Arabic string comparison is the least reliable of the options.
4. Make the harness fail closed on a count, not on a per-frame match: `MIN_PNGS=6`, and a report line per class saying captured or missed with a reason (ci-gate-fail-closed).
5. Keep the cost visible: record the run's wall-clock time and the number of frames in the captures README, so the next person knows what a device run costs before adding a class.
6. Never let a device capture become the only evidence for behaviour: pair it with the render and the test that assert the same thing.

## Failure modes this prevents
- A harness that spends 40 minutes to produce one frame and calls the rest "unresolved" (the current state).
- Coverage theatre: 30 rows, 1 real frame, and a README that has to explain itself.
- A fragile Arabic-label tap that breaks on every string change.
- Device runs dropped entirely because the budget was never defined.

## Evidence required before done
- The capture plan: one line per risk class, with the screen and what it proves.
- The count gate value and the red proof of it.
- The run's frame count and wall-clock time, in the captures README.
- A statement of which screens were deliberately left to renders.

## Relation to the existing library
- Extends .github/skills/testing/android-emulator-automation, .github/skills/other/android-adb-terminal and .github/skills/testing/android-maestro-e2e: they cover automation mechanics; **this skill wins** on which screens deserve a device frame and what to do when the harness is expensive. Use theirs for the mechanics you keep.
- Extends team/skills/android-screenshot-testing for the render side of the same decision.
