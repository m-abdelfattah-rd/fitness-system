---
name: performance-budget-sd680
description: Use before claiming the app is fast enough, after adding a heavy screen or animation, or when the app feels slow on the phone. Sets measurable budgets for a Snapdragon 680 device and names what to measure first.
---

# Performance budget for the target phone

## When to use
- A new screen, list, image set or animation.
- The app "feels slow" and someone wants to optimise something.
- Before a release: the budgets are part of done.
- Adding a dependency that touches rendering or startup.

**Not for**: ANR and crash triage (anr-and-crash-triage), or Compose recomposition theory (team/skills/jetpack-compose-performance).

## The state this skill exists to fix
The target device is a Huawei nova 9 SE: Snapdragon 680, EMUI 13, Android 12. The project's risk table says "weak performance on SD680" with the mitigation "no heavy graphics, WebP images, 480p video". No measurement exists: no startup trace, no frame timing, no memory reading from the phone. Claims about performance are currently design intentions.

## The rule
Each budget is a number measured on the phone or a device of the same class, recorded with the method and the date. A budget without a measurement is a wish, and a measurement on the host JVM is not a device measurement.

## Budgets to hold (start here, then tune with real numbers)
- **Cold start to first frame**: under 2.5 s on the phone, measured with `adb shell am start -W -n com.mohammad.sport/.MainActivity` and the `TotalTime` line.
- **Scrolling the diary and the food list**: no frame over 32 ms (2 frames at 60 Hz) in a 10-second scroll, measured with `dumpsys gfxinfo com.mohammad.sport framestats` or a macrobenchmark on a comparable device.
- **APK size**: keep the release APK under 30 MB (the debug APK was 25,095,603 bytes on 19 Dec; the release shrinks with R8 and arm64-only).
- **Memory**: no steady growth over five minutes of navigation; check `adb shell dumpsys meminfo com.mohammad.sport` before and after.
- **Video**: bundled mp4 at 480p, `VideoView` looping muted, no frame drops while scrolling elsewhere.

## Steps
1. Measure the baseline before changing anything, on the phone if it is reachable, otherwise on an emulator with the same API level and note the difference:
       adb shell am force-stop com.mohammad.sport
       adb shell am start -W -n com.mohammad.sport/.MainActivity
       adb shell dumpsys gfxinfo com.mohammad.sport reset
       # scroll the diary for 10 s
       adb shell dumpsys gfxinfo com.mohammad.sport
       adb shell dumpsys meminfo com.mohammad.sport | head -20
2. Write the numbers down with the device model and the commit. A baseline without a commit is not comparable later.
3. Make one change at a time, re-measure, and keep the change only if the number moved.
4. Look for the usual causes in this app before anything exotic: a whole list recomposing on every keystroke, images decoded at full size, a `Flow` collected without `collectAsStateWithLifecycle`, work on the main thread in `init`, and the 235-row catalog being mapped on each frame.
5. Prefer structural fixes to micro-optimisation: hoist state, key the list items, cache the parsed catalog, move parsing off the main thread.
6. Add a guard where a number can regress silently: a macrobenchmark module is the honest tool; if the project does not have one, a documented manual measurement in the release checklist is the minimum.
7. Record the result in the release notes: what was measured, on what device, before and after.

## Failure modes this prevents
- Optimising the wrong screen because nobody measured.
- A "fast" claim from a host-side benchmark that says nothing about the phone.
- An animation added for polish that drops frames on a 680.
- Memory growth over a session, invisible until the app is killed.

## Evidence required before done
- Baseline and after numbers, with the command that produced each.
- The device model and commit for each measurement.
- One sentence per change saying which number it moved.
- The release-notes line, if the change ships.

## Relation to the existing library
- Extends .github/skills/performance/android-performance-audit, .github/skills/performance/android-compose-performance and team/skills/jetpack-compose-performance: they cover profiling and recomposition; **this skill wins** on the budgets and the measurement protocol for this device class. Use theirs for the technique.
- Extends .github/skills/performance/android-macrobenchmark for setting up a benchmark module.
