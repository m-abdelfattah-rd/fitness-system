---
name: room-schema-change-gate
description: Use when a Room entity, DAO, index, trigger or column changes in this app, before the schema version is bumped and before the PR is opened. Covers the migration graph, what a generated migration cannot do, triggers and views that live outside the schema, binding instead of concatenating, and the timestamp and NOT IN traps that fail with no error. Reach for it when an upgrade reports no migration path, when a trigger exists on upgraded installs but not on fresh ones, when a DELETE "succeeds" and frees nothing, or when a day/hour breakdown is shifted by our own offset.
---

# A schema change is a migration plus a test plus a hash

Our database: `app/src/main/java/com/mohammad/sport/data/AppDb.kt`, currently `version = 4`, with hand-written `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4` registered through `addMigrations`. The app ships to one phone but keeps real data on it, so a lost migration is a lost diary.

**Source.** Traps adapted from `maxrave-dev/kotlin-footguns`, `data-layer-footguns/references/`: `room-migrations-at-scale.md`, `sql-not-in-nullable-trap.md`, `stored-timestamp-is-a-local-wall-clock.md`, `cascading-delete-ordering.md`. Rewritten against this repo.

## The gate

1. Every version either has its `N → N+1` edge or a direct edge that bridges the gap. A skipped edge orphans every install still on an older version.
2. Any migration whose body runs a `SELECT` before its DDL is hand-written. A generated migration only expresses a schema diff and will happily throw data away.
3. Triggers, views and pragmas are not in the schema Room migrates. They are created in an `onOpen` callback with `IF NOT EXISTS`, so running twice is harmless and fresh installs get them too.
4. Values in migration SQL are bound, never interpolated. The strings come out of the user's own database.
5. The exported schema JSON for the new version is committed under `app/schemas/com.mohammad.sport.data.AppDb/`, and its SHA-256 goes in the PR body.
6. A migration test upgrades a database from every shipped version to the new one and reads a row back.

## Traps

**A gap in the graph looks fine until an old install upgrades.** Reachability needs the consecutive chain; fan-in edges onto the new target are an optimisation on top, not a replacement.

**A trigger that only exists on upgraded databases.** Our one-active-fasting-session rule is enforced by `BEFORE INSERT/UPDATE` triggers because Room 2.6.1 refused a partial unique index (recorded in `team/log.md`, 2026-12-18 01:03). Those two triggers are created inside `MIGRATION_2_3` (`data/AppDb.kt:259-283`), and a fresh install at `version = 4` never runs that migration — so the rule holds on upgraded phones and is absent on a clean install. The FTS sync triggers already do it right: `ftsSyncCallback.onOpen` (`AppDb.kt:296`) calls `ensureFtsSyncTriggers`, which checks `sqlite_master` first. Move the fasting pair to the same callback.

**An exported schema that stops at an older version.** `app/schemas/com.mohammad.sport.data.AppDb/` holds only `3.json` while the code is at `version = 4`, and no test in `app/src/test` or `app/src/androidTest` uses `MigrationTestHelper`. Without the v4 export and a migration test, nothing proves that an install on v1, v2 or v3 still opens.

**`NOT IN` over a nullable column deletes nothing and reports success.** `OffSearchDao.trimProducts` / `trimQueries` use `NOT IN` over `barcode` (primary key) and `id` (primary key). That is safe today because both are `NOT NULL` — say so in a one-line comment, because the next column added to that subquery may be nullable and the statement will quietly match zero rows. For anything new, use `NOT EXISTS`.

**A stored time that is a wall clock, read as an instant.** A type converter chosen by the field's target type can encode the device wall clock as if it were UTC; a projection that types the field as `Long` skips the converter and applies the offset a second time. Decide per column — `fetched_at` is an instant, `date_epoch_day` is a civil date, the Hijri offset is a setting — and write the decision on the entity.

**Cascade order.** Deleting a parent before its children leaves orphans that no later query explains; delete children first, in one transaction, and test the count before and after.

## Verifying it

```bash
# 1. Version, edges and any destructive fallback
grep -n 'version =\|Migration(\|addMigrations\|fallbackToDestructiveMigration' app/src/main/java/com/mohammad/sport/data/AppDb.kt
# pass: version N, an edge for every version from 1 to N, no destructive fallback
```

```bash
# 2. Exported schema for the current version exists
ls app/schemas/com.mohammad.sport.data.AppDb/
# pass: the file name equals the version in AppDb.kt
```

```bash
# 3. Triggers and views created idempotently on open
grep -rn 'CREATE TRIGGER\|CREATE VIEW\|onOpen' app/src/main/java/com/mohammad/sport/data --include=*.kt
# pass: every CREATE has IF NOT EXISTS and lives in an onOpen callback
```

```bash
# 4. Migration test present and green
grep -rln 'MigrationTestHelper\|runMigrationsAndValidate' app/src/test app/src/androidTest --include=*.kt
gradle :app:testDebugUnitTest --no-daemon
# pass: a file is listed, and the test count from the run is in the PR body
```

```bash
# 5. No nullable column inside a NOT IN subquery
grep -rn 'NOT IN' app/src/main --include=*.kt
# pass: each hit's column is a primary key or NOT NULL, with a comment saying so
```
