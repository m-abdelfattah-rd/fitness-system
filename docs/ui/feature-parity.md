# Feature parity — MyFitnessPal Premium + SparkyFitness

Baseline for the UI/UX stream. Every row says what we actually have, the file that
proves it, and nothing more. A row marked `missing` means no code was found for it in
this repo at the commit this file was added; a row marked `partial` means the code
covers part of the feature and the rest is named in the notes.

Sources for the two reference lists, read 19 December 2026:

- MyFitnessPal Premium feature list: <https://www.myfitnesspal.com/premium>
  (Nutrition & Weight Tracking, Exercise Tracking, AI Coach, Barcode Scan & Meal Scan,
  Voice Log, Macro Tracking with Custom Goals, Intermittent Fasting, ad-free logging,
  coaching based on what you log).
- SparkyFitness: <https://github.com/CodeWithCJ/SparkyFitness> README, "Core Features",
  integrations and optional AI sections.

Constraint that shapes several rows: the app has **no `INTERNET` permission** and must
keep it that way (`.github/copilot-instructions.md`). Anything that needs a cloud
service is `missing` by design, not by accident.

## MyFitnessPal Premium

| # | Feature | Status | Proof / what is missing |
|---|---------|--------|--------------------------|
| 1 | Nutrition tracking (food log, calories) | have | `data/entity/FoodEntryEntity.kt`, `ui/Content.kt` (`TodayContent`), `domain/FoodParser.kt` |
| 2 | Weight tracking | have | `data/entity/MeasurementEntity.kt`, `ui/Content.kt` (`WeightContent`) |
| 3 | Exercise tracking | partial | `ui/screens/ActiveWorkoutScreen.kt`, `data/entity/WorkoutSetEntity.kt` log strength sets; there is no cardio entry and logged exercise does not move the day's calorie target |
| 4 | AI Coach | partial | `domain/Assistant.kt` answers from the user's own numbers with rules; `LaptopModel` is an optional local model hook. No on-device LLM is wired, no conversation memory, no coaching plans |
| 5 | Barcode scan | partial | `domain/OffBarcode.kt` normalises and checksums EAN-8/UPC-A/EAN-13 and rate-limits Open Food Facts. No camera capture and no product lookup — the app cannot reach a barcode database offline |
| 6 | Meal scan (photo) | missing | no camera or ML code in the repo |
| 7 | Voice log | missing | no speech-to-text code in the repo |
| 8 | Macro tracking with custom goals | partial | `domain/Nutrition.kt` + `AppViewModel.computedTarget` derive protein/carb/fat targets from profile and goal; the user cannot set a custom split |
| 9 | Intermittent fasting | have | `domain/WaterFasting.kt`, `data/entity/FastingEntity.kt`, `data/entity/FastingPrefsEntity.kt`, `ui/WellnessScreens.kt` (`FastingScreen`) |
| 10 | Ad-free logging | have | no ad SDK in `app/build.gradle.kts`, no `INTERNET` permission |
| 11 | Coaching / insight from what you log | partial | `domain/Assistant.kt` (`AssistantTopic.SUMMARY`) summarises the day; no weekly analysis or trends |
| 12 | Custom daily calorie goal | partial | `data/entity/GoalsEntity.kt`, `ui/screens/GoalsScreen.kt` show the computed target; overriding it is not implemented |
| 13 | Food insights / weekly reports | missing | `ui/screens/DashboardScreen.kt` renders today only |

## SparkyFitness

