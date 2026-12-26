# #239 spec — claim-check CI

## Problem
Operating model v2: a seat owns only the surfaces declared in its CLAIM
(`CLAIM <agent> #<issue> <UTC> surfaces: <paths>`, first claim wins). Nothing
in CI verifies the PR diff stays inside those surfaces, so out-of-scope files
can land if a reviewer misses them. Issue #239 is P1.

## Acceptance criteria
1. A PR whose changed files are all inside the declared surfaces passes.
2. A PR with any changed file outside the declared surfaces fails, naming
   every offending path.
3. Fail-closed: missing/empty `Surfaces:` line, wildcard, `..`, absolute or
   backslash path, or zero changed files all fail (never silently pass).
4. Renames check both old and new paths.
5. Editing the PR body re-runs the check (`edited` event), so fixing the
   declaration does not need a dummy commit.
6. No new secrets, no write permissions (`contents: read`,
   `pull-requests: read` only).

## Design (simplest robust)
- New workflow `.github/workflows/claim-check.yml`, single job, one
  `actions/github-script@v7` step. No checkout needed: changed files come
  from `pulls.listFiles` (paginated).
- Source of truth for surfaces: a `Surfaces:` line in the PR body, mirroring
  the CLAIM comment on the issue. Rationale: parsing issue comments needs
  extra API calls and ordering rules (which CLAIM wins after release/re-claim);
  the PR body is author-controlled, visible to reviewers, and re-checks on
  edit. Reviewer still verifies the PR-body surfaces match the winning CLAIM
  on the issue — that one human check remains (see risks).
- Surface syntax: comma/space separated repo-relative exact paths, or
  directory prefixes ending in `/`. No globs — a glob like `app/**` would
  defeat the purpose; a directory prefix is the widest allowed declaration
  and is explicit in review.
- Always-allowed paths: none. Spec/plan files under `docs/work/<issue>/`
  must be declared like everything else; that keeps the rule total and
  auditable. (If this proves too strict, an allowlist is a follow-up owner
  decision, not a silent exception.)

## Out of scope
- Verifying the CLAIM itself (first-claim-wins, lease expiry, author match).
- Parsing surfaces from issue comments.
- Making the check a required status check (branch protection is an owner
  setting; recommended after one green week).

## Red proof (before merge, on the PR itself)
1. Open the PR with `Surfaces: docs/work/239/` only → check must FAIL,
   naming `.github/workflows/claim-check.yml` as outside.
2. Edit body to add `.github/workflows/claim-check.yml` → check re-runs on
   `edited` and passes. Paste both run links in the PR description.
