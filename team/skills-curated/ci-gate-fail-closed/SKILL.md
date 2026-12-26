---
name: ci-gate-fail-closed
description: Use when writing or reviewing a GitHub Actions step or workflow in fitness-system, or when a workflow is green but proves nothing. Makes a step exit non-zero when the thing it claims to prove is missing, and removes the exit-0 and always-true patterns that hide failures.
---

# CI gates that can actually fail

## When to use
- Writing a new workflow or step in .github/workflows/.
- Reviewing a workflow that has been green for a long time without anyone checking what it proves.
- A run is green while an artifact, screenshot or report is missing.
- Before trusting any gate in the release path.

**Not for**: proving a gate goes red once it exists (that is gate-red-proof), or deciding what to assert (see build-truth-baseline, roborazzi-verify-not-record).

## The state this skill exists to fix
Two workflows on main cannot fail, by construction.

.github/workflows/screen-tour.yml, step "Run the screen tour on the emulator":

    gradle :app:connectedDebugAndroidTest ... || status=$?
    echo "status=$status" >> "$GITHUB_OUTPUT"
    exit 0

The exit status is captured into an output and then thrown away by exit 0. The following steps are `if: always()`, so a run where every instrumented test failed is a green run.

.github/workflows/apk-proof.yml, the capture step, starts with `set +e` and every capture command ends in `|| true`; the workflow contains no `exit 1` anywhere. Its last two steps are artifact uploads with `if: always()` and `if-no-files-found: warn`. A run that captured zero screenshots is green.

Contrast .github/workflows/android.yml, step "Real Android device proof": `set -euo pipefail`, `status=0`, `... || status=$?`, `grep -q '^package:' ... || status=1`, PNGs checked with `file -b ... | grep -q '^PNG image data'` and `status=1` when a frame is missing, then `exit "$status"`. That step is a gate. It is the pattern to copy.

## The rule
A gate step ends by exiting non-zero when its evidence is missing, malformed or below its threshold. Evidence collection that must run even on failure goes in a separate step marked `if: always()` after the gate. A workflow whose last step is an upload is a report, not a gate.

## Steps
1. Classify every step in the workflow as one of: setup, gate, collector, publisher.
   - gate: decides pass or fail, must fail closed.
   - collector: gathers artifacts, `if: always()`, never decides anything.
2. For each gate step, write the failure condition explicitly, then make it exit:
       set -uo pipefail
       status=0
       run_the_thing || status=$?
       test -s "$evidence/report.txt" || { echo "::error::no report"; status=1; }
       pngs=$(find "$evidence" -name '*.png' | wc -l)
       test "$pngs" -ge "${MIN_PNGS:-1}" || { echo "::error::captured $pngs png, want at least ${MIN_PNGS:-1}"; status=1; }
       exit "$status"
3. Delete the escapes: `exit 0` at the end of a run step, `|| true` on anything a gate depends on, `set +e` in a gate step, and `continue-on-error: true` on a gate job. Keep `|| true` only on teardown (kill, adb uninstall, cache cleanup).
4. Make absence loud: `if-no-files-found: error` on the upload of any artifact a gate promised. `warn` is how a green run with no APK happens.
5. Separate collection from decision. The collector runs `if: always()`; the gate runs before it and exits with the collected status, or the collector writes a verdict file that a final gate step reads and enforces:
       - name: Verdict
         if: always()
         run: |
           set -e
           test -f app/build/screen-tour-evidence/screen-tour-report.txt
           ! grep -qE 'FAIL|UNREACHABLE' app/build/screen-tour-evidence/screen-tour-report.txt
6. Name the threshold in the step, not in a comment: how many screens, which tests, which file must exist. A threshold nobody can read is a threshold nobody maintains.
7. Re-read the workflow top to bottom and ask of each step: "if this produced nothing, would the job go red?" If the answer is no and the step is not teardown, it is a collector wearing a gate's name.

## Failure modes this prevents
- The harness that captured 1 of 30 device screens and reported success for days (docs/ui/captures/README.md, finding F-19).
- An instrumented suite that fails on every screen while screen-tour stays green.
- A release built from a run whose APK step silently produced nothing.
- "CI is green" becoming a statement about YAML rather than about the app.

## Evidence required before done
- The workflow diff, with every removed `exit 0`, `|| true` and `continue-on-error` listed.
- For each gate: its threshold and the file or artifact it requires.
- One green run id and one red run id for the same gate (the red one is gate-red-proof's job; link it).
- The name of the step that now decides the job, in the report.

## Relation to the existing library
- Extends .github/skills/build-release/android-ci-cd-expert and .github/skills/testing/agent-verification-gates: they describe CI structure and verification intent; **this skill wins** on the mechanics that make a step in this repo fail, and it names the three workflows that currently cannot. Use theirs for pipeline shape and the vocabulary of gates.
- Extends team/skills/ci-cd-android: that file carries no guidance on this point (see broken-reference-audit); this skill supersedes it for gate writing.
