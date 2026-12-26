---
name: skill-library-maintenance
description: Use when adding, changing, deprecating or choosing between skills in this repo. Keeps the three libraries coherent, applies the precedence rule, and stops a new skill from duplicating one that already exists.
---

# Skill library maintenance

## When to use
- Adding a skill to `.github/skills/`, `team/skills/` or `team/skills-curated/`.
- Two skills look like they cover the same thing.
- A skill's advice conflicts with another's.
- Deciding which skill an agent should read first for an area.

**Not for**: checking that a skill's references resolve (broken-reference-audit), or writing the content of a new skill (the skill itself).

## The state this skill exists to fix
Three libraries, 245 skills after this set lands:
- `.github/skills/` — 146 third-party Android skills in 8 categories, loaded by Copilot, indexed by `.github/skills/INDEX.md`, with ⛔ marks for skills that need Google-provided runtimes.
- `team/skills/` — 38 full documents in this repo's own voice, registered in `AGENTS.md`.
- `team/skills-curated/` — 50 skills added by this set, each stating what it extends and which skill wins.
Overlaps are real and known: Arabic/RTL (4 skills), Room (6), screenshot testing (4), Compose state (5), navigation (4), performance (6), CI (4), Gradle (4), persistence (4), accessibility (4), architecture (3). Without a rule, an agent picks by filename and gets whichever is loudest.

## The rule
`.github/copilot-instructions.md` wins over every skill. `.github/skills/INDEX.md` wins on conflicts inside the reference library. Between the rest: a curated skill wins over the team skill it names, and a team skill wins over a reference skill on this repo's specifics. A new skill must state, in its own text, which existing skills it extends and where it wins; a skill that does not is incomplete.

## Steps
1. Before adding anything, search the three libraries by name and by topic:
       ls .github/skills/*/ | head -40
       ls team/skills team/skills-curated
       grep -ril "<topic>" .github/skills team/skills team/skills-curated | head -20
2. Decide the shape: **extend** (add a section to an existing skill), **supersede** (new skill wins, old one gets a pointer line at the top), or **new** (nothing covers it). Prefer extend.
3. Write the relation block in the new skill, as this set does:
       ## Relation to the existing library
       - Extends <path>: it covers X; **this skill wins** on Y for this repo. Use theirs for Z.
4. Register it: add a row to `.github/skills/INDEX.md`'s coordination section for a reference skill, or to `AGENTS.md`'s registry for a team skill, or to `team/skills-curated/INDEX.md` for a curated one. An unregistered skill is invisible.
5. Never edit a third-party skill's advice to make it fit: it is reference material with a source and a licence. Put the repo-specific rule in the curated skill and point at the third-party one for the API detail.
6. Deprecate by pointer, not by deletion: leave the old file, add a first line `> Superseded by <path> for this repo.`, and keep the history reviewable.
7. Keep one precedence statement, in `.github/copilot-instructions.md` and at the top of the curated index. Two precedence statements drift.
8. Re-audit the overlaps when the count of skills in an area passes four: that is where an agent starts guessing.

## Failure modes this prevents
- An agent reading the wrong one of four Room skills and applying the wrong migration rule.
- A curated rule silently overridden by a third-party skill that arrived first in the context.
- Three libraries growing apart, each internally consistent.
- Deleting a skill another skill's text still points at.

## Evidence required before done
- The search you ran, and the decision (extend, supersede, new).
- The relation block, quoted.
- The registry row added.
- The precedence statement, if changed.

## Relation to the existing library
- Extends .github/skills/process/using-agent-skills and .github/skills/process/context-engineering: they explain how an agent selects and loads a skill; **this skill wins** on how this repo's three libraries relate. Use theirs for the mechanics of loading.
- Extends team/skills/copilot-docs for the Copilot configuration side.
