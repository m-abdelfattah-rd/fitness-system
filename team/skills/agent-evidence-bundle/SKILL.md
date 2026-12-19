---
name: agent-evidence-bundle
description: Use before an agent reports work as done, fixed, passing or blocked in this repo, and when reading a build log or chasing a symptom that has survived more than one fix. Covers the exact evidence a claim needs, reading a Gradle log bottom-up, and running one discriminating experiment instead of guessing. Reach for it when a report says "CI green" without a run number, when a log line says only "task FAILED", when a filter came back empty and someone called it clean, or when the same bug has been "fixed" twice.
---

# A claim is only as good as the bundle behind it

This repo already demands evidence in `.github/copilot-instructions.md` ("Every claim needs evidence: the CI run number, test counts, a file path, or a screenshot"). This skill makes that list exact and adds the two method rules that repeated failures here were missing.

**Source.** Adapted from `maxrave-dev/kotlin-footguns`: `engineering-method-footguns/references/read-build-logs-bottom-up.md` and `run-discriminating-experiment-first.md`. The evidence list is ours, tightened against `team/log.md`.

## The bundle

A "done" claim carries all of these that apply, in the message itself:

- CI run: the run id or number, and whether it ran on the branch or on the **merge result**. A manual run on the branch does not prove the merge.
- Test counts: total, passed, failed, skipped — from that run, not from memory.
- Build artifact: APK byte size and SHA-256.
- Schema: exported schema file name and SHA-256, when a Room entity changed.
- Device: model, Android version, and whether app data was cleared, when a flow was checked by hand.
- Visual: screenshot file names, or the element-tree/logcat excerpt that stands in for them.
- For anything not run: the word "not run", plus why.

## Traps

**"CI green" on the wrong run.** PR-triggered runs can sit at `action_required` with zero jobs while a manual run on the same SHA is green. Say which one you mean; the merge-result run is the only one that closes the gate.

**Reading a log with `tail -40`.** Gradle puts the diagnostics near the top and the verdict at the bottom. Go to the bottom for `BUILD FAILED` / the summary, then jump to the first `e:` marker for the cause. No fixed window contains both.

**An empty filter treated as a clean build.** Empty output from a bad filter and empty output from a passing build are the same bytes. Print the verdict line before concluding anything.

**Fixing while more than one variable differs.** Count the variables between the working and the broken case. If that count is above one, you are not allowed to write a fix yet: design one swap that eliminates at least half, and decide before running it what each outcome rules out.

**A partial improvement read as confirmation.** If the symptom got better and you cannot say why, that is a second observation to explain, not a fix to ship.

**Evidence that lives only in a chat.** A screenshot pasted in a report with no SHA, no run id and no file path cannot be checked later. Put the numbers in the PR body and in `team/log.md`.

## Verifying it

```bash
# 1. Which run actually ran, and on what
gh run list --limit 8 --json displayTitle,headSha,conclusion,workflowName,event
gh run view <run-id> --log-failed | head -40
# pass: the run id in the claim appears, its headSha matches the commit, conclusion is success
```

```bash
# 2. The verdict, then the first error — never a fixed window
gh run view <run-id> --log | grep -n 'BUILD FAILED\|BUILD SUCCESSFUL' | tail -3
gh run view <run-id> --log | grep -n -m1 '^.*e: '
# pass: both lines are quoted in the report
```

```bash
# 3. The artifact the claim is about
sha256sum app/build/outputs/apk/debug/app-debug.apk
stat -c '%s' app/build/outputs/apk/debug/app-debug.apk
# pass: byte size and hash match what the report says
```

```bash
# 4. The log line for the work landed with the change
tail -5 team/log.md
# pass: the newest line carries the date, the numbers, and the next step
```
