---
name: gate-red-proof
description: Use after writing or changing any CI gate, and before claiming a gate protects anything: breaks the thing the gate checks on purpose, records the run that went red, and restores it. A gate nobody has seen fail is a claim, not a gate.
---

# Proving a gate goes red

## When to use
- Immediately after writing or changing a gate (ci-gate-fail-closed).
- When inheriting a green workflow and being asked whether it protects anything.
- When a defect reached main through a gate that was supposed to catch it.
- Before a release: the release gate must have a red proof.

**Not for**: writing the gate itself, or performance thresholds (see performance-budget-sd680).

## The rule
Every gate carries a red proof: a commit and a run id where the gate failed for the reason it exists, plus a green run of the same gate without the break. The proof lives next to the gate (a table in the workflow header comment or in docs/process/ci-gates.md) so the next person can re-run it.

## Steps
1. Write down the failure the gate exists to catch, in one sentence, and the smallest change that produces it:
   - screen-tour: rename one label the tour taps, so the tour cannot reach that screen.
   - apk-proof: make a capture target a screen id that does not exist.
   - Roborazzi verify: change one visible pixel (padding, colour token) without re-recording.
   - unit tests: break one assertion in a test file.
   - release smoke: point the install step at a package name that does not exist.
2. Make the break on a throwaway branch, never on main and never on the PR branch:
       git switch -c redproof/<gate-name> main
       # apply the smallest break
       git commit -am "redproof: <gate> must fail on <condition>"
       git push -u origin redproof/<gate-name>
3. Watch the run and record the run id, the job name, the failing step name and the line that says why. A run that goes red in setup (SDK download, emulator boot) does not prove the gate: it proves the setup.
4. Confirm the gate failed for the right reason: the error must name the missing evidence, not a crash before it. If it failed in setup, fix the setup and repeat.
5. Restore: delete the branch after recording, or keep it under redproof/ with a note. Never merge it.
6. Write the proof where the gate lives:
       # Gate: screen-tour reaches every screen
       # Red proof: redproof/screen-tour-label, run 12345678, step "Run the screen tour"
       # Green: run 12345679 on main
7. For a gate with a count threshold, prove both edges: one run just below the threshold (red) and one at it (green). A threshold proved only from above is a guess.
8. Re-prove when the gate's assertion changes. A red proof from an older version of the step proves the older step.

## Failure modes this prevents
- Gates that exist but have never failed, which is how 1-of-30 captures shipped as success.
- A gate that fails only because the emulator never booted, mistaken for a working gate.
- A threshold copied from another repo and never tested at its boundary.
- A reviewer approving a gate on the strength of its YAML.

## Evidence required before done
- The red run id, its job and step name, and the message that shows the intended failure.
- The green run id for the same gate without the break.
- The commit sha of the break, and confirmation the branch is not merged.
- The line in the repo (workflow header or docs/process/ci-gates.md) that records both runs.

## Relation to the existing library
- Extends .github/skills/testing/agent-verification-gates and team/skills/agent-evidence-bundle: they require evidence before a claim; **this skill wins** on how to prove a gate can fail, and it is the missing half of ci-gate-fail-closed.
- Extends .github/skills/process/doubt-driven-development: that one asks you to doubt a claim; this one gives the experiment.
