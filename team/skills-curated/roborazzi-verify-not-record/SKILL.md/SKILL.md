---
name: roborazzi-verify-not-record
description: Use when a Roborazzi screenshot test is expected to catch a visual change, when baselines must be committed, or when a UI diff passed CI. Turns record-mode capture into a verifying gate with committed baselines and diff artifacts.
---

# Roborazzi: verify, do not just record

## When to use
- A screenshot test is supposed to protect a screen from silent visual change.
- A UI change touched padding, colour, font or layout and CI stayed green.
- You are adding a Roborazzi render for a new screen.
- Before a release: the visual set must be verified, not regenerated.

**Not for**: device screenshots (device-capture-budget), RTL layout order assertions (rtl-reading-order-test).

## The state this skill exists to fix
app/build.gradle.kts, in testOptions:

    all { it.systemProperty("roborazzi.test.record", "true") }

Every JVM test run therefore **records**. A render test that would fail on a changed pixel instead rewrites the image and passes. The suite in app/src/test (ScreenRendersTest.kt, ScreenshotTest.kt, and the captures that fill docs/ui/captures/render/) is a capture harness, not a visual gate. That is why the project can change a theme shell and have renders "pass" while screens lose their empty states (finding F-17).

## The rule
Recording is a deliberate, reviewable act with its own commit. Verification is what runs on every push and pull request. A baseline image changes only in a commit whose message says which screen changed and why, and the diff is visible in the PR.

## Steps
1. Stop recording by default. In app/build.gradle.kts replace the unconditional property with one that only records when asked:
       tasks.withType<Test>().configureEach {
           val record = providers.gradleProperty("recordScreens").isPresent
           systemProperty("roborazzi.test.record", record.toString())
           systemProperty("roborazzi.test.verify", (!record).toString())
       }
2. Apply the Roborazzi Gradle plugin so the verify and record tasks exist, and confirm the coordinates against the pinned version (1.32.2 today):
       plugins { id("io.github.takahirom.roborazzi") version "1.32.2" }
   Then ./gradlew :app:recordRoborazziDebug and ./gradlew :app:verifyRoborazziDebug are the two verbs. If you keep the library-only setup, the system properties above still work; name the tasks in the README so nobody guesses.
3. Commit the baselines. Decide the directory once (Roborazzi's default output directory under the test source set, or an explicit roborazzi.outputDir), commit it, and make sure .gitignore does not swallow it. A baseline that lives only in CI is not a baseline.
4. Record once, deliberately, and review the images:
       ./gradlew :app:recordRoborazziDebug -PrecordScreens
       git status --short app/src/test
       # open the changed PNGs and look at them before committing
5. Verify on every run:
       ./gradlew :app:verifyRoborazziDebug
   A changed pixel must fail the task. If it does not, the property is not reaching the test JVM: print it from a test (System.getProperty("roborazzi.test.verify")) and check.
6. Make the failure useful: upload the diff images as an artifact with if: always() and if-no-files-found: error, and point the step summary at them. A red build with no diff image costs another run to diagnose.
7. Cover the states that matter, not every pixel: empty, loading, error, offline, and the two RTL lines from rtl-reading-order-test. A render for a state nobody can reach is noise.
8. Gate the count: a test that silently stops capturing is worse than no test. Assert the number of produced images against a constant, as android.yml does for device PNGs.

## Failure modes this prevents
- A theme change that removes empty states and passes, because the baseline was rewritten by the same run.
- Screenshots that exist in CI but never in the repo, so no one can diff them.
- "Screenshot tests pass" meaning "screenshots were taken".
- A render suite that quietly stops rendering one screen after a rename.

## Evidence required before done
- The Gradle diff that removes unconditional record, quoted.
- ./gradlew :app:verifyRoborazziDebug green, with the task name and run id.
- One deliberately changed pixel, the red verify run id, and the diff artifact name.
- The baseline directory path and the number of committed images.
- The red-proof line recorded next to the gate (gate-red-proof).

## Relation to the existing library
- Extends team/skills/roborazzi, team/skills/android-screenshot-testing and .github/skills/testing/android-screenshot-testing: they cover setup, captureRoboImage and CI wiring in general; **this skill wins** on the record-versus-verify decision for this repo and on the exact property that currently defeats it. Use theirs for API details of the version in use.
- Extends team/skills/compose-ui-testing-patterns for assertions beyond pixels.
