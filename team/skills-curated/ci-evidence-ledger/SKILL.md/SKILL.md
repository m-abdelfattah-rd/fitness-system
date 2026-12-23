---
name: ci-evidence-ledger
description: Use when you need to know what the pipeline actually proves right now, when reporting project status, or when a claim about CI has to be checked instead of repeated. Keeps one table of gates, thresholds, last green and last red run.
---

# CI evidence ledger

## When to use
- Reporting "CI is green" or "the gate covers it" to a person.
- Deciding which gate to trust for a release.
- After adding or changing a gate: update the ledger in the same PR.
- When a run is green and you suspect it proves nothing.

**Not for**: writing gates (ci-gate-fail-closed), proving one goes red (gate-red-proof).

## The rule
Every gate in .github/workflows/ has one row: what it proves, its threshold, its last green run, its last red run, and whether a red proof exists. A row with no red run says "unproven" out loud. The ledger lives in the repo (docs/process/ci-gates.md) so it can be reviewed like code.

## Steps
1. Enumerate the gates, not the workflows:
       ls .github/workflows/
       grep -nE '^\s+- name:|exit 1|exit "\$status"|continue-on-error|if: always\(\)|if-no-files-found' .github/workflows/*.yml
   As of this writing: android.yml (unit tests, assembleDebug, device proof), apk-proof.yml (capture only, no gate), screen-tour.yml (no gate), release-apk.yml (release build and signature check), evidence-publish.yml (publishes PNGs and errors when zero).
2. Fill one row per gate:
       | Gate | Workflow and step | Proves | Threshold | Last green | Last red | Red proof |
       | Unit tests | android.yml, unit test steps | logic compiles and assertions hold | 0 failures | run ... | run ... | not needed |
       | Device proof | android.yml, Real Android device proof | fresh install, offline video, real PNGs | 6 PNGs and package installed | run ... | run ... | yes |
       | Screenshot verify | missing until roborazzi-verify-not-record lands | pixels unchanged | 0 diffs | - | - | no |
3. Fill "Last green" and "Last red" from the Actions API or the UI, with run ids, not dates. A date without a run id cannot be checked.
4. Mark a gate "unproven" when no red run exists. Do not soften it: unproven gates are the finding.
5. Update the ledger in the same PR that changes a gate. A stale ledger is worse than none, because it reads as evidence.
6. Report status from the ledger: "3 of 6 gates have a red proof, and the screenshot gate does not exist yet" is a sentence a person can act on. "CI is green" is not.

## Failure modes this prevents
- Green CI quoted as proof while two workflows cannot fail.
- A gate quietly loosened months ago that still appears in the docs as protection.
- Rebuilding trust in the pipeline from memory each time.
- A release approved on a green run whose gate had never been seen red.

## Evidence required before done
- The ledger file path and the number of rows.
- For each row: run ids for green and red, or the word "unproven".
- The PR that updates it, when a gate changed.

## Relation to the existing library
- Extends team/skills/agent-evidence-bundle and docs/swarm/skills/read-ci.SKILL.md: they cover reading a single run; **this skill wins** on the standing inventory of what the pipeline proves. Use read-ci for interpreting one log.
- Extends .github/skills/process/agent-technical-documentation for where the ledger lives and how it is written.
