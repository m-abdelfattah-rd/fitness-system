---
name: restore-atomicity
description: Use when changing how a backup is imported, when a restore can touch more than the database, or when a partial import could leave the app half-restored. Covers transactions, non-database stores, verification after restore, and the undo path.
---

# Restore atomicity

## When to use
- Changing `Backup.restore`, `ui/BackupIo.kt` or the backup screen's import path.
- A restore writes to DataStore, files, or an in-memory cache in addition to Room.
- Adding a table to the export (it becomes a table to delete and re-insert).
- After a user reports duplicated or missing data following an import.

**Not for**: the version contract (backup-format-compatibility), or schema migration (room-migration-gate).

## The state this skill exists to fix
`Backup.restore` already does the hard part: `db.withTransaction`, and a `mayHaveWritten` flag with a `NonCancellable` rollback of `UsualMealStore` when the non-database write happened before the failure. That is the pattern to keep and extend. What is missing:
- `restoreRawTables` deletes every writable table and re-inserts, then FTS content rebuilds through triggers; a failure midway leaves the transaction to roll back, but the code path has no post-restore verification.
- The rollback covers `UsualMealStore` only. Any other non-database state (DataStore settings, cached food list, assistant snapshot) is not covered.
- Nothing proves the restored database matches the file: the import returns success if no exception was thrown.

## The rule
A restore is all-or-nothing across every store it touches, and it ends with a verification that compares what is now in the database against the file. If verification fails, the transaction rolls back and the user is told nothing was changed.

## Steps
1. List every store the restore writes:
       grep -n "withTransaction\|restoreRawTables\|usualMeals\|dataStore\|SettingsStore\|prefs" app/src/main/java/com/mohammad/sport/data/Backup.kt app/src/main/java/com/mohammad/sport/ui/BackupIo.kt
2. Keep one transaction boundary around all database writes. A second `withTransaction` inside the first is a nested savepoint and hides the outer rollback; do not add one.
3. For each non-database store, capture the previous value before writing and restore it in the failure path, as `usualMeals.backupItems()` and `replaceFromBackup` already do. Extend the same `mayHaveWritten` guard to every store you add.
4. Verify after writing, inside the transaction:
       - row count per table in the file equals row count after insert (or the FTS shadow tables' exclusion rule holds)
       - one sentinel row per major table reads back with the expected primary key
   Fail the transaction if any count differs.
5. Test the failure path, not only the happy path: a fixture with a duplicate primary key, a row wider than its columns, or an unknown table, each asserting that the database is unchanged afterwards (compare a checksum of a few tables before and after).
6. Report to the user in two outcomes only: "restored, N rows in M tables" or "not restored, nothing changed". A partial state is a bug, so do not offer a third message.
7. Check the pre-restore safety net: does the app write an automatic backup before importing? `AutoBackup` runs weekly; a manual "backup now before import" step costs one file and makes a bad import recoverable.

## Failure modes this prevents
- A restore that fails halfway and leaves the user with half their meals, and no way back.
- DataStore settings and Room rows disagreeing after an import (theme, goals, water target).
- A restore that reports success while a table silently stayed empty.
- An import that duplicates rows because delete-then-insert ran twice.

## Evidence required before done
- The transaction boundary and the stores it covers, quoted.
- The failure-path test name and the before/after checksum or counts.
- The two user-facing messages.
- The run id of the suite that includes the failure test.

## Relation to the existing library
- Extends .github/skills/data/android-data-persistence and .github/skills/data/android-offline-first: they cover persistence and sync patterns; **this skill wins** on all-or-nothing restore semantics for this app. Use theirs for DAO and Flow design.
- Extends team/skills/room-database for Room transaction APIs.
