---
mode: agent
description: Triage a failing GitHub Actions run in this repo and fix it properly
---
Read `team/skills/ci-cd-android/SKILL.md` before you start.

Failing run: <run number or pull request number>.

Do this:
1. Read the failing job's log from `.github/workflows/android.yml` and name the exact step that failed: setup, `:app:testDebugUnitTest`, `:app:assembleDebug`, the device playback step, or an upload step.
2. Quote the first real error line, not the last stack frame.
3. Reproduce the same task locally (`gradle :app:testDebugUnitTest --no-daemon` or `gradle :app:assembleDebug --no-daemon`) before changing code.
4. Fix the cause. If the failure is flaky rather than broken, say which test and why, and fix the flakiness instead of retrying the job.
5. Report: run number before and after, failing step, error line, files changed, test counts.

Rules: never re-run a job hoping it passes; never mark a test ignored to get green; never push to `main`.
