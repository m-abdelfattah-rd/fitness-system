---
mode: agent
description: Change the Room schema or a DAO and ship a safe migration
---
Read `team/skills/room-database/SKILL.md` before you start.

Change: <what entity/column/DAO changes and why>.

Do this:
1. Bump the database version in `data/AppDb.kt` and write an explicit `Migration` from the previous version. No destructive fallback, ever.
2. Add a migration test that opens the old schema, seeds a real row, migrates, and asserts the row and its totals survived.
3. Check every reader: `data/Daos.kt`, `data/Backup.kt`, and the seed/upgrade path in `data/Seed.kt` and `data/FoodDatasetUpgrade.kt`. If the backup JSON shape changes, bump `backupFormatVersion` and keep old files readable.
4. Run `gradle :app:testDebugUnitTest --no-daemon` and report counts, plus the migration test name.

Rules: a stored day's totals must not change after migration; `kcal` stays as stored and is never recomputed from macros; unmatched rows go to the confirmation list instead of being dropped silently.
