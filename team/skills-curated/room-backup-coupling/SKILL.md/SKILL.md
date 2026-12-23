---
name: room-backup-coupling
description: Use whenever a schema change and the backup format have to move together: the backup exports raw table rows, so the Room schema IS the backup format, and this skill keeps that coupling explicit instead of discovering it on a user's restore.
---

# Room schema and backup are one contract

## When to use
- Any schema change (with room-migration-gate).
- Any change to `data/Backup.kt`, `exportTables`, `restoreRawTables`, `AutoBackup`, `ExternalBackup`.
- Before bumping `backupFormatVersion`.
- When a restore fails with "Column mismatch" or "Unknown table in backup".

**Not for**: the version policy itself (backup-format-compatibility), or restore rollback semantics (restore-atomicity).

## The state this skill exists to fix
`data/Backup.kt` exports the database as raw rows: `exportTables(db)` walks `sqlite_master`, reads `SELECT * FROM` each table, and stores `RawTableDto(name, columns, rows)`. Restore does the inverse and validates hard:

    val existing = requireNotNull(current[table.name]) { "Unknown table in backup: ${table.name}" }
    require(existing.columns == table.columns) { "Column mismatch for ${table.name}" }

So the backup format is not a stable DTO: it is the schema, column names and column order. Every `ALTER TABLE ... ADD COLUMN`, every rename, every new table breaks restore of every older file, and the message the user sees comes from `require` (see arabic-ui-copy-review for the wording problem). `BackupAllTablesTest.kt` exists to prove the round trip on the current schema; it does not prove that yesterday's file still restores.

## The rule
A schema change and the backup format move in the same PR, and the PR states which of two things it did:
- **compatible**: the change is additive with defaults and an older backup still restores (because restore tolerates a missing trailing column), or
- **breaking**: older backups are refused with a message that names the version, and a migration path exists (import through the previous app version, or a converter).

Silence is not an option, and neither is a generic error.

## Steps
1. Read the coupling before changing it:
       grep -n "exportTables\|restoreRawTables\|backupFormatVersion\|Column mismatch\|Unknown table" app/src/main/java/com/mohammad/sport/data/Backup.kt
       grep -rn "schema =\|backupFormatVersion" app/src/main --include=*.kt
2. For every schema change in the PR, answer: does `restoreRawTables` still accept a file written before this change? Write the answer in the PR body, one line per table touched.
3. Make additive changes actually additive: append the column at the end of the entity (Room orders columns by declaration), give it a default, and relax the restore check to a subset comparison that allows a missing trailing column, filled with the column default. Do not relax it to "any columns".
4. For a breaking change, bump `backupFormatVersion` and make `decode` reject with a message that names the file's version and the app's, not `Unsupported backup format`. Add the mapping from old version to what the user can do.
5. Add the test that would have caught the last slice's failure: a checked-in backup fixture from the previous version, restored by the current build, asserting row counts per table. `BackupAllTablesTest.kt` is the shape; the fixture is what is missing.
6. Include the version in the export filename and in `AutoBackup` (`data/AutoBackup.kt` writes into `auto-backup/` with a date), so a user can tell which file belongs to which version.
7. When a table is dropped (room-dead-table-audit), decide whether restore ignores it (yes, for an old file) or refuses (only with a version bump and a message).

## Failure modes this prevents
- A format bump that silently rejects every older backup, which is the failure the last slice hit.
- A "Column mismatch for foods" message shown to a user with no next step.
- A new table that makes every previous backup unrestorable, discovered after a phone reset.
- A round-trip test that only ever proves the current schema against itself.

## Evidence required before done
- The one-line compatibility statement per table changed.
- The test with a previous-version fixture, its name and run id.
- The user-facing message for a refused file, quoted.
- If breaking: the version bump, the decode change, and the documented recovery path.

## Relation to the existing library
- Extends team/skills/room-schema-change-gate (schema safety) and .github/skills/data/android-serialization-offline-sync (serialization and cache contract): **this skill wins** on the fact that raw-table export makes schema and backup one contract. Use theirs for migration mechanics and serializer choice.
- Extends .github/skills/data/android-data-persistence for repository-level persistence design.
