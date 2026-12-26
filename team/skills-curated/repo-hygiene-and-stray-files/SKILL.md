---
name: repo-hygiene-and-stray-files
description: Use before a release, after a bulk commit, or whenever git status is noisy: removes stray committed files, establishes .gitignore for a repo that has none, and stops build output, local SDK paths and ad-hoc scripts from reaching a PR.
---

# Repo hygiene: .gitignore, stray files, clean diffs

## When to use
- The repo has no .gitignore (this one does not), or build output appears in git status.
- A bulk commit landed files nobody meant to commit.
- You are about to open a PR and want the diff to contain only the change.
- Before a release tag: the release must be built from a tree with no local junk.

**Not for**: rewriting history to remove a secret (that is an incident: rotate first, then history), or deciding branch strategy.

## The state this skill exists to fix
On main:
- No .gitignore at the root, so app/build/, .gradle/, .idea/, local.properties and test output are one git add . away from the history.
- A file literally named "tatus --short" sits in the repo root: someone typed git s + tatus --short and the shell created a file, then it was committed.
- .tmp/.tmp/ exists with scratch scripts in it.
Both are recorded in team/reports/instinct-2026-12-19-project-investigation.md (finding F-20) and are still present.

## The rule
A commit contains source, tests, docs, and the few binaries the app needs at runtime (app/src/main/res/raw/*.mp4, the wrapper jar). Everything a build or a person produces is ignored, not committed. Nothing enters the tree by accident: if a path in git status cannot be explained in one sentence, it does not get committed.

## Steps
1. Inventory what is tracked that should not be:
       git ls-files | grep -nE '^(app/build/|\.gradle/|\.idea/|local\.properties|build/)' || echo "clean"
       git ls-files | grep -nE '^tatus|^\.tmp/' || true
       git ls-files | awk -F/ '{print $1}' | sort | uniq -c | sort -rn | head
2. Write .gitignore at the root covering, at minimum: .gradle/, build/, app/build/, local.properties, .idea/, *.iml, *.hprof, *.apk, *.aab, .tmp/, app/build/outputs/, app/build/reports/, app/build/test-results/, app/build/screen-tour-evidence/, app/build/apk-proof/.
   Keep gradle/wrapper/gradle-wrapper.jar tracked (negate it if you ignore gradle/). Keep app/schemas/ tracked: Room schema JSON is source, not output.
3. Remove the strays from the index without deleting working copies you still need:
       git rm --cached "tatus --short"      # the file name has a space: quote it
       git rm -r --cached .tmp
       rm -f "tatus --short"
   .tmp/.tmp/.tmp/b.py is scratch; delete it, do not relocate it into tools/.
4. Confirm the tree is still complete: a clean checkout must build without any ignored file. ./gradlew :app:assembleDebug after git clean -xdf -n (dry run first) tells you what was load-bearing.
5. Make the ignore rules load-bearing in review: add a line to the PR body naming every path removed and why.
6. Keep the check repeatable in CI (cheap, fails closed):
       - name: No stray files
         run: |
           set -e
           if git ls-files | grep -qE '^tatus|^\.tmp/'; then
             echo "::error::stray file tracked"; exit 1
           fi

## Failure modes this prevents
- A 25 MB app-debug.apk or a local.properties with a laptop SDK path entering history forever.
- The "tatus --short" class of accident: a typo creating a file that later reads as project content.
- Reviewers spending attention on diff noise instead of the change.
- git clean -xdf on a colleague's machine deleting the only copy of a schema because it was never tracked.

## Evidence required before done
- git ls-files no longer lists the removed paths, quoted in the PR body.
- The .gitignore path and the rules it adds.
- git status --short after a build showing no untracked build output.
- One sentence per removed path saying what it was.

## Relation to the existing library
- Extends .github/skills/process/git-workflow-and-versioning (branch, commit and versioning mechanics): **this skill wins** on what belongs in the tree for this repo, and it names the specific strays. Use theirs for commit and release-branch shape.
- Extends docs/swarm/skills/open-branch.SKILL.md (branch creation): this skill wins on tree hygiene before the branch is opened.
