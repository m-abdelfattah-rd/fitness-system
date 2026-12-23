---
name: docs-truth-audit
description: Use when a document tells you how to build, test or run the app, and before a release or a handoff. Checks every documented command, path and status claim against the repo and fixes or marks the ones that are false.
---

# Docs truth audit

## When to use
- Before a handoff, a release, or an onboarding.
- A document told you to run something that does not work.
- After a structural change (wrapper, workflow, folder move).
- When two documents disagree about the project's state.

**Not for**: writing new documentation (`.github/skills/process/agent-technical-documentation`), or the skill library's own references (broken-reference-audit).

## The state this skill exists to fix
Known false or stale statements on main:
- `README.md` documents `./gradlew :app:testDebugUnitTest` and `./gradlew :app:assembleDebug`; there is no wrapper in the repo.
- `README.md` and `docs/FEATURES.md` pin their state to `main` at `1ba488f` / 21 Dec, while main has moved past it (PR numbers above #246 exist).
- `00-الحالة.md`, `01-القرارات.md`, `02-الخطة-والمراحل.md`, `03-البناء-والاختبار.md` are dated 17 Dec and describe a project that has since landed Room v4, nine tabs, a theme, and a release workflow. `03-البناء-والاختبار.md` still says "مفيش أي نتيجة تشغيل لحد الآن".
- `docs/swarm/SWARM.md` describes the repo as private (it is public) and still lists the first ownership assignment (finding F-27, F-28).
- `AGENTS.md` names five team skills as the registry; the library now has 38 team skills and 146 reference skills.

## The rule
A document that states a command, a path, a version or a status is checked against the repo before it is trusted. A false statement is fixed in the same PR that notices it, or marked with a date and an owner. Documentation is not allowed to be older than the thing it describes without saying so.

## Steps
1. Extract the checkable claims from the docs in scope:
       grep -nE '^\s*(\./gradlew|gradle |adb |gh )|`[^`]+\.(kt|kts|md|json|yml)`' README.md AGENTS.md 00-الحالة.md 03-البناء-والاختبار.md docs/*.md | head -60
2. Check each command: does the file exist, does the task exist, does the path resolve? `test -f <path>` and `grep -n "<task>" build.gradle.kts app/build.gradle.kts`.
3. Check each status claim against the repo: "not built yet", "no device run", "Room v4 pending". A claim about the past is fine if dated; a claim about now must match now.
4. Fix the fixable: add the wrapper (repo-bootstrap-and-wrapper) or change the command in the doc to `gradle :app:testDebugUnitTest` until the wrapper exists. Do not leave a command that cannot run.
5. Mark the unfixable: a stale narrative document gets a header line `> حالة هذه الوثيقة: حتى 17 ديسمبر 2026 — مش محدّثة` so a reader knows what they are holding.
6. Reconcile duplicates: `docs/FEATURES.md` and `README.md` both describe feature state; pick one as the source and make the other point at it.
7. Add the check to CI where it is cheap: a step that asserts `test -f gradlew` if the README says `./gradlew`, or that greps the docs for commands whose task does not exist.

## Failure modes this prevents
- A new contributor following the README and concluding the project does not build.
- A stale status page making the project look further behind (or ahead) than it is.
- Two documents disagreeing, so neither is trusted.
- A "private repo" line in a public repo, which misleads about what is exposed.

## Evidence required before done
- The list of claims checked, with pass or fail per claim.
- The diff that fixes or marks each false one.
- The CI check added, if any, and its run id.

## Relation to the existing library
- Extends .github/skills/process/documentation-and-adrs and .github/skills/process/agent-technical-documentation: they cover writing docs and ADRs; **this skill wins** on auditing existing docs against this repo. Use theirs for the shape of new documents.
- Extends .github/skills/process/agent-context-engineering for how docs feed an agent's context.
