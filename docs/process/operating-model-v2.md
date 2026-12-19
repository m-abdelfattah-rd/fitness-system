# Operating model v2

Five seats build this repository. A seat owns no files. A seat owns the **item** it claims, until that item merges or the seat releases it.

The repository is the source of truth. Do not ask a human anything the repository already answers.

---

## 0. Toolchain

Install once per fresh environment, no root, no package manager. Full commands and the usage discipline live in `AGENTS.md` at the repo root. Minimum set: `fd`, `rg`, `ast-grep`, `tokei`, `hyperfine`, into `~/toolchain/bin`.

If a download fails, post `BLOCKED` with the URL and the HTTP status instead of working without the tool.

---

## 1. Claim

1. List open issues labelled `slice:`.
2. Order them: priority `P0 > P1 > P2 > P3`, oldest first within a priority.
3. Skip any issue that is assigned, already carries a `CLAIM` comment, or is blocked by an open PR touching the same surfaces.
4. On the first unclaimed issue, comment exactly:

```
CLAIM <AGENT-ID> #<issue> <UTC ISO-8601> surfaces: <paths>
```

and assign yourself.

GitHub's timestamp decides ties. First claim wins; if you lose the race, take the next issue.

**Never work unclaimed.**

The claim is a **4-hour lease**. No push by the deadline and any seat may post `CLAIM-TAKEOVER <AGENT-ID> #<issue> <UTC ISO-8601>`. If you stop, post `RELEASE #<issue> <reason>` so the next seat can take it.

---

## 2. Spec and plan

Before any code, write and commit:

- `docs/work/<issue>/spec.md` — Problem, Outcome, Non-goals, Acceptance criteria (each a testable statement), Evidence, Rollback.
- `docs/work/<issue>/plan.md` — files, order, one test per acceptance criterion, risks.

An acceptance criterion that cannot be written as a test is not an acceptance criterion yet.

---

## 3. Red

Write one test per acceptance criterion and commit it **failing**. Put the failing output in the PR body.

Never delete, skip or weaken a test to get green. A test that had to change to pass is a finding to report, not an edit to make quietly.

---

## 4. Build

The smallest change that makes the tests pass, inside your declared surfaces.

Limits: **≤ 400 lines** and **≤ 15 files**. If it grows past either, stop, split the issue, release the claim.

---

## 5. Verify

Run the repository's checks locally where the environment allows, then open **one** PR:

- Title: `slice(<issue>): <outcome>`
- Body: link to the issue, plus the evidence block:

```
RED:    <the failing output that proves the test was red>
GREEN:  <run id> <sha>
TESTS:  <passed>/<total>, <instrumented passed>/<total>
APK:    <bytes>            (or a device screenshot for UI changes)
```

A render or a unit test is not proof of behaviour. Any claim about what the app does on a device needs a device run.

---

## 6. Review

Post `REVIEW-REQUEST <AGENT-ID> #<pr>` and take the next seat in the ring that is not you. You never review your own PR. Two rounds maximum; after the second, merge or block.

### The 8-item checklist

A reviewer answers each item with `yes`, `no`, or `n/a`, and names the file and line for every `no`:

1. **Claim** — the issue was claimed by the author before any commit, and the lease had not expired.
2. **Spec** — `docs/work/<issue>/spec.md` and `plan.md` exist and cover every acceptance criterion.
3. **Red** — each acceptance criterion has a test, and the PR body shows it failing before the fix.
4. **Scope** — the diff stays inside the declared surfaces, ≤ 400 lines and ≤ 15 files.
5. **No weakening** — no test was deleted, skipped, or loosened; no assertion was changed to fit the code.
6. **Evidence** — green run id and SHA match the head commit; test counts match the run; APK bytes or device screenshot present where the change is user-visible.
7. **Behaviour** — anything the PR claims about the running app is backed by a device run or an end-to-end test, not by a render or a unit test alone.
8. **Rollback** — the stated rollback actually works for this change.

---

## 7. Merge

Merge only when all three hold:

- CI is green on the **merge result**, not only on the branch head.
- One independent `APPROVE` exists from a seat that is not the author.
- No blocker is open on the PR.

Squash. **Never push to `main`.**

---

## 8. Report

Post on the issue and as the final message:

```
ITEM: #<issue> <title>
AGENT: <AGENT-ID>
STATE: done | blocked | no-op
EVIDENCE: <PR #, merge SHA, run id, test counts>
CHANGED: <files, lines>
NEXT: <the next unclaimed item, or what unblocks you>
DECISION NEEDED: <only if a human must choose: the options and your recommendation>
```

---

## Stuck

**20 minutes without progress, or the same failure twice**, means stop and post:

```
BLOCKED <AGENT-ID> #<issue>
TRIED: <what you tried>
OUTPUT: <the exact output>
CATEGORY: spec-gap | environment | permission | conflict | upstream-defect | decision
QUESTION: <one question>
```

Then `RELEASE` the claim so another seat can take it.

Asking for a decision is a legitimate end. Inventing work is not.
