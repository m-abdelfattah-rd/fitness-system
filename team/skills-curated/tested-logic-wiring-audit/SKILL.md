---
name: tested-logic-wiring-audit
description: Use when a module has tests but no caller, when coverage looks good and the feature still does not work, or when deciding whether to wire or delete tested code. Finds code that is proven in isolation and unreachable in the app.
---

# Tested logic that nothing calls

## When to use
- A domain object has a test suite and you cannot find where it runs.
- Coverage looks healthy while a feature is missing on screen.
- A handoff says "the model is done, the UI is next" and it has been weeks.
- Before deleting anything that "looks unused", to separate dead code from unwired code.

**Not for**: writing the tests, or choosing the architecture (domain-single-source-of-truth).

## The state this skill exists to fix
Measured on main:
- `domain/CalorieEngine.kt`: 17 tests, and `dailyTargets` has zero production callers. `dayTotals` is called only by `AppRepositories.dayNutrition`, which itself is called only from tests.
- `data/AppDb.kt` exposes 23 DAO accessors. Four have no production call site: `usdaFoodDao`, `swarmProfileDao`, `swarmFoodDao`, `swarmFoodEntryDao`.
- 11 of the 37 Room tables have no DAO that reads or writes them at all (see room-dead-table-audit for the list).

Tested-but-uncalled code is not a feature. It is a promise that the next person will believe.

## The rule
Every tested domain function is either called from production code in the same PR, or marked with a tracked issue and a date. "Tested" alone is never evidence that a capability exists, and a test count is never evidence of behaviour on screen.

## Steps
1. Build the caller map for the module in question:
       # who calls this object, outside its own test?
       grep -rn "CalorieEngine\." app/src/main --include=*.kt
       # who calls the accessor, outside AppDb.kt?
       grep -rn "\.usdaFoodDao()\|\.swarmProfileDao()\|\.swarmFoodDao()\|\.swarmFoodEntryDao()" app/src/main --include=*.kt
   A hit only in `AppDb.kt` (the declaration) is not a caller.
2. Classify each result:
   - wired: called from `ui/` or `data/repo/` in the app's real flow.
   - wired-but-unreachable: called only from a screen no route opens.
   - test-only: called only from `app/src/test/`.
   - dead: nothing calls it.
3. For test-only or dead code, decide once: **wire it**, **delete it**, or **keep with an issue**. Write the decision down; do not leave it implicit. Deleting a tested engine that duplicates a live path is progress, not loss.
4. If wiring: the PR that wires it is the same PR that adds the UI assertion. The test count may not change, and that is fine: the new evidence is a screen-level assertion.
5. If deleting: delete the tests with the code, in one commit, and say in the message which screen now owns the behaviour.
6. Add the guard that stops the class of defect returning: a source-scanning test in the style of `NetworkPolicyTest.kt` that asserts the domain function is referenced from `ui/` or `data/repo/`. Crude and effective.
7. Report the numbers, not the impression: "3 domain objects, 1 wired, 2 test-only" beats "the domain layer is mostly done".

## Failure modes this prevents
- A project that reports 17 passing energy tests while the app shows a different number (the state today).
- Coverage used as a progress metric when the covered code is unreachable.
- Two implementations drifting, one tested and unused, one live and untested.
- Four DAOs kept alive by nothing, hiding the tables behind them.

## Evidence required before done
- The caller map: for each object, the file and line that calls it, or "none".
- The decision for each (wire, delete, keep+issue) with its issue number.
- Test counts before and after, and the new screen-level assertion if wired.
- The guard test and its run id, or an explicit statement that it is not in place yet.

## Relation to the existing library
- Extends .github/skills/testing/agent-regression-analysis and .github/skills/process/agent-codebase-navigation: they help find what a change touches; **this skill wins** on finding code that nothing touches. Use theirs to trace impact of a change you are about to make.
- Extends .github/skills/process/code-simplification: this skill decides whether to delete; that one decides how to simplify what stays.
