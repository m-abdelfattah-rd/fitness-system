# #239 plan — claim-check CI

Base: main `d1c766d7` (per audit snapshot; parent re-verifies live head).

## Claim (post on issue #239 before pushing)
```
CLAIM muse-1 #239 <UTC ISO-8601> surfaces: .github/workflows/claim-check.yml, docs/work/239/
```

## Files (3, well under 400 lines / 15 files)
1. `.github/workflows/claim-check.yml` — new workflow (see spec).
2. `docs/work/239/spec.md`
3. `docs/work/239/plan.md`

## Steps
1. Parent verifies live: issue #239 still open/unclaimed, main head, and the
   five existing workflows (android, apk-proof, evidence-publish,
   release-apk, screen-tour) for naming/permissions/action-version
   conventions — align `actions/github-script` major and `runs-on` with them.
2. Post CLAIM comment; first claim wins — if another seat claimed, stop.
3. Branch from current main; commit spec+plan first, then workflow.
4. Open PR `slice(239): claim-check CI enforces declared surfaces` with body:
   ```
   Surfaces: .github/workflows/claim-check.yml, docs/work/239/
   ```
   plus red/green evidence per spec §Red proof (open with narrow surfaces
   first to capture the red run, then edit body for green).
5. Independent APPROVE + green CI on merge result, squash merge (v2 rules;
   never merge own PR).
6. Follow-up (owner decision): add `claim-check` to required status checks
   once it has run green on a few real PRs; update operating-model doc to
   state the PR-body `Surfaces:` requirement.

## Rollback
Delete the workflow file; no other system depends on it.
