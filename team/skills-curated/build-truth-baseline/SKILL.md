---
name: build-truth-baseline
description: Use at the start of any work session and before any "it builds" or "tests pass" claim: establishes the exact commands, versions and outputs that count as build truth for fitness-system, and records them so a later claim can be checked against them.
---

# Build truth baseline

## When to use
- Starting work in this repo after a gap, or on a fresh machine.
- Before reporting any of: "the build passes", "tests are green", "the APK is produced".
- When two sources disagree about the state of main.

**Not for**: deciding whether a gate can fail (see ci-gate-fail-closed), or writing new tests.

## What build truth means here
Four facts, each from a named command, each reproducible by someone else:
1. Unit and Robolectric tests: :app:testDebugUnitTest passes, with a test count.
2. Debug APK: :app:assembleDebug produces app/build/outputs/apk/debug/app-debug.apk.
3. Instrumented tests: :app:connectedDebugAndroidTest on an emulator, when the change touches UI or device paths.
4. The CI run that shows 1-3 on the merge result, by run id.

Nothing else counts. A file existing, a previous run being green, a screenshot from an earlier commit, or a Copilot summary are not build truth.

## The rule
Establish the baseline before changing code, and quote the baseline's numbers in the report. If the baseline is already red, say so and name the failing test before adding anything: a red baseline makes every later claim unprovable.

## Steps
1. Read the pins, do not assume them:
       cat settings.gradle.kts build.gradle.kts gradle.properties
       grep -nE 'compileSdk|minSdk|targetSdk|jvmTarget|compose-bom|room-|roborazzi|robolectric' app/build.gradle.kts
   Current pins: AGP 8.7.3, Kotlin 2.0.21, KSP 2.0.21-1.0.28, compileSdk and targetSdk 34, minSdk 26, JVM 17, Compose BOM 2024.10.01, Room 2.6.1, Roborazzi 1.32.2, Robolectric 4.13.
2. Run the host baseline in this order. The Robolectric SDK prep task is a real prerequisite: app/build.gradle.kts makes every Test task depend on it.
       ./gradlew :app:prepareRobolectricSdk --no-daemon
       test -s app/build/robolectric/preinstrumented/android-all-instrumented-14-robolectric-10818077-i6.jar
       ./gradlew :app:testDebugUnitTest --no-daemon --stacktrace
       ./gradlew :app:testDebugUnitTest --offline --rerun-tasks --no-daemon --stacktrace
   The second run with --offline --rerun-tasks is the honest one: it proves the tests need no network and that nothing passed from a cache.
3. Count the tests from the XML, not from the console summary:
       python3 - <<'PY'
       import glob,re
       t=f=e=s=0
       for p in glob.glob('app/build/test-results/testDebugUnitTest/*.xml'):
           h=open(p,encoding='utf-8').read(4000)
           m=re.search(r'tests="(\d+)".*?failures="(\d+)".*?errors="(\d+)".*?skipped="(\d+)"',h,re.S)
           if m:
               t+=int(m.group(1)); f+=int(m.group(2)); e+=int(m.group(3)); s+=int(m.group(4))
       print(f"tests={t} failures={f} errors={e} skipped={s}")
       PY
4. Build the artifact and record its size:
       ./gradlew :app:assembleDebug --no-daemon
       ls -l app/build/outputs/apk/debug/app-debug.apk
5. Record the baseline in the PR or report as: command, version pins, tests=... failures=... errors=..., APK bytes, and the CI run id that reproduces it.
6. If the baseline is red, stop and name the failing test file and the assertion message. Do not fix forward in the same commit as a feature.

## Failure modes this prevents
- Reporting "tests pass" from a run that skipped the task (UP-TO-DATE) or from an earlier commit.
- A green local run that only passes because the network was available; the --offline pass exists to catch that.
- Claiming an APK exists without a size, while assembleDebug wrote nothing.
- Treating a Roborazzi record run as a passing test run (see roborazzi-verify-not-record).

## Evidence required before done
- The four command lines and their exit status.
- tests=... failures=... errors=... skipped=... from the XML, plus the number of XML files read.
- APK path and byte size.
- The CI run id and job name, when the claim is about CI.

## Relation to the existing library
- Extends .github/skills/testing/android-build-verification and .github/skills/testing/android-test-strategy: **this skill wins** on which commands produce truth in this repo and how to count them. Use theirs for choosing test layers.
- Extends team/skills/agent-evidence-bundle (evidence before claiming done): this skill is the build half of that bundle; theirs stays authoritative for log reading and experiment design.
