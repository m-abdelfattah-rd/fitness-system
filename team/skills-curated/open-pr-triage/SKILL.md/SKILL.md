---
name: open-pr-triage
description: Use when the repo has a backlog of open pull requests, when two PRs do the same thing, or when deciding merge, rebase or close. Checks each PR against current main and decides once, with the reason recorded on the PR.
---

# Open pull request triage

## When to use
- The open PR list is longer than the work in flight.
- Two or more PRs appear to implement the same change.
- A PR has been green and open for days.
- Before a release, to clear or park everything that will not ship.

**Not for**: writing the PR that lands the work (write-pr, docs/swarm), or resolving a live conflict (docs/swarm/skills/resolve-conflict.SKILL.md).

## The state this skill exists to fix
Eleven PRs are open on 23 Dec 2026: #33 (integrate all slices), #61 (Bluetooth watch, offline video, daily steps), #66 (MFP dark theme), #75 (exercise filter), #92 (rules-based assistant), #105 (assign docs/energy), #113 (design tokens), #117 (operating model v2), #219 (optional on-device LLM), #229 (release APK from secrets, blocked 403), #246 (backup carries user settings).

The project has been here before: five PRs for one calorie engine (#65, #69, #71, #72, #74) were opened within three hours and four were closed as duplicates, and 11 PRs were closed on 19 Dec as superseded. Each duplicate cost a review cycle and a rebase.

## The rule
Every open PR gets one of four decisions, written on the PR: **merge now**, **rebase and merge**, **split** (part lands, part becomes an issue), or **close as superseded** with a link to what supersedes it. No PR stays open without a decision and a date.

## Steps
1. Get the real list with its state, not a remembered one:
       gh pr list --state open --json number,title,headRefName,updatedAt,mergeable,reviewDecision
   or read the PR list in the browser. Record the numbers and titles.
2. For each PR, measure it against current main, not against its base:
       gh pr diff <n> --name-only | wc -l
       git fetch origin pull/<n>/head:pr-<n> && git diff --stat main...pr-<n>
   A PR whose diff is 51 files against main when it was meant to be a 3-file change is a rebase, not a merge.
3. Classify: **superseded** (main already contains the work, or another PR does), **stale** (base far behind, conflicts), **duplicate** (same change as another open PR), **blocked** (a workflow, a secret, a decision), **ready**.
4. For duplicates, pick one and say why: the one on a current base, the smaller diff, the one whose tests pass. Close the other with a comment that links the survivor and says what was kept.
5. For blocked: name the blocker exactly. #229's blocker is a 403 from the release workflow, which is a secret or permission problem, not code; that belongs in an issue with the run id, not in an open PR.
6. For ready: check the gate that matters (build-truth-baseline, ci-gate-fail-closed) before merging, and merge only when CI is green on the merge result.
7. Write the decision on the PR itself: one sentence plus the evidence link. A decision that lives only in a chat is a decision that will be re-made.
8. Re-run the triage before each release and after each merge that closes more than one PR.

## Failure modes this prevents
- Five PRs for one change, four closed after review (F-29).
- A PR that carries another seat's files and merges anyway (F-16, F-26).
- A blocked PR sitting open for a week while the real blocker is a repository secret.
- A release delayed because nobody decided on the eleven open branches.

## Evidence required before done
- The PR list with numbers and titles, and the decision per PR.
- For each close: the link to what supersedes it.
- For each merge: the run id that was green on the merge result.
- For each blocked: the issue number and the exact blocker.

## Relation to the existing library
- Extends docs/swarm/skills/write-pr.SKILL.md and docs/swarm/skills/phase-audit.SKILL.md: they cover writing a PR and auditing a phase; **this skill wins** on deciding the fate of an existing PR. Use theirs for PR shape and phase checks.
- Extends .github/skills/process/git-workflow-and-versioning for branch policy.
