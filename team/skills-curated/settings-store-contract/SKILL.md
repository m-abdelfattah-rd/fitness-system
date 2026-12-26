---
name: settings-store-contract
description: Use when adding a setting, a flag or a preference, or when a setting resets after an update. Keeps DataStore keys typed, defaulted once, migrated, and covered by a test that proves the value survives a restart and a restore.
---

# Settings and preferences contract

## When to use
- Adding a toggle, a unit choice, a goal override or any persisted preference.
- A setting resets after an update or a restore.
- Deciding between DataStore and Room.
- Working `data/SettingsStore.kt`, `data/entity/PrefsEntity.kt` or `ui/screens/SettingsScreen.kt`.

**Not for**: user data that belongs in Room (room-migration-gate), or backup format (backup-format-compatibility).

## The state this skill exists to fix
Settings live in two places: `data/SettingsStore.kt` (DataStore) and Room tables `user_preferences`, `user_fasting_preferences` and `goals` — two of which are among the 11 tables no DAO reads or writes. `SettingsStoreTest.kt` and `SettingsWiringTest.kt` exist, and #246 ("backup carries user settings") is open because settings are not fully covered by the backup. So "where does this setting live" currently has three possible answers, one of them dead.

## The rule
One store owns user settings: DataStore for flags and small values, Room for anything that must be backed up as data or queried. A key is written once with a type and a default, its name never changes without a migration, and a test proves the value survives process restart and backup round-trip.

## Steps
1. Decide the store with a rule you can state in one line:
   - DataStore: a flag or a small scalar that the app reads at startup and does not query (theme, first-run complete, last backup time).
   - Room: anything a screen lists, aggregates, or that the backup must carry as rows (goals, fasting preferences, water goal).
2. Read the current keys before adding one:
       grep -n "preferencesDataStore\|stringPreferencesKey\|booleanPreferencesKey\|intPreferencesKey\|longPreferencesKey" app/src/main/java/com/mohammad/sport/data/SettingsStore.kt
3. Name the key, the type and the default in one place, and never read it anywhere else with a fallback default:
       val THEME = stringPreferencesKey("theme")            // default decided in SettingsStore, once
4. Migrate, do not rename silently: a renamed key needs a read of the old key on first access and a write of the new one, plus a test that starts from the old key.
5. Keep the two stores from duplicating a value. If a Room table holds `user_preferences` and DataStore also holds a theme, one of them is a bug (room-dead-table-audit).
6. Include the setting in the backup if losing it would annoy the user: #246 is the open work for this, and `Backup.exportTables` already exports every table, so a DataStore value needs an explicit DTO field.
7. Test: set, restart the process (recreate the store), read back; then export, wipe, import, read back.

## Failure modes this prevents
- A setting that resets because the default was written on every read.
- Two stores for the same value, one of them never updated.
- A renamed key that silently loses the user's choice.
- A backup that restores meals but not the theme or the goals.

## Evidence required before done
- The store decision for the new setting, in one line.
- The key name, type and default, quoted.
- The restart test and the backup round-trip test, by name.
- The migration path if a key changed.

## Relation to the existing library
- Extends team/skills/android-local-persistence-datastore and .github/skills/data/android-local-persistence-datastore: they cover DataStore mechanics; **this skill wins** on which store owns what in this app, and it names the duplication. Use theirs for API details.
- Extends .github/skills/data/android-data-persistence for the Room side.
