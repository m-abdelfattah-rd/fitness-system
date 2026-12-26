---
name: definition-of-done
description: Use before writing "done", "fixed", "released" or "ready" about any change in fitness-system. The single checklist that binds the gates: build truth, tests, screens, device proof, docs, and the words used to report it.
---

# Definition of done

## When to use
- Before any claim of done, fixed, passing, released or ready.
- Before merging a PR that a person will rely on.
- Before a release.
- When a report feels convincing but you cannot point at the evidence.

**Not for**: the content of each gate (each has its own skill); this one only decides whether the whole is done.

## The rule
Done means: the change is in the repo, the gate that protects it exists and has been seen red once, the evidence is attached, and the words match the evidence. Any missing line means the honest word is "not done yet", plus what is missing.

## The checklist
Every line is pass or fail, with a pointer. No "mostly".

**1. Code**
- [ ] The change is on a branch, in a PR, with a title that says what changed.
- [ ] No `?: 0`, no silent default, no second implementation of a computed number (missing-value-contract, domain-single-source-of-truth).
- [ ] No new dependency, SDK bump or permission without the policy skill (dependency-and-sdk-policy).

**2. Tests**
- [ ] `:app:testDebugUnitTest` green with a count, from the XML, and green again with `--offline --rerun-tasks`.
- [ ] New logic has a test that fails without the change.
- [ ] A UI change has a render or a semantics assertion (roborazzi-verify-not-record, rtl-render-matrix).

**3. Gate**
- [ ] The gate that protects this change exists and fails closed (ci-gate-fail-closed).
- [ ] It has been seen red for the right reason (gate-red-proof).
- [ ] The CI ledger row is updated (ci-evidence-ledger).

**4. Data**
- [ ] A schema change has a migration, an exported schema and a chain test (room-migration-gate).
- [ ] The backup consequence is stated and tested (room-backup-coupling, backup-format-compatibility).

**5. Screen**
- [ ] Empty, loading, missing and error states exist and are rendered (empty-and-error-states).
- [ ] Numbers go through the one formatter, and the line passes the laid-out order test (arabic-numeral-format-contract, rtl-reading-order-test).
- [ ] Arabic copy reviewed (arabic-ui-copy-review).

**6. Device**
- [ ] For anything user-visible: installed and run on the phone, with a capture and the commit sha (device-install-proof).
- [ ] For a release: the smoke gate ran before publish (release-smoke-gate).

**7. Docs**
- [ ] The docs that describe this area are still true, or marked stale (docs-truth-audit).
- [ ] The completion ledger row is updated (feature-completion-ledger).

**8. Words**
- [ ] The report names what was verified and what was not.
- [ ] Every claim has a run id, a file path, a test name or a capture.
- [ ] Nothing is called "done" that is only "written".

## Steps
1. Copy the checklist into the PR body, one line each.
2. Fill it with pointers, not ticks: `tests=412 failures=0 (run 12345678)`.
3. Any fail: change the claim, do not soften the line. "Not done: burned line not on Diary" is a complete report.
4. For a release, the checklist is the release gate: no publish until every line is pass or explicitly out of scope with the user's agreement.
5. Re-run the two cheapest lines before every claim: build truth and the test count. Memory is not evidence.

## Failure modes this prevents
- "Done" meaning "the code compiles".
- A PR that passes review and fails the phone.
- A release that skips the device because the emulator was green.
- A report that reads confidently and cannot be checked.

## Evidence required before done
- The filled checklist, in the PR or the report.
- For each pass line: the pointer (run id, path, test name, capture).
- For each fail line: the claim that replaced "done".

## Relation to the existing library
- Extends team/skills/agent-evidence-bundle, team/skills/mobile-feature-verification-loop and .github/skills/testing/agent-verification-gates: they define evidence and verification loops; **this skill wins** as the single gate that binds them for this repo, and it names which curated skill owns each line. Use theirs for the detail behind a line.
- Extends .github/skills/build-release/android-release-readiness for the release-specific checklist items.
