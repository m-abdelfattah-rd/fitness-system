---
name: broken-reference-audit
description: Use before trusting or copying a skill, when a skill points at a file you cannot find, and after moving files in the repo. Measures which skills reference paths that do not exist and keeps the library honest instead of silently broken.
---

# Broken reference audit

## When to use
- A skill tells you to read `references/x.md` and the file is not there.
- Before adding or reorganising skills.
- After moving or renaming files that skills link to.
- When deciding whether to copy a third-party skill into this repo.

**Not for**: deciding whether a skill's advice is correct (that is the skill's own review), or writing new skills (skill-library-maintenance).

## The state this skill exists to fix
Measured on main (23 Dec 2026) over all 195 skills (146 in `.github/skills`, 38 in `team/skills`, 11 in `docs/swarm/skills`):

- **131 of 195 skills** contain at least one reference that does not resolve: **286 distinct missing targets**, **431 references** in total.
- The worst offenders are the ported third-party bundles whose `references/` folders were never copied: `team/skills/navigation-3` (38 missing), `team/skills/github-copilot-starter` (22), `team/skills/roborazzi` (14), `team/skills/r8-analyzer` (12), `team/skills/glance-appwidget-updates-and-memory` (13).
- A whole class of breakage is mechanical: `.github/skills/<category>/<name>/SKILL.md` files link `../<other-skill>/SKILL.md` as if the library were flat, so cross-category links point at a sibling folder that does not exist (e.g. `.github/skills/process/android-feature-implementation/SKILL.md` -> `../android-accessibility/SKILL.md`).
- `team/skills/ci-cd-android/SKILL.md` exists but carries no usable guidance, and `team/skills/compose-state-integrity` links `UiState.kt`, `Content.kt`, `Screens.kt`, `ScreenshotTest.kt` as if they sat next to it.

A skill that sends an agent to a file that does not exist costs a wasted read and, worse, teaches the agent that the library is decorative.

## The rule
A skill either carries its references or does not mention them. A reference that cannot be resolved is either removed, replaced with the repo path that does exist, or marked inline as `[missing in this repo]`. The audit runs after any move and before any release.

## Steps
1. Run the audit (this is the script; keep it in the repo as `tools/skills-link-audit.py` when you adopt this skill):
       python3 - <<'PY'
       import glob,re,os
       skills=sorted(glob.glob('.github/skills/*/*/SKILL.md'))+sorted(glob.glob('team/skills/*/SKILL.md'))+sorted(glob.glob('docs/swarm/skills/*.SKILL.md'))
       pat=re.compile(r'\]\(([^)\s]+)\)|`([A-Za-z0-9_./-]+\.(?:md|json|kt|kts|yml|yaml|py|sh|txt|png|jpg|xml))`')
       def ok(link,d):
           if link.startswith(('http','#','mailto')): return True
           cands=[os.path.normpath(os.path.join(d,link)),os.path.normpath(link)]
           m=re.match(r'^skills/([^/]+)/SKILL\.md$',link)
           if m:
               cands+=glob.glob(f'.github/skills/*/{m.group(1)}/SKILL.md')+glob.glob(f'team/skills/{m.group(1)}/SKILL.md')
           return any(os.path.exists(c) for c in cands)
       bad={}
       for p in skills:
           t=open(p,encoding='utf-8').read(); d=os.path.dirname(p)
           miss={l for a,b in pat.findall(t) for l in [a or b] if l and not ok(l,d)}
           if miss: bad[p]=sorted(miss)
       print("skills:",len(skills),"with unresolved refs:",len(bad),"distinct missing:",len({x for v in bad.values() for x in v}))
       for p,v in sorted(bad.items(),key=lambda kv:-len(kv[1]))[:20]: print(len(v),p,v[:3])
       PY
2. Fix in three passes, cheapest first:
   - **mechanical**: rewrite `../<skill>/SKILL.md` to the real path (`../../<category>/<skill>/SKILL.md`) with a script, not by hand.
   - **missing bundle**: for a skill whose `references/` never came, either copy the references in or delete the skill and note where its advice went.
   - **stale repo path**: replace with the file that exists now (e.g. `UiState.kt` -> `app/src/main/java/com/mohammad/sport/ui/UiState.kt`).
3. Never silently delete a reference to make the audit green: an empty skill that still claims coverage is worse than a broken one.
4. For the skills you intend to keep using, add the missing reference inline as one sentence of real guidance: a skill whose value was in its references needs that value restated, not linked.
5. Add the audit to CI as a non-blocking report first, then as a gate once the count is under a threshold you choose (ci-gate-fail-closed).
6. Re-run after any file move, and record the number in the PR: "131 -> 42 skills with unresolved refs".

## Failure modes this prevents
- An agent following a skill into a folder that never existed.
- A third-party skill that looks authoritative and is hollow.
- Cross-category links that break because the library is not flat.
- Deleting the symptom (the link) and keeping the hollow skill.

## Evidence required before done
- The audit output before and after (skills count, missing count).
- The mechanical rewrite diff, and the manual fixes with the file that now exists.
- The CI step, if added, with its run id.

## Relation to the existing library
- Extends .github/skills/process/using-agent-skills and .github/skills/process/agent-context-engineering: they explain how skills are meant to be read; **this skill wins** on measuring whether they can be. Use theirs for how an agent should consume a skill.
- Extends skill-library-maintenance, which owns the library's structure and precedence.
