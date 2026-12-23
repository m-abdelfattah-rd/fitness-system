---
name: arabic-fts-search-integrity
description: Use when Arabic search returns nothing, when a migration or schema change touches off_product_fts or usda_food_fts, or when adding search to a new table. Covers FTS4 unicode61 tokenising, external-content tables, sync triggers and how to prove search still works after a schema change.
---

# Arabic full-text search integrity

## When to use
- Search returns nothing for a word you can see in the table.
- A migration recreates or renames a content table that has an `_fts` twin.
- Adding search over a new table.
- After a restore: FTS content is rebuilt by triggers, and that can fail quietly.

**Not for**: ranking quality (food-catalog-accuracy), or UI search state (empty-and-error-states).

## The state this skill exists to fix
`data/AppDb.kt` creates two FTS4 tables with external content and Arabic-capable tokenising:

    CREATE VIRTUAL TABLE off_product_fts USING fts4(name, brand, content=`off_product`, tokenize=unicode61)
    CREATE VIRTUAL TABLE usda_food_fts USING fts4(description, content=`usda_food`, tokenize=unicode61)

plus `createFtsSyncTriggers(...)` for insert, update and delete, and an `onOpen` callback (`ftsSyncCallback`) that calls `ensureFtsSyncTriggers` so a database created by an older version gets the triggers. This exists because of two real failures: an FTS migration whose test signature disagreed with the migration (F-04), and Arabic Room full-text search silently off until `7cec9bc` (F-06). `Backup.restoreRawTables` deliberately skips `_fts` tables and relies on the triggers to rebuild them.

## The rule
Search correctness is proved by a query test against real rows, after every path that can create the database: fresh install, each migration step, and restore. A green schema export is not evidence that search works.

## Steps
1. Confirm the wiring:
       grep -n "CREATE VIRTUAL TABLE\|ensureFtsSyncTriggers\|createFtsSyncTriggers\|ftsSyncCallback" app/src/main/java/com/mohammad/sport/data/AppDb.kt
       grep -rn "MATCH\|@Fts\|Fts4" app/src/main/java/com/mohammad/sport/data --include=*.kt | head
2. Test with Arabic text that matters: an Arabic word with a definite article (البطاطس), a word with a diacritic, an Egyptian colloquial spelling, and a Latin brand. `unicode61` does not fold Arabic orthographic variants; if a query must match ال and non-ال, normalise the query and the indexed column the same way, and say which one you chose.
3. Test the three creation paths separately, because they diverge:
   - fresh install at the current version,
   - upgrade from the previous version (MigrationTestHelper),
   - restore from a raw-table backup (insert rows, assert the FTS table finds them).
   `FastingTriggerFreshInstallTest.kt` is the precedent for a rule that existed only for upgraders.
4. When a content table changes: recreate the FTS table and its triggers in the same migration, in the right order (drop triggers, drop fts, alter content, recreate fts, rebuild, recreate triggers). A content table recreated without rebuilding leaves an empty index that answers every query with nothing.
5. Rebuild explicitly after a bulk restore if the triggers were not present: `INSERT INTO <fts>(<fts>) VALUES('rebuild')`.
6. Assert on results, not on the query plan: `assertEquals(1, dao.search("البطاطس").size)` and the expected row id. A `MATCH` that parses but returns nothing is the failure mode this skill exists for.
7. Keep the query sanitiser tested: FTS4 `MATCH` throws on unbalanced quotes; `OffSearch`/`FoodSearchDao` must escape user input. One test per hostile input (`"`, `*`, `NEAR(`, a lone `-`).

## Failure modes this prevents
- Arabic search silently returning nothing (F-06) because the index was never populated.
- A migration that recreates the content table and leaves the FTS table pointing at the old rowids.
- A restore that inserts rows but skips the `_fts` tables, leaving search empty until a reinstall.
- A `MATCH` syntax error surfacing as a crash on a quote character.

## Evidence required before done
- The query tests, quoted, with Arabic inputs and expected row ids.
- The three creation paths covered, by test name.
- The trigger state after each path (`SELECT name FROM sqlite_master WHERE type='trigger'`), quoted.
- A run id for the suite.

## Relation to the existing library
- Extends .github/skills/data/android-room-database (Room and FTS support) and team/skills/room-database: **this skill wins** on Arabic tokenising and the trigger/rebuild path in this repo. Use theirs for Room API detail.
- Extends team/skills/arabic-rtl-best-practices only for text normalisation questions, not for search indexing.