| # | Feature | Status | Proof / what is missing |
|---|---------|--------|--------------------------|
| 14 | Nutrition tracking | have | `data/entity/FoodEntryEntity.kt`, `domain/FoodParser.kt`, `data/FoodCatalog.kt` |
| 15 | Exercise tracking | partial | as row 3 |
| 16 | Hydration | have | `data/entity/WaterEntity.kt`, `domain/WaterFasting.kt` (`WaterGoal`), `ui/WellnessScreens.kt` (`WaterTrackerContent`) |
| 17 | Sleep tracking | partial | `data/entity/SleepEntity.kt` stores sleep; no screen reads it and nothing imports it from the watch |
| 18 | Fasting | have | as row 9 |
| 19 | Mood tracking | missing | no mood entity or screen |
| 20 | Body measurements | have | `data/entity/MeasurementEntity.kt` (weight, fat, muscle, water, bone, BMR), `ui/Content.kt` (`WeightContent`) |
| 21 | Goal setting and daily check-ins | partial | `ui/screens/GoalsScreen.kt`; no daily check-in prompt or streak |
| 22 | Watch apps (Apple Watch / Wear OS) | missing | not a Wear OS module; `app/build.gradle.kts` has no wear target |
| 23 | Interactive charts and long-term reports | partial | `ui/screens/DashboardScreen.kt` calorie ring + macro bars, `WeightContent` history list; no chart over time |
| 24 | Multiple profiles / family access | missing | single `ProfileEntity` row, no profile switcher |
| 25 | Light and dark themes | partial | dark theme is now the default and complete (`ui/theme/Tokens.kt`); a light scheme exists but nothing switches to it at runtime |
| 26 | Accounts, OIDC, TOTP, passkey, MFA | missing | single-device app, no auth code |
| 27 | Wearable / health-platform sync (Health Connect, Garmin, Fitbit, Oura, Withings, COROS, Zepp, Apple Health) | missing | needs network + Play services; Huawei scale values are typed in or read from a report image |
| 28 | Food databases (Open Food Facts, USDA, FatSecret, Swiss, CNF, Livsmedelsverket, …) | partial | `app/src/main/assets/egypt-food-offline.json` (235 rows) with FAO/USDA Near East sources; `data/FoodDatasetUpgrade.kt` versions it. No online provider |
| 29 | Recipe managers (Mealie, Tandoor) | missing | `domain/RecipesQuickAdd.kt` covers local recipes and quick-add only |
| 30 | Exercise libraries (Free Exercise DB, wger) | have | `app/src/main/assets/offline-exercises.json`, `data/ExerciseCatalog.kt`, 28 bundled clips with `app/src/main/assets/offline-exercise-attribution.md` |
| 31 | Supplements / micronutrients (NIH DSLD) | missing | no micronutrient fields beyond the food macros |
| 32 | AI chat logging (SparkyAI, BYOK or local) | partial | `domain/Assistant.kt` answers questions; it cannot log food by chat, and no LLM is wired yet |
| 33 | CSV import and free export | partial | `data/Backup.kt`, `ui/BackupIo.kt` export/import full JSON with `backupFormatVersion`; no CSV |
| 34 | Home Assistant integration | missing | needs a server and network |
| 35 | MCP server / bring-your-own LLM | missing | no MCP code; the assistant is on-device rules only |
| 36 | Step tracking | missing | no step source: the watch data is not synced and the app has no sensor step counter |
| 37 | Medication tracking | missing | no entity or screen |
| 38 | Route and weather analysis | missing | needs network |

## Counts

**38 rows: have 9 · partial 14 · missing 15.**

- have: 1, 2, 9, 10, 14, 16, 18, 20, 30
- partial: 3, 4, 5, 8, 11, 12, 15, 17, 21, 23, 25, 28, 32, 33
- missing: 6, 7, 13, 19, 22, 24, 26, 27, 29, 31, 34, 35, 36, 37, 38

## What this means for the next builds

Ordered by what a MyFitnessPal user would notice first, not by effort:

1. **Custom macro split** (row 8) — the target is computed but not editable, and every
   macro UI already reads from it.
2. **Exercise moving the calorie budget** (row 3) — the data is logged and then ignored.
3. **Barcode entry without a camera** (row 5) — typing a barcode is offline-safe and the
   checksum code already exists; only a product table is missing.
4. **Sleep screen** (row 17) — the table exists and nothing shows it.
5. **Trends over time** (rows 13, 23) — the history is already in Room.
