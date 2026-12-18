# CI failure and recovery runbook

Use the run's exact head SHA when deciding whether it verifies a pull request. A successful manual run on a branch is useful evidence, but it does not change the conclusion of a separate pull-request run.

## 1. Inspect a run

List runs for the branch and workflow:

```sh
gh run list --workflow android.yml --branch <branch>
```

Inspect the conclusion, head SHA, and jobs:

```sh
gh run view <run-id> --json status,conclusion,headSha,jobs,url
```

For a completed failure, read its failure output and test summary:

```sh
gh run view <run-id> --log-failed
gh run view <run-id> --log
```

The workflow summary includes total tests, failures, errors, skipped tests, and failing test class/method names. The `compose-screenshots` artifact contains Roborazzi images and the XML test reports.

## 2. Handle `action_required`

If a pull-request run says `action_required`, inspect its jobs. When there are no jobs, the workflow has not run and the state is an approval gate, not a code or test failure. Do not edit source code to try to clear this state and do not merge on the basis of an unrelated run.

Have the repository administrator inspect the run and resolve the approval gate using the controls available for that repository. Then verify a pull-request-triggered run for the current PR head. A `workflow_dispatch` run can diagnose the branch, but it does not attach its result to the pull request or clear the PR run's gate.

Observed limitation: the REST approve endpoint returned HTTP 403 for this repository's `action_required` run because the run was not from a fork pull request or queued by the Actions bot. Do not retry that endpoint as a workaround; escalate the gate to the repository administrator.

## 3. Rerun a completed failure

For a completed run with failed jobs, rerun only those jobs when the failure is transient and the head is still current:

```sh
gh run rerun <run-id> --failed
```

If the branch has changed or is behind `main`, update/rebase it first and run CI on the new head. Do not treat a later green run on a different SHA as proof that the old SHA passed.

## 4. Robolectric Android SDK download failure

Robolectric 4.13 obtains the Android 14 instrumented framework jar through its own Maven artifact fetcher. A network failure there can make otherwise unrelated Robolectric tests fail with `Failed to fetch maven artifact org.robolectric:android-all-instrumented:14-robolectric-10818077-i6`.

The Android workflow pre-resolves the pinned artifact into `app/build/robolectric/preinstrumented`, verifies the jar exists, and points Robolectric at that local directory. It caches the directory between runs, runs the test suite normally, and reruns it with Gradle offline after dependency resolution. Diagnose a failure at the pre-download step separately from a test assertion failure; do not delete or loosen tests.

Expected CI evidence is a cache miss followed by a saved cache key on the first run, then `Robolectric SDK cache hit: true` on a subsequent run. Both online and offline test executions must pass, and the test count must not decrease.

## 5. Verified recovery examples

- Run #57 on `75b7cbc` failed 26 of 74 tests because fetching the same Robolectric Android artifact failed in `MavenArtifactFetcher`; the affected test classes were `ExerciseCatalogTest`, `FoodDatasetMigrationTest`, `ProfileGateTest`, `ScreenshotTest`, and `UsualMealTest`. Run #58 on the next `main` commit passed. This was an artifact-download failure, not evidence of 26 independent test defects.
- Pull-request runs #67 and #72 ended `action_required` with no jobs. Full workflow dispatch runs #68, #73, and #74 passed on their respective PR heads; those runs did not clear the PR approval gate.
- W2 run #73 missed and populated the dedicated Robolectric SDK cache. Run #74 reported a cache hit. Both ran the unit/screenshot suite online and offline and passed 74 tests with zero failures, errors, or skips, plus 15 screenshots.

Commands exercised for these examples were `gh run list`, `gh run view`, `gh run view --log-failed`, `gh pr checks`, and `gh workflow run`. The administrator-only approval action remains blocked in this environment.
