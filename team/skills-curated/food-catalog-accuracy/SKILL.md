---
name: food-catalog-accuracy
description: Use when changing search ranking, the food scoreboard, or the Egyptian catalog, and before quoting any accuracy number. Covers the 60-query fixture, the floor, the known dish gaps and why a fixture is not a benchmark.
---

# Food search accuracy, honestly measured

## When to use
- Changing `domain/FoodParser.kt` ranking, aliases, or `FoodScoreboardTest.kt`.
- Adding catalog rows for dishes the user actually eats.
- Someone asks "how accurate is the food search".
- A parser change looks harmless.

**Not for**: seeding and upgrade mechanics (dataset-seed-and-upgrade), or Open Food Facts online search limits (offline-and-no-gms-constraints).

## The state this skill exists to fix
`app/src/test/java/com/mohammad/sport/FoodScoreboardTest.kt` scores 60 Egyptian queries against the 235-row catalog with a floor of 81.0. The project investigation checked the claim around it and found: the floor is a constant, not a ratchet at the current value; the fixture's own comment says three gaps are "not scored" while `رز بشعرية` is in the fixture and scored; five queries miss because the catalog has no row or alias for حواوشي, كفتة, سلطة, رز بشعرية (بطاطس exists as plain potato). A number reported as "85%" is not in the CI logs, because the tests do not print stdout on success.

So the accuracy claim rests on a fixture with known holes and a floor nobody moves.

## The rule
The scoreboard is a regression fixture, not a benchmark, and it is described that way everywhere. The floor moves up when the score improves and never down silently. A query that cannot pass because the catalog lacks the food is either removed from the fixture or scored as a known miss with its reason, not left in a comment that contradicts the code.

## Steps
1. Run the scoreboard and read the actual number, not the summary:
       ./gradlew :app:testDebugUnitTest --tests 'com.mohammad.sport.FoodScoreboardTest' --no-daemon --info | tail -40
   If the test does not print the score, make it print (a `println` that survives `--info`) so the number is in the log.
2. Read the fixture against the catalog:
       sed -n '1,120p' app/src/test/java/com/mohammad/sport/FoodScoreboardTest.kt
       python3 -c "import json;d=json.load(open('app/src/main/assets/egypt-food-offline.json'));print(len(d))"
   For each failing query, find out which of the two it is: a ranking bug (the row exists, the query does not find it) or a catalog gap (no row).
3. Fix ranking bugs with tests that name the query and the expected food id. Fix catalog gaps by adding the row with a source note, not by adding an alias that points at a different dish.
4. Keep the floor honest: change `FLOOR` in the same commit that changes the score, upward only. If a change lowers the score, the change is the problem.
5. Make known misses explicit: a small list in the test of `query -> reason` for queries excluded from scoring, so the fixture and its comment cannot disagree.
6. State the limits in every report: 60 queries, one catalog generation, no user data. Never write "85% accurate" without the fixture size and date next to it.
7. When the user adds real meals, capture their searches as candidate queries; the fixture should grow toward what he actually types.

## Failure modes this prevents
- A floor that stays at 81 while the real score drifts to 70, because the constant was never re-read.
- A comment claiming three gaps are unscored while the code scores one of them.
- An accuracy number quoted to a person with no fixture, no date and no denominator.
- Ranking fixes that improve the scoreboard while breaking a query the user types daily.

## Evidence required before done
- The score before and after, from a log line, with the test name.
- The floor value before and after, quoted.
- The list of known misses with reasons.
- For each ranking change: the query, the expected id and the assertion.

## Relation to the existing library
- Extends team/skills/fitness-nutrition (nutrition reference data): **this skill wins** on search accuracy measurement for this app. Use theirs for the nutrient values themselves.
- Extends .github/skills/testing/android-unit-testing for the test mechanics, and .github/skills/testing/test-driven-development for the loop.
