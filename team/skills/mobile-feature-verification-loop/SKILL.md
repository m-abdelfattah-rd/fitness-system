---
name: mobile-feature-verification-loop
description: Use when a change in this app has to be proven working before anyone reports it done — a new screen, a save button, a flow, or any claim of "fixed", "works", or "done" on a user-visible change. Walks spec line, failing test first, compile, device proof through the accessibility tree, evidence bundle, and the review gate. Reach for it when the only evidence is a screenshot, when the tests are green but the button does nothing on the phone, or before opening a PR for anything a person can see.
---

# The feature loop: spec, failing test, compile, device proof, gate

Our stack: `fitness-system`, package `com.mohammad.sport`, Kotlin + Compose, offline-first, Arabic-first, no Google Play Services. A change is not done because it compiles, and it is not done because Roborazzi produced a PNG.

**Source.** The device half of this loop is adapted from `mobile-next/mobile-mcp` (Apache-2.0), README and `docs/mobilewright-ci.md`; the ordering rules are from `maxrave-dev/kotlin-footguns` (`engineering-method-footguns`, `footgun-scan`). Rewritten for this repo; no file copied.

## The loop

1. **One acceptance line, written before code.** "Typing ٤٥ minutes and pressing حفظ adds a workout of 45 minutes to اليوم." If you cannot write it as something a person can see, it is not ready to build.
2. **The failing test first.** Pure logic in `app/src/test` (JUnit + Robolectric): `gradle :app:testDebugUnitTest --no-daemon`. Watch it fail for the right reason, then make it pass.
3. **Compile the app, not only the tests.** `gradle :app:assembleDebug --no-daemon`. Record the APK SHA-256; that number is the build's name for the rest of the loop.
4. **Install that exact APK and clear app data before judging.** A fix seen on a dirty install is not a fix: a saved flag, a warm ViewModel or an old row can carry the old behaviour.
5. **Drive the flow through the accessibility tree, not by tapping pixels.** List elements, act by element ref, assert the screen's text after the action. Screenshots are the fallback for things the tree cannot express (canvas, video frame, custom drawing), not the primary evidence.
6. **Collect the logcat for the same flow.** A screenshot does not say the coroutine did not throw.
7. **Write the flow down.** Same day, as a Maestro flow or a Compose test, with role/text locators — not coordinates. An agent session is not a test: it costs tokens every run and takes a different path each time.
8. **The review gate.** PR body carries: the acceptance line, test counts, APK SHA-256, device model + Android version, the element-tree or logcat excerpt, and the link to the written-down flow.

## Traps

**A green `ScreenshotTest` as the proof.** `app/src/test/java/com/mohammad/sport/ScreenshotTest.kt` renders screens; it cannot press a button. A screen can render perfectly while `canSaveWorkout` returns false and the save does nothing — that exact shape shipped here.

**Judging on a warm install.** Clearing app data is part of the test, not housekeeping. Onboarding, defaults and first-run flags only show their real behaviour on a clean install.

**A host test standing in for the device.** Robolectric/Roborazzi prove the composable's logic and pixels. They do not prove the installed APK on the phone: IME behaviour with Eastern-Arabic digits, RTL measurement, font fallback, and a runtime without Google Play Services.

**Evidence that names no build.** "Tested on my phone" with no SHA-256 cannot be reproduced or compared. The APK hash is the identity of what you looked at.

**Leaving the proof in the agent transcript.** If the only record of a working flow is a chat log, the next person re-explores it from zero. Write it down as a test file in the same commit.

**Skipping step 2 because the UI is "obvious".** The failing test is what tells you the feature was missing rather than the screen merely rendering.

## Verifying it

Run these in the repo root; each has a stated pass condition.

```bash
# 1. There is a device/emulator target to prove anything on
adb devices            # at least one device in "device" state, or say in the PR that there is none
```

```bash
# 2. The flow is written down, not only explored
find app/src/androidTest app/src/test -name '*Test.kt' | wc -l    # count that goes in the PR body
grep -rn "onNodeWithText\|onNodeWithTag" app/src/test --include=*.kt | wc -l
```

```bash
# 3. The last CI run is green on the merge result, not just the branch
gh run list --limit 5 --json displayTitle,headSha,conclusion,workflowName
```

```bash
# 4. Screenshots exist as files, not as claims
find app/build/outputs/roborazzi -name '*.png' 2>/dev/null | wc -l
```

Pass conditions: a device or an explicit "no device available" line; a test file path for the flow; a CI run whose conclusion is `success` on the head SHA you report; a PNG count above zero whenever the PR claims screenshots.
