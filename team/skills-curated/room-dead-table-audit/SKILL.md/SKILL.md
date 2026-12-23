---
name: room-dead-table-audit
description: Use when auditing the Room schema, before a schema change, or when nobody can say which tables the app actually uses. Counts tables and DAOs that nothing reads or writes, and forces a decision on each one instead of letting it rot.
---

# Room dead-table audit

## When to use
- Before changing the schema (pairs with room-migration-gate).
- A migration or backup needs to know which tables matter.
- Someone asks "why are there 37 tables?".
- Before a release: dead tables inflate backup, migration and review cost.

**Not for**: writing the migration itself, or the backup format contract (room-backup-coupling, backup-format-compatibility).

## The state this skill exists to fix
Measured on main (23 Dec 2026): 37 `@Entity` tables, 23 DAO accessors on `AppDb`, and:

- **11 tables that no DAO reads or writes at all**: `check_in_measurements`, `exercise_entry_sets`, `exercises`, `fasting_logs`, `food_variants`, `goals`, `meal_types`, `sleep_entries`, `user_fasting_preferences`, `user_preferences`, `water_intake`.
- **4 DAOs with no production call site**: `usdaFoodDao`, `swarmProfileDao`, `swarmFoodDao`, `swarmFoodEntryDao`.
- Several near-duplicate table pairs that suggest two generations of schema living together: `food`/`foods`, `profile`/`profiles`, `meal_entry`/`food_entries`, `water_entry`/`water_intake`, `weight_entry`, `fasting_logs` vs `fast_session`, `exercises` vs `exercise_entries`.

A dead table is not neutral: it is exported by `Backup.exportTables`, it must be migrated, and it makes every "which table holds X" question slower.

## The rule
Every table has a reader and a writer in production code, or a recorded reason to exist with an issue and an owner. The audit is a script, not a memory, and it runs before any schema change.

## Steps
1. List the tables from the entities, not from the schema JSON (which lags a bump):
       grep -rho 'tableName = "[a-z_0-9]*"' app/src/main/java/com/mohammad/sport/data | sed 's/tableName = //' | tr -d '"' | sort -u > /tmp/tables.txt
       wc -l /tmp/tables.txt
2. For each table, count references inside files that declare a DAO (`@Dao`):
       python3 - <<'PY'
       import re,glob
       src={p:open(p,encoding='utf-8').read() for p in glob.glob('app/src/main/java/com/mohammad/sport/**/*.kt',recursive=True)}
       dao="\n".join(t for t in src.values() if '@Dao' in t)
       for t in open('/tmp/tables.txt').read().split():
           if len(re.findall(r'\b'+re.escape(t)+r'\b',dao))==0: print("no dao:",t)
       PY
3. For each DAO accessor, count production call sites (a hit in `AppDb.kt` is the declaration, not a call):
       python3 - <<'PY'
       import re,glob
       src={p:open(p,encoding='utf-8').read() for p in glob.glob('app/src/main/java/com/mohammad/sport/**/*.kt',recursive=True)}
       appdb='app/src/main/java/com/mohammad/sport/data/AppDb.kt'
       for a in re.findall(r'abstract fun (\w+Dao)\(\)',src[appdb]):
           n=sum(len(re.findall(r'\.'+a+r'\(\)',t)) for p,t in src.items() if p!=appdb)
           if n==0: print("no prod call:",a)
       PY
4. Classify each table: **live** (read and written), **write-only** (seeded or imported, never shown), **read-only** (shown, never updated), **dead**. Only "live" is a normal state; the other three need a decision.
5. Decide per table, and record it in the PR body: wire it (with the screen that will show it), delete it (with the migration that drops it), or keep it with an issue number and a date. "Later" is not a decision.
6. Deleting a table is a schema change: follow room-migration-gate, add the `DROP TABLE` in a migration, remove the entity, DAO and any backup reference, and re-run the audit to show the count dropped.
7. Re-run the audit after the change and paste both counts. The number is the evidence.

## Failure modes this prevents
- Two generations of schema (`food` and `foods`) both maintained, both migrated, one of them invisible.
- Backup size and restore time growing with tables nobody reads.
- A migration written for a table that no longer has a reader, hiding a real break in the tables that matter.
- "We have a table for that" turning out to be false at feature time.

## Evidence required before done
- The audit output: table count, list of tables with no DAO, list of DAOs with no production call.
- The classification table for the tables in scope.
- The decision per table with issue numbers.
- Post-change counts, and the migration name if anything was dropped.

## Relation to the existing library
- Extends team/skills/room-schema-change-gate and .github/skills/data/android-room-database: they cover how to change the schema safely; **this skill wins** on which tables should exist at all, and it carries the measured inventory. Use theirs for migration mechanics.
- Extends .github/skills/data/android-data-persistence for the general entity/DAO/repository shape.
