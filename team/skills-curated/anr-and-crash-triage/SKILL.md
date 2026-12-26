---
name: anr-and-crash-triage
description: Use when the app freezes, crashes or is killed, and when reading a logcat buffer from CI or the phone. Separates a crash from an ANR from an OOM kill, and turns the buffer into one named cause with a file and line.
---

# ANR and crash triage

## When to use
- A device run produced a crash buffer or a fatal line.
- The app freezes on the phone and the user reports it.
- `apk-proof` or `android.yml` collected `crash-buffer.txt` or `fatal.txt`.
- A release build behaves differently from a debug build.

**Not for**: slow frames without a freeze (performance-budget-sd680), or CI failures that are not crashes (docs/swarm/skills/read-ci.SKILL.md).

## The state this skill exists to fix
Both device workflows already collect the right files: `apk-proof.yml` writes `adb logcat -d -b crash > "$ev/crash-buffer.txt"` and greps `FATAL EXCEPTION|AndroidRuntime|ANR in com.mohammad.sport` into `fatal.txt`; `android.yml` writes `logcat-SPORT_DEVICE_PROOF.txt`. What is missing is the step after collection: the files are uploaded and nobody reads them as a gate, and `|| true` on the grep means an empty result and a full crash both look the same.

## The rule
One buffer, one cause, one file and line, one reproduction. A triage that ends with "flaky" or "probably the emulator" has not finished.

## Steps
1. Read the three buffers in order, and label what you have:
       adb logcat -d -b crash | head -60            # crash buffer: FATAL EXCEPTION + stack
       adb logcat -d | grep -nE 'ANR in com.mohammad.sport|Reason:' # ANR reason line
       adb shell dumpsys dropbox --print data_app_anr | head -80   # ANR traces if present
       adb shell dumpsys meminfo com.mohammad.sport | head -15     # OOM / low memory kill
2. Classify:
   - **crash**: `FATAL EXCEPTION` with a stack trace and a top frame in `com.mohammad.sport`.
   - **ANR**: `ANR in com.mohammad.sport` with `Reason:` (input dispatching, broadcast, service) and a main-thread stack.
   - **OOM kill**: no stack, the process disappears, `meminfo` or the kernel log shows a kill.
   - **not ours**: a stack that starts in the framework or the emulator.
3. For a crash, open the top app frame's file and line. In this codebase the usual suspects are: a Room query on the main thread, a null from a DAO, a `require` in `Backup.restore`, and a Compose state read after disposal.
4. For an ANR, find what the main thread was doing: a blocking disk or DB call, a `runBlocking`, a network call outside `NetworkGate`, or a Compose layout that loops. The main-thread stack names the file.
5. Write the reproduction before the fix: the screen, the sequence, the device state (airplane mode, fresh install). If you cannot reproduce, say which evidence you would need.
6. Fix the cause, then add the test that would have caught it: a Robolectric test for a main-thread DB call is possible with a strict-mode style assertion; an ANR needs a device test or a code-level guarantee (no blocking call in a composable or a ViewModel `init`).
7. Turn collection into a gate: fail the job when `fatal.txt` is non-empty, instead of grepping with `|| true` and uploading (ci-gate-fail-closed).

## Failure modes this prevents
- A crash buffer uploaded on every run and read on none.
- "Flaky emulator" used to close an ANR that was a blocking DB call on the main thread.
- A fix that removes the symptom (a try/catch) and leaves the cause.
- A release-only crash (R8) mistaken for a device problem.

## Evidence required before done
- The buffer excerpt with the classification (crash, ANR, OOM, not ours), quoted by its key line.
- The file and line of the top app frame.
- The reproduction steps, and whether they succeeded.
- The fix's test, and the run id where it passes.
- If the collection step is now a gate: the red run that proves it.

## Relation to the existing library
- Extends team/skills/anr-audit-and-fix (note: its referenced guides `references/risk_analysis_guide.md`, `trace_analysis_guide.md`, `anr_trace_report_template.md` are missing from this repo; see broken-reference-audit): **this skill wins** on the triage procedure for this app's buffers and paths. Use the team skill for ANR theory if you can reconstruct it.
- Extends .github/skills/process/android-debugging-expert and .github/skills/other/android-adb-terminal for adb and debugging technique.
