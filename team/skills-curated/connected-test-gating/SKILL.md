---
name: connected-test-gating
description: Use when adding or repairing instrumented tests in fitness-system, when a connectedDebugAndroidTest run must be trusted, or when a device test flakes. Covers emulator boot preconditions, per-class runs, artifact collection and how the exit status reaches the job.
---

# Instrumented tests that gate

## When to use
- Adding a test under app/src/androidTest/.
- A connected run passed but the screen it tests was never reached.
- A device test fails intermittently and someone proposes retrying.
- Wiring an emulator job for a new workflow.

**Not for**: host-side tests (build-truth-baseline), screenshot baselines (roborazzi-verify-not-record), or the phone install (device-install-proof).

## The rule
An instrumented run counts only when: the emulator booted (sys.boot_completed=1), the app was installed fresh when first-run behaviour matters, the test class ran by name, the per-test XML exists, and the step's exit status is the run's status. Anything less is a smoke test that may have tested nothing.

## Steps
1. Read the model that already works: .github/workflows/android.yml, step "Real Android device proof". It creates its own AVD, asserts test -c /dev/kvm, waits for sys.boot_completed, turns the network off, runs one class at a time with -Pandroid.testInstrumentationRunnerArguments.class=..., copies app/build/outputs/androidTest-results/connected/, verifies each PNG with file -b | grep -q '^PNG image data', sets status=1 on any miss, and ends with exit "$status".
2. Boot the emulator the same way in any new job: -no-window -no-audio -no-snapshot -no-boot-anim -gpu swiftshader_indirect -memory 2048 -cores 2, then timeout 420 adb wait-for-device and a bounded loop on getprop sys.boot_completed. A job that starts Gradle before boot completes fails for a reason that has nothing to do with the app.
3. Install from scratch when the test asserts first-run behaviour: adb uninstall com.mohammad.sport.test || true and adb uninstall com.mohammad.sport || true before the run. FixDeviceProofTest depends on this.
4. Run one class per Gradle invocation and keep the status:
       status=0
       gradle :app:connectedDebugAndroidTest --no-daemon --stacktrace \
         -Pandroid.testInstrumentationRunnerArguments.class=com.mohammad.sport.ScreenTourTest \
         -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true || status=$?
5. Read the XML, do not trust the console: app/build/outputs/androidTest-results/connected/**/*.xml carries tests, failures, errors and skipped. Assert the expected test count so a class that silently ran zero tests is visible.
6. Treat flake as a defect with a name: record the failing test method and the logcat line, then either fix the synchronisation (waitUntil, composeTestRule.waitForIdle) or delete the test with a reason. Do not add a retry loop: a retried pass is a claim you cannot check.
7. Pass the status to the job: exit "$status" in the same step, or write it to $GITHUB_OUTPUT and have the next step test "$status" = 0. exit 0 after capturing the status is the defect screen-tour.yml has today.
8. Keep the artifacts: app/build/outputs/androidTest-results/connected/**/*.xml, logcat, and any PNG the test wrote under files/android-test-artifacts/. Upload with if: always() and if-no-files-found: error.

## Failure modes this prevents
- A tour that reports PASS while three screens failed to render, because the status was discarded.
- A test class that ran zero tests (filter typo) and passed.
- An emulator that never booted, producing "no tests found" that reads as success.
- Retry loops turning a real race into an intermittent green.

## Evidence required before done
- The run id, the class name, and the XML counts (tests, failures, errors, skipped).
- Proof the emulator booted (the sys.boot_completed check in the log).
- For a new gate: the red run where the class fails (gate-red-proof).
- The artifact names uploaded by the job.

## Relation to the existing library
- Extends .github/skills/testing/android-device-testing, .github/skills/testing/android-e2e-verification and .github/skills/other/android-adb-terminal: they cover device testing patterns and ADB; **this skill wins** on gating and on the failure modes this repo has already hit. Use theirs for UIAutomator and Maestro specifics.
- Extends team/skills/setting-up-host-vs-device-tests for the choice of layer (note: that skill's internal links are broken; see broken-reference-audit).
