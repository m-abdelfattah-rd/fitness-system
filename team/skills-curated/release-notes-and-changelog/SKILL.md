---
name: release-notes-and-changelog
description: Use when publishing a release, and when someone asks what changed. Builds notes from merged pull requests and their evidence, in Arabic for the user and in English for the repo, without claiming anything the runs do not show.
---

# Release notes and changelog

## When to use
- Publishing a release APK.
- The user asks "what's new".
- A period ends and the project needs a record of what changed.

**Not for**: the release build itself (release-signing-and-versioning), or the completion ledger (feature-completion-ledger).

## The rule
A note is a user-visible change plus its evidence. "Fixed bugs" is not a note; "الوجبات اللي بتتسجل بالباركود بقت بتحفظ البراند" is. Every claim maps to a merged PR and, where the claim is behavioural, to a run or a capture.

## Steps
1. Collect the merged work since the last release:
       git log --merges --oneline <last-tag>..HEAD
       gh pr list --state merged --search "merged:>=$(date -d '-14 days' +%Y-%m-%d)" --json number,title,mergedAt
2. For each, decide if it is user-visible. Skip refactors, CI, and docs from the user's list; keep them in the English changelog.
3. Write two versions:
   - **Arabic, for the user**: what changed for him, in his words, grouped by area (أكل، تمرين، جسم، بيانات). No run ids.
   - **English, for the repo**: the same changes with PR numbers, commits and run ids, in `docs/CHANGELOG.md`.
4. Be explicit about what is not in the release: a note that lists four features and hides that the burned-calories line is missing is a false note. Use the completion ledger to write the "still not there" line.
5. Include the technical facts a user might need: version name, `versionCode`, APK sha256, and the uninstall requirement if the signature changed.
6. Never write a note from PR titles alone: a title says "backup carries user settings" while the body may say the migration is partial. Read the PR body and the diff summary.
7. Link the evidence for behavioural claims: the run id or capture that shows it working, at least for the headline item.

## Failure modes this prevents
- Notes that promise a feature the build does not contain.
- A changelog that is a list of commit subjects, unreadable to a person.
- The user installing a release and finding the bug he reported still there, unmentioned.
- No record of what a version contained when a regression appears later.

## Evidence required before done
- The Arabic notes and the English changelog entry, both quoted in the PR.
- For each headline: the PR number and the run or capture.
- The "not in this release" line.
- Version name, versionCode and sha256.

## Relation to the existing library
- Extends .github/skills/process/git-workflow-and-versioning and .github/skills/process/documentation-and-adrs: they cover versioning and documentation practice; **this skill wins** on the two-audience note for this app. Use theirs for tag and changelog file conventions.
- Extends .github/skills/build-release/shipping-and-launch for the launch checklist.
