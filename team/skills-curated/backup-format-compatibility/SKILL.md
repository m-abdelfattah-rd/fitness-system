---
name: backup-format-compatibility
description: Use before bumping backupFormatVersion, before changing the backup DTOs or the raw-table export, and when a user reports that a backup will not restore. Defines the version matrix, the fixtures and the refusal message that keep old backups usable.
---

# Backup format compatibility

## When to use
- Bumping `Backup.backupFormatVersion` (currently 4).
- Adding, removing or renaming a field in `BackupFile`, `ProfileDto`, `FoodDto`, `MealDto`, `WeightDto`, `RawTableDto`.
- A restore fails, or a user asks "will my old backup still work".
- After a schema change (room-backup-coupling).

**Not for**: rollback and atomicity during a restore (restore-atomicity), or the schema migration itself (room-migration-gate).

## The state this skill exists to fix
`data/Backup.kt`:

    const val backupFormatVersion = 4
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }
    fun decode(text: String) = json.decodeFromString<BackupFile>(text).also {
        require(it.schema in 1..backupFormatVersion) { "Unsupported backup format" }
    }

Three behaviours combine badly:
- `ignoreUnknownKeys = true`: a file written by a newer app loses the fields this build does not know, silently.
- `require(schema in 1..backupFormatVersion)`: an older app refuses a newer file with a message that names neither version.
- `restoreRawTables` requires an exact column list: a newer schema refuses an older file with "Column mismatch for <table>".

So a version bump silently rejects older backups in one direction and silently truncates in the other. That is the failure the last slice tripped on.

## The rule
The format is a contract with three promises, each tested:
1. A file from version N-1 restores on the current build, or is refused with a message that says why and what to do.
2. A file from a newer version than this build is refused before anything is written.
3. A field this build does not understand is either preserved on re-export or reported, never silently dropped.

## Steps
1. Inventory the versions in the wild: which `schema` values exist in `data/Backup.kt` history, and which the user actually has (the app's `auto-backup/` directory on the phone, and any files exported to Downloads).
2. Keep one fixture per version under `app/src/test/resources/backups/` named `backup-v1.json` ... `backup-v4.json`, each small but exercising every table group: profile, foods, meals, weights, usual meals, raw tables.
3. Write the matrix test:
       for (fixture in listOf("v1","v2","v3","v4")) {
           val file = readResource("backups/backup-$fixture.json")
           val restored = runCatching { Backup.decode(file) }
           // either restores with the expected row counts, or refuses with a named reason
       }
   A matrix that only tests the current version against itself is the test this skill exists to replace.
4. On a bump: increment `backupFormatVersion`, add the fixture for the new version, and update the matrix. Then decide, explicitly, whether older files still restore. If they do not, the refusal message must name both versions and the recovery path (see arabic-ui-copy-review for tone).
5. Replace the generic refusal with a typed one:
       throw BackupVersionException(fileVersion = it.schema, appVersion = backupFormatVersion)
   and render it in `ui/BackupIo.kt` / the backup screen as Arabic text that says what happened.
6. For unknown keys: keep `ignoreUnknownKeys = true` for forward tolerance, but add a check that re-export after import does not silently lose a table (`tables` list comparison), or drop the tolerance and refuse unknown keys with a message. Pick one and test it.
7. Re-run the matrix after the schema change and paste the table in the PR: version × restores × row counts.

## Failure modes this prevents
- The failure that stopped the last slice: a format bump that rejects older backups with no path forward.
- A newer file partially imported by an older build, losing rows nobody counted.
- A generic "Unsupported backup format" shown to a user whose data is at stake.
- A compatibility test that proves nothing because it only ever uses the current version.

## Evidence required before done
- The matrix table: each version, restored or refused, with row counts or the reason.
- The fixture paths committed.
- The refusal message, quoted, in Arabic.
- The test name and run id.

## Relation to the existing library
- Extends team/skills/room-schema-change-gate and .github/skills/data/android-serialization-offline-sync: they cover schema safety and serialization; **this skill wins** on the version matrix and the user-facing refusal. Use theirs for kotlinx.serialization configuration details.
- Extends .github/skills/process/deprecation-and-migration for the general "old clients" reasoning.
