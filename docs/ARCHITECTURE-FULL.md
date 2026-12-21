# ARCHITECTURE-FULL — fitness-system (مسودة)

> الحالة: مسودة للمراجعة، ليست مدمجة في الريبو. المصدر: `m-abdelfattah-rd/fitness-system` فرع `main` عند `ba69e9e4591f896115235f87e5c9f9950b8c3b25` (دمج #226، P0-6 خمس تبويبات).
>
> **طريقة التحقق وحدودها (مهم):** شجرة الملفات وأحجامها عند `ba69e9e` قُرئت عبر GitHub connector. أثناء جلب محتوى الملفات بالتوازي ردّ GitHub بـ HTTP 429، فتوقف أي طلب جديد للموفر في هذه المهمة. المحتوى المفصّل أدناه مأخوذ من نسخ محلية سابقة **حجمها مطابق بالبايت** لحجم الملف في شجرة `ba69e9e` (منها `AppDb.kt` 30832 بايت، `schemas/.../6.json` 76385، `Backup.kt`، `AppRepositories.kt`، `Screens.kt`، `app/build.gradle.kts` 4602). تطابق الحجم دليل قوي لا برهان تطابق محتوى. كل ما لم يتوفر له نسخة مطابقة الحجم موسوم **غير موثق**، ووجود الملف وحجمه فقط هما الموثقان من الشجرة.

## 1. نظرة عامة

تطبيق Android أصلي (Kotlin + Jetpack Compose + Material3)، عربي RTL، offline-first، لمستخدم واحد. `applicationId = com.mohammad.sport`، `compileSdk/targetSdk = 34`، `minSdk = 26`، `versionName = 0.1.0`، `versionCode` من متغير بيئة `APP_VERSION_CODE` أو 1. لا خادم ولا حسابات في الكود الموثق؛ الشبكة الوحيدة الموثقة هي Open Food Facts (بحث/باركود) عبر `HttpTransport`. الاعتماديات الأساسية: Room 2.6.1 (KSP، `room.schemaLocation = app/schemas`)، DataStore 1.1.7، kotlinx-serialization-json 1.7.3، lifecycle-viewmodel/runtime-compose 2.8.7، activity-compose 1.9.3، Roborazzi 1.32.2 للاختبارات. **لا توجد أي اعتماد ML Kit/OCR في `app/build.gradle.kts`** (انظر §9).

```mermaid
flowchart TD
    UI["ui/ Compose screens + AppViewModel (StateFlow)"]
    REPO["data/repo/AppRepositories.kt<br/>AppRepository + FoodSearch/Barcode/Recipe/Water/Fasting"]
    DOM["domain/ Nutrition, FoodParser, OffBarcode, OffSearch,<br/>RecipesQuickAdd, StrengthTrends, WaterFasting, HuaweiImport, BleWatch"]
    DB[("Room AppDb v6 — sport.db — 37 جدول")]
    DS["DataStore — SettingsStore (غير موثق التفاصيل)"]
    ASSETS["assets: egypt-food-offline.json, foods_ar.json,<br/>offline-exercises.json + 28 فيديو res/raw"]
    OFF["Open Food Facts (شبكة اختيارية)"]
    BLE["BLE: ميزان Hagrid + ساعة Huawei (غير موثق التفاصيل)"]
    UI --> REPO --> DB
    UI --> DOM
    REPO --> DOM
    REPO --> OFF
    ASSETS --> REPO
    BLE --> REPO
    UI --> DS
```

الطبقات في `app/src/main/java/com/mohammad/sport/`: `data/` (Room, DAOs, backup, BLE, repo)، `domain/` (منطق نقي قابل للاختبار)، `ui/` (شاشات + `AppViewModel` + ثيم). لا مكتبة تنقّل: التوجيه سلسلة نصية `tab` داخل `Screens.kt` (موثق). الاختبارات: 64 ملف اختبار في الشجرة (unit + androidTest + Roborazzi screenshot) — العدد من شجرة `ba69e9e`، محتواها غير موثق هنا إلا ما ذُكر.

## 2. قاعدة البيانات — Room v6

`AppDb` (`data/AppDb.kt`): `APP_DB_SCHEMA_VERSION = 6`، `exportSchema = true`، `@TypeConverters(FoodConverters::class)`، قاعدة `sport.db`، singleton بـ double-checked locking، `addMigrations(*MIGRATIONS)` + `ftsSyncCallback`، **بدون** `fallbackToDestructiveMigration` (غيابها موثق في ملف مطابق الحجم). مخططات مصدّرة موجودة في الريبو: `3.json` و`4.json` و`5.json` و`6.json` فقط (لا 1/2).

**ازدواج المخطط (حقيقة معمارية مركزية):** الـ37 جدولًا مجموعتان متوازيتان لا علاقات FK بينهما:
- **المجموعة الأصلية (19):** `profile, food, meal_entry, weight_entry, food_dataset, off_product, off_product_fts, barcode_pending, usda_food, usda_food_fts, search_cache, recipe, recipe_ingredient, recipe_step, water_entry, water_goal, fast_protocol, fast_session, fast_day_log` — كياناتها في `data/Entities.kt` و`data/Phase2Entities.kt` (الثاني غير موثق المحتوى؛ جداوله موثقة من `6.json`).
- **مجموعة swarm (18):** `profiles, user_preferences, foods, food_variants, food_entries, meal_types, exercises, exercise_entries, exercise_entry_sets, check_in_measurements, water_intake, sleep_entries, fasting_logs, user_fasting_preferences, goals, daily_wellness, gym_sessions, gym_session_sets` — كياناتها في `data/entity/*.kt` (ملفات موجودة في الشجرة، محتواها غير موثق؛ الجداول والأعمدة موثقة من `6.json`، وقائمة الكيانات موثقة من `AppDb.kt`).

DAOs المكشوفة من `AppDb`: 16 أصلية (`profile, food, meal, weight, foodDataset, offProduct, barcodePending, usdaFood, foodSearch, searchCache, offSearch, recipe, water, fastProtocol, fastSession, fastDayLog`) + 7 swarm (`swarmProfile, swarmFood, swarmFoodEntry, workout, dailyWellness, gymSession, gymSessionSet`). باقي جداول swarm بلا DAO مكشوف من `AppDb` في النسخة الموثقة.

العلاقات الصريحة (FK) ثلاثة فقط في المخطط كله: `recipe_ingredient.recipe_id → recipe.id` و`recipe_step.recipe_id → recipe.id` (CASCADE)، و`fast_session.protocol_id → fast_protocol.id` (NO ACTION). كل ربط آخر (مثل `meal_entry.foodId`، `food.copyOfId`، `gym_session_sets.sessionId`) منطقي بلا قيد قاعدة بيانات.

```mermaid
erDiagram
    recipe ||--o{ recipe_ingredient : "FK CASCADE"
    recipe ||--o{ recipe_step : "FK CASCADE"
    fast_protocol ||--o{ fast_session : "FK NO ACTION"
    food ||..o{ meal_entry : "ربط منطقي foodId"
    food ||..o{ food : "copyOfId نسخة USER_COPY"
    gym_sessions ||..o{ gym_session_sets : "ربط منطقي sessionId"
    off_product ||..|| off_product_fts : "FTS triggers"
    usda_food ||..|| usda_food_fts : "FTS triggers"
```

FTS: جدولا `off_product_fts` و`usda_food_fts` بلا PK في المخطط، والمزامنة بـ triggers تُنشأ في `ftsSyncCallback.onOpen` (`createFtsSyncTriggers`: before_delete/before_update/after_insert/after_update). تعليق في الكود يوثق أن قاعدة «جلسة صيام نشطة واحدة» نُقلت إلى `onOpen` لأنها كانت في `MIGRATION_2_3` فقط فلا تصل للتنصيبة الجديدة.

### 3.1 الجداول الـ37 — كل عمود ونوعه (من `app/schemas/.../6.json`)

إصدار المخطط 6، identityHash `3f8276314af303390497dea2e4c66840`. النوع = SQLite affinity كما في ملف المخطط. `PK` مفتاح أساسي، `NN` NOT NULL.

#### 1. `profile` (7 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | INTEGER | ✓ | ✓ |  |
| `sex` | TEXT | ✓ |  |  |
| `birthYear` | INTEGER | ✓ |  |  |
| `heightCm` | REAL | ✓ |  |  |
| `activity` | TEXT | ✓ |  |  |
| `goal` | TEXT | ✓ |  |  |
| `targetKcalOverride` | INTEGER |  |  |  |

#### 2. `food` (16 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | TEXT | ✓ | ✓ |  |
| `nameAr` | TEXT | ✓ |  |  |
| `nameEn` | TEXT |  |  |  |
| `kcal100` | REAL | ✓ |  |  |
| `protein100` | REAL | ✓ |  |  |
| `carbs100` | REAL | ✓ |  |  |
| `fat100` | REAL | ✓ |  |  |
| `defaultPortionGrams` | REAL |  |  |  |
| `portionLabel` | TEXT |  |  |  |
| `source` | TEXT | ✓ |  |  |
| `barcode` | TEXT |  |  |  |
| `aliasesAr` | TEXT | ✓ |  | '[]' |
| `kind` | TEXT | ✓ |  | 'legacy' |
| `sourceNote` | TEXT |  |  |  |
| `sourceLabel` | TEXT | ✓ |  | 'إدخال يدوي' |
| `copyOfId` | TEXT |  |  |  |

#### 3. `meal_entry` (14 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | TEXT | ✓ | ✓ |  |
| `dateEpochDay` | INTEGER | ✓ |  |  |
| `meal` | TEXT | ✓ |  |  |
| `foodId` | TEXT | ✓ |  |  |
| `grams` | REAL | ✓ |  |  |
| `loggedAt` | INTEGER | ✓ |  |  |
| `nutritionFoodId` | TEXT |  |  |  |
| `source_type` | TEXT |  |  |  |
| `source_id` | TEXT |  |  |  |
| `quantity_g` | REAL |  |  |  |
| `kcal` | REAL |  |  |  |
| `protein_g` | REAL |  |  |  |
| `carbs_g` | REAL |  |  |  |
| `fat_g` | REAL |  |  |  |

#### 4. `weight_entry` (10 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | TEXT | ✓ | ✓ |  |
| `dateEpochDay` | INTEGER | ✓ |  |  |
| `weightKg` | REAL | ✓ |  |  |
| `bodyFatPct` | REAL |  |  |  |
| `musclePct` | REAL |  |  |  |
| `waterPct` | REAL |  |  |  |
| `boneKg` | REAL |  |  |  |
| `bmrKcal` | INTEGER |  |  |  |
| `source` | TEXT | ✓ |  |  |
| `reportImageUri` | TEXT |  |  |  |

#### 5. `food_dataset` (4 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | INTEGER | ✓ | ✓ |  |
| `version` | TEXT | ✓ |  |  |
| `sourceDigestsJson` | TEXT | ✓ |  |  |
| `needsReviewIds` | TEXT | ✓ |  |  |

#### 6. `off_product` (23 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `barcode` | TEXT | ✓ | ✓ |  |
| `name` | TEXT |  |  |  |
| `brand` | TEXT |  |  |  |
| `quantity_text` | TEXT |  |  |  |
| `serving_quantity_g` | REAL |  |  |  |
| `kcal_100g` | REAL |  |  |  |
| `kcal_source_value` | REAL |  |  |  |
| `kcal_source_unit` | TEXT |  |  |  |
| `kcal_derived` | INTEGER | ✓ |  | 0 |
| `protein_100g` | REAL |  |  |  |
| `carbs_100g` | REAL |  |  |  |
| `fat_100g` | REAL |  |  |  |
| `fiber_100g` | REAL |  |  |  |
| `sugar_100g` | REAL |  |  |  |
| `salt_100g` | REAL |  |  |  |
| `serving_weight_g` | REAL |  |  |  |
| `serving_weight_src` | TEXT |  |  |  |
| `image_url` | TEXT |  |  |  |
| `source` | TEXT | ✓ |  |  |
| `is_partial` | INTEGER | ✓ |  | 0 |
| `fetched_at` | INTEGER | ✓ |  |  |
| `last_modified_t` | INTEGER |  |  |  |
| `raw_json` | TEXT |  |  |  |

Index: `idx_off_product_name` على (name).

#### 7. `off_product_fts` (2 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `name` | TEXT |  |  |  |
| `brand` | TEXT |  |  |  |

#### 8. `barcode_pending` (4 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `barcode` | TEXT | ✓ | ✓ |  |
| `first_seen_at` | INTEGER | ✓ |  |  |
| `attempts` | INTEGER | ✓ |  | 0 |
| `last_try_at` | INTEGER |  |  |  |

#### 9. `usda_food` (9 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `fdc_id` | INTEGER | ✓ | ✓ |  |
| `description` | TEXT | ✓ |  |  |
| `data_type` | TEXT | ✓ |  |  |
| `kcal_100g` | REAL |  |  |  |
| `protein_100g` | REAL |  |  |  |
| `carbs_100g` | REAL |  |  |  |
| `fat_100g` | REAL |  |  |  |
| `fiber_100g` | REAL |  |  |  |
| `sugar_100g` | REAL |  |  |  |

#### 10. `usda_food_fts` (1 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `description` | TEXT |  |  |  |

#### 11. `search_cache` (5 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | INTEGER | ✓ | ✓ |  |
| `query_norm` | TEXT | ✓ |  |  |
| `source` | TEXT | ✓ |  |  |
| `result_json` | TEXT | ✓ |  |  |
| `fetched_at` | INTEGER | ✓ |  |  |

Index: `idx_search_cache_q` على (query_norm, source) UNIQUE.

#### 12. `recipe` (10 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | INTEGER | ✓ | ✓ |  |
| `name` | TEXT | ✓ |  |  |
| `servings` | REAL | ✓ |  | 1 |
| `total_weight_g` | REAL |  |  |  |
| `kcal_per_serving` | REAL |  |  |  |
| `protein_per_serving` | REAL |  |  |  |
| `carbs_per_serving` | REAL |  |  |  |
| `fat_per_serving` | REAL |  |  |  |
| `created_at` | INTEGER | ✓ |  |  |
| `updated_at` | INTEGER | ✓ |  |  |

#### 13. `recipe_ingredient` (11 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | INTEGER | ✓ | ✓ |  |
| `recipe_id` | INTEGER | ✓ |  |  |
| `position` | INTEGER | ✓ |  |  |
| `name` | TEXT | ✓ |  |  |
| `source_type` | TEXT | ✓ |  |  |
| `source_id` | TEXT |  |  |  |
| `quantity_g` | REAL | ✓ |  |  |
| `kcal_100g` | REAL |  |  |  |
| `protein_100g` | REAL |  |  |  |
| `carbs_100g` | REAL |  |  |  |
| `fat_100g` | REAL |  |  |  |

FK: `recipe_id` → `recipe(id)` ON DELETE CASCADE ON UPDATE NO ACTION.

Index: `idx_recipe_ing_recipe` على (recipe_id, position).

#### 14. `recipe_step` (4 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | INTEGER | ✓ | ✓ |  |
| `recipe_id` | INTEGER | ✓ |  |  |
| `position` | INTEGER | ✓ |  |  |
| `text` | TEXT | ✓ |  |  |

FK: `recipe_id` → `recipe(id)` ON DELETE CASCADE ON UPDATE NO ACTION.

Index: `idx_recipe_step` على (recipe_id, position).

#### 15. `water_entry` (5 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | INTEGER | ✓ | ✓ |  |
| `ts` | INTEGER | ✓ |  |  |
| `local_date` | TEXT | ✓ |  |  |
| `amount_ml` | INTEGER | ✓ |  |  |
| `source` | TEXT | ✓ |  | 'quick' |

Index: `idx_water_date` على (local_date, ts).

#### 16. `water_goal` (3 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | INTEGER | ✓ | ✓ |  |
| `goal_ml` | INTEGER | ✓ |  |  |
| `effective_from` | TEXT | ✓ |  |  |

#### 17. `fast_protocol` (6 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | INTEGER | ✓ | ✓ |  |
| `name` | TEXT | ✓ |  |  |
| `fast_hours` | REAL | ✓ |  |  |
| `eat_hours` | REAL | ✓ |  |  |
| `start_local` | TEXT | ✓ |  |  |
| `is_active` | INTEGER | ✓ |  | 0 |

#### 18. `fast_session` (8 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | INTEGER | ✓ | ✓ |  |
| `protocol_id` | INTEGER |  |  |  |
| `started_at` | INTEGER | ✓ |  |  |
| `expected_end` | INTEGER | ✓ |  |  |
| `ended_at` | INTEGER |  |  |  |
| `status` | TEXT | ✓ |  |  |
| `end_reason` | TEXT |  |  |  |
| `local_date` | TEXT | ✓ |  |  |

FK: `protocol_id` → `fast_protocol(id)` ON DELETE NO ACTION ON UPDATE NO ACTION.

Index: `idx_fast_date` على (local_date).

#### 19. `fast_day_log` (8 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | INTEGER | ✓ | ✓ |  |
| `hijri_date` | TEXT | ✓ |  |  |
| `gregorian_date` | TEXT | ✓ |  |  |
| `offset_used` | INTEGER | ✓ |  |  |
| `status` | TEXT | ✓ |  |  |
| `is_ramadan` | INTEGER | ✓ |  | 0 |
| `note` | TEXT |  |  |  |
| `updated_at` | INTEGER | ✓ |  |  |

Index: `idx_fast_day` على (hijri_date) UNIQUE.

#### 20. `profiles` (9 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | TEXT | ✓ | ✓ |  |
| `displayName` | TEXT | ✓ |  |  |
| `sex` | TEXT |  |  |  |
| `birthYear` | INTEGER |  |  |  |
| `heightCm` | REAL |  |  |  |
| `activityLevel` | TEXT |  |  |  |
| `goal` | TEXT |  |  |  |
| `createdAt` | INTEGER | ✓ |  |  |
| `updatedAt` | INTEGER | ✓ |  |  |

#### 21. `user_preferences` (8 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | TEXT | ✓ | ✓ |  |
| `profileId` | TEXT | ✓ |  |  |
| `unitSystem` | TEXT | ✓ |  |  |
| `locale` | TEXT | ✓ |  |  |
| `theme` | TEXT | ✓ |  |  |
| `calorieGoal` | INTEGER |  |  |  |
| `waterGoalMl` | INTEGER |  |  |  |
| `updatedAt` | INTEGER | ✓ |  |  |

#### 22. `foods` (13 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | TEXT | ✓ | ✓ |  |
| `name` | TEXT | ✓ |  |  |
| `nameEn` | TEXT |  |  |  |
| `brand` | TEXT |  |  |  |
| `kcalPer100` | REAL | ✓ |  |  |
| `proteinPer100` | REAL | ✓ |  |  |
| `carbsPer100` | REAL | ✓ |  |  |
| `fatPer100` | REAL | ✓ |  |  |
| `defaultPortionGrams` | REAL | ✓ |  |  |
| `portionLabel` | TEXT |  |  |  |
| `barcode` | TEXT |  |  |  |
| `source` | TEXT | ✓ |  |  |
| `updatedAt` | INTEGER | ✓ |  |  |

#### 23. `food_variants` (9 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | TEXT | ✓ | ✓ |  |
| `foodId` | TEXT | ✓ |  |  |
| `label` | TEXT | ✓ |  |  |
| `grams` | REAL | ✓ |  |  |
| `kcal` | REAL | ✓ |  |  |
| `proteinG` | REAL | ✓ |  |  |
| `carbsG` | REAL | ✓ |  |  |
| `fatG` | REAL | ✓ |  |  |
| `isDefault` | INTEGER | ✓ |  |  |

#### 24. `food_entries` (16 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | TEXT | ✓ | ✓ |  |
| `profileId` | TEXT | ✓ |  |  |
| `foodId` | TEXT |  |  |  |
| `variantId` | TEXT |  |  |  |
| `localDate` | TEXT | ✓ |  |  |
| `mealTypeId` | TEXT |  |  |  |
| `grams` | REAL | ✓ |  |  |
| `kcal` | REAL | ✓ |  |  |
| `proteinG` | REAL | ✓ |  |  |
| `carbsG` | REAL | ✓ |  |  |
| `fatG` | REAL | ✓ |  |  |
| `kcalPer100Snapshot` | REAL | ✓ |  |  |
| `foodNameSnapshot` | TEXT | ✓ |  |  |
| `loggedAt` | INTEGER | ✓ |  |  |
| `sourceType` | TEXT |  |  |  |
| `sourceId` | TEXT |  |  |  |

#### 25. `meal_types` (5 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | TEXT | ✓ | ✓ |  |
| `name` | TEXT | ✓ |  |  |
| `nameAr` | TEXT | ✓ |  |  |
| `sortOrder` | INTEGER | ✓ |  |  |
| `defaultTime` | TEXT |  |  |  |

#### 26. `exercises` (8 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | TEXT | ✓ | ✓ |  |
| `name` | TEXT | ✓ |  |  |
| `nameAr` | TEXT |  |  |  |
| `muscleGroup` | TEXT | ✓ |  |  |
| `equipment` | TEXT |  |  |  |
| `videoAsset` | TEXT |  |  |  |
| `source` | TEXT | ✓ |  |  |
| `updatedAt` | INTEGER | ✓ |  |  |

#### 27. `exercise_entries` (8 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | TEXT | ✓ | ✓ |  |
| `profileId` | TEXT | ✓ |  |  |
| `exerciseId` | TEXT | ✓ |  |  |
| `localDate` | TEXT | ✓ |  |  |
| `startedAt` | INTEGER | ✓ |  |  |
| `endedAt` | INTEGER |  |  |  |
| `notes` | TEXT |  |  |  |
| `kcalBurned` | REAL |  |  |  |

#### 28. `exercise_entry_sets` (8 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | TEXT | ✓ | ✓ |  |
| `entryId` | TEXT | ✓ |  |  |
| `setIndex` | INTEGER | ✓ |  |  |
| `reps` | INTEGER | ✓ |  |  |
| `weightKg` | REAL | ✓ |  |  |
| `rpe` | REAL |  |  |  |
| `isWarmup` | INTEGER | ✓ |  |  |
| `loggedAt` | INTEGER | ✓ |  |  |

#### 29. `check_in_measurements` (11 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | TEXT | ✓ | ✓ |  |
| `profileId` | TEXT | ✓ |  |  |
| `localDate` | TEXT | ✓ |  |  |
| `weightKg` | REAL |  |  |  |
| `bodyFatPct` | REAL |  |  |  |
| `musclePct` | REAL |  |  |  |
| `waterPct` | REAL |  |  |  |
| `boneKg` | REAL |  |  |  |
| `bmrKcal` | INTEGER |  |  |  |
| `source` | TEXT | ✓ |  |  |
| `measuredAt` | INTEGER | ✓ |  |  |

#### 30. `water_intake` (5 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | TEXT | ✓ | ✓ |  |
| `profileId` | TEXT | ✓ |  |  |
| `localDate` | TEXT | ✓ |  |  |
| `amountMl` | INTEGER | ✓ |  |  |
| `loggedAt` | INTEGER | ✓ |  |  |

#### 31. `sleep_entries` (12 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | TEXT | ✓ | ✓ |  |
| `profileId` | TEXT | ✓ |  |  |
| `localDate` | TEXT | ✓ |  |  |
| `sleepMinutes` | INTEGER | ✓ |  |  |
| `deepMinutes` | INTEGER | ✓ |  |  |
| `remMinutes` | INTEGER | ✓ |  |  |
| `lightMinutes` | INTEGER | ✓ |  |  |
| `awakeMinutes` | INTEGER | ✓ |  |  |
| `bedTime` | TEXT |  |  |  |
| `wakeTime` | TEXT |  |  |  |
| `source` | TEXT | ✓ |  |  |
| `updatedAt` | INTEGER | ✓ |  |  |

#### 32. `fasting_logs` (8 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | TEXT | ✓ | ✓ |  |
| `profileId` | TEXT | ✓ |  |  |
| `protocolId` | TEXT |  |  |  |
| `startedAt` | INTEGER | ✓ |  |  |
| `endedAt` | INTEGER |  |  |  |
| `plannedMinutes` | INTEGER | ✓ |  |  |
| `status` | TEXT | ✓ |  |  |
| `notes` | TEXT |  |  |  |

#### 33. `user_fasting_preferences` (9 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | TEXT | ✓ | ✓ |  |
| `profileId` | TEXT | ✓ |  |  |
| `protocol` | TEXT | ✓ |  |  |
| `targetHours` | INTEGER | ✓ |  |  |
| `startTime` | TEXT | ✓ |  |  |
| `endTime` | TEXT | ✓ |  |  |
| `allowWater` | INTEGER | ✓ |  |  |
| `allowCoffee` | INTEGER | ✓ |  |  |
| `updatedAt` | INTEGER | ✓ |  |  |

#### 34. `goals` (7 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | TEXT | ✓ | ✓ |  |
| `profileId` | TEXT | ✓ |  |  |
| `kind` | TEXT | ✓ |  |  |
| `target` | REAL | ✓ |  |  |
| `unit` | TEXT | ✓ |  |  |
| `effectiveFrom` | TEXT | ✓ |  |  |
| `updatedAt` | INTEGER | ✓ |  |  |

#### 35. `daily_wellness` (7 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | TEXT | ✓ | ✓ |  |
| `localDate` | TEXT | ✓ |  |  |
| `steps` | INTEGER |  |  |  |
| `restingHeartRate` | INTEGER |  |  |  |
| `sleepMinutes` | INTEGER |  |  |  |
| `source` | TEXT | ✓ |  |  |
| `updatedAt` | INTEGER | ✓ |  |  |

Index: `index_daily_wellness_localDate` على (localDate) UNIQUE.

#### 36. `gym_sessions` (5 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | TEXT | ✓ | ✓ |  |
| `name` | TEXT | ✓ |  |  |
| `startedAt` | INTEGER | ✓ |  |  |
| `endedAt` | INTEGER |  |  |  |
| `status` | TEXT | ✓ |  |  |

#### 37. `gym_session_sets` (7 عمود)

| العمود | النوع | NN | PK | افتراضي |
|---|---|---|---|---|
| `id` | TEXT | ✓ | ✓ |  |
| `sessionId` | TEXT | ✓ |  |  |
| `exerciseName` | TEXT | ✓ |  |  |
| `setNumber` | INTEGER | ✓ |  |  |
| `reps` | INTEGER | ✓ |  |  |
| `weightKg` | REAL | ✓ |  |  |
| `loggedAt` | INTEGER | ✓ |  |  |

### 3.2 الهجرات (6 إصدارات، 5 هجرات)

```mermaid
flowchart LR
    V1[v1] -->|1_2| V2[v2] -->|2_3| V3[v3] -->|3_4| V4[v4] -->|4_5| V5[v5] -->|5_6| V6[v6 الحالي]
```

| الهجرة | التغيير الموثق من `AppDb.kt` |
|---|---|
| 1→2 | `food` += `aliasesAr` (افتراضي `'[]'`)، `kind` (`'legacy'`)، `sourceNote`، `sourceLabel` (`'إدخال يدوي'`)؛ `meal_entry` += `nutritionFoodId`؛ إنشاء `food_dataset` |
| 2→3 | `meal_entry` += لقطة تغذية `source_type, source_id, quantity_g, kcal, protein_g, carbs_g, fat_g`؛ إنشاء `off_product, barcode_pending, usda_food, search_cache, recipe, recipe_ingredient, recipe_step, water_entry, water_goal, fast_protocol, fast_session, fast_day_log` (قائمة CREATE TABLE الموثقة؛ جداول FTS تُنشأ — **غير موثق** موضع إنشائها بالضبط) |
| 3→4 | إنشاء جداول swarm الـ15 الأولى: `profiles, user_preferences, foods, food_variants, food_entries, meal_types, exercises, exercise_entries, exercise_entry_sets, check_in_measurements, water_intake, sleep_entries, fasting_logs, user_fasting_preferences, goals` |
| 4→5 | إنشاء `daily_wellness` (+ unique index على `localDate`) و`gym_sessions` و`gym_session_sets` |
| 5→6 | `food` += `copyOfId TEXT` (نسخة المستخدم #202؛ الصفوف القديمة NULL) |

## 4. منطق الأكل والسعرات والماكروز

### 4.1 الطاقة والماكروز (`domain/Nutrition.kt` — موثق كاملًا)
- BMR بمعادلة Mifflin-St Jeor: ذكر `10×kg + 6.25×cm − 5×age + 5`، غيره `−161` بدل `+5`.
- معامل النشاط: NONE=1.0، SEDENTARY=1.2، LIGHT=1.375، MODERATE=1.55، ACTIVE=1.725، VERY_ACTIVE=1.9، أي قيمة أخرى=1.375. TDEE = BMR × المعامل.
- الهدف الأساسي: CUT = TDEE−500، BULK = TDEE+300، غيره = TDEE.
- الماكروز: بروتين 2.0/1.8/1.6 جم/كجم (CUT/BULK/غيره)، دهون = 25% من السعرات ÷9، كربوهيدرات = الباقي ÷4 بحد أدنى 0. `Macros.kcal = 4P+4C+9F`.
- تعديل أسبوعي محروس: يحتاج ≥10 أيام مسجلة واتجاه وزن (≥4 نقاط على ≥5 أيام)؛ التعديل = −(اتجاه كجم/أسبوع ×7700÷7) مقصوصًا عند ±200 سعرة/يوم.
- `domain/CalorieEngine.kt` (8851 بايت في الشجرة) و`domain/ExerciseCalories.kt` (3895): **غير موثق** المحتوى؛ الموثق أن `AppRepository.dayNutrition()` يرجع `CalorieEngine.DayTotals` وأن `burnedToday()` موجود. لا تُنسب لهما معادلات هنا.

### 4.2 الأكل: مصادر وبحث وباركود
- مصادر صف `food` (`source`): `MANUAL` (إدخال يدوي/صنف جديد بمعرّف `manual:<uuid>` — الشكل **غير موثق** في هذه النسخة، الموثق إنشاء MANUAL بلا تغيير مخطط)، `USER_COPY` (تعديل قيم صنف كتالوج/OFF/باركود يكتب نسخة واحدة مربوطة بـ`copyOfId` والأصل ثابت؛ تعديل MANUAL/نسخة يتم في مكانه؛ البحث النصي يخفي الأصل عند وجود نسخة — منطق dedupe في `FoodSearchRepository` **جزئيًا غير موثق**)، ومصادر بذرة/كتالوج تُستبدل عند ترقية مجموعة البيانات (`FoodDatasetUpgrade.isDeprecated`: `LEGACY_DEPRECATED, V2_DEPRECATED, NUTRITION_SNAPSHOT`؛ USER_COPY ليست مهملة فتنجو من الترقية).
- البيانات المدمجة: `assets/egypt-food-offline.json` (244436 بايت)، `foods_ar.json` (7765)، `offline-exercises.json` (66642) + ملفا attribution. `Seed.parse` يقرأ البذرة؛ `FoodCatalog.kt`/`ExerciseCatalog.kt` **غير موثق** المحتوى.
- بحث محلي: `FoodParser` + `ArabicText.normalize/tokens` (تطبيع عربي) يرتب مرشحين من قائمة `FoodEntity`. `FoodSearchRepository.search` يقسم الحد نصفين بين OFF وUSDA مع backfill حتى لا يجوّع مصدرٌ الآخر (تعليق موثق في الكود).
- Open Food Facts: `OffBarcode.kt` — تطبيع باركود + تحقق checksum، `RateLimiter`، `OffFoodMapper` (يحتفظ بأول brand)، `OffClient.productByBarcode/searchUrl` عبر `HttpTransport` قابل للحقن، `BarcodeCache`، و`BarcodeRepository` يسجل الإخفاقات في `barcode_pending`. `OffSearch.kt` — بناء URL على `world.openfoodfacts.org` (عادي وfolded)، ترتيب `OffSearchRank.score`، تحليل JSON إلى `FoodHit`. `OffSearchRepository` — حدود موثقة: 2000 منتج، 300 استعلام، 50 نتيجة مخزنة، TTL كاش 7 أيام، 10 بحث/دقيقة. بوابة الشبكة `NetworkGate.kt` (3876 بايت) **غير موثق** المحتوى.
- وجبات: `AppRepository.addMeal/updateMeal/deleteMeal`، وجبة معتادة (`UsualMealStore` — ملفه **غير موثق**؛ الموثق من المستودع: حفظ من يوم/وجبة، تسجيل فوري، عدّ)، نسخ وجبة ليوم آخر وquick-add في `RecipesQuickAdd.kt` (`QuickAdd.calories/recipeServings`، `MealCopy.copyMealToDay`).
- وصفات: `Recipe` بمكونات وخطوات، تغذية لكل حصة ولكل 100جم ولكمية مطبوخة بالجرام، تحجيم حصص؛ `RecipeRepository` حفظ/قراءة/تسجيل حصة كوجبة/حذف، وكلها داخل transactions عند القراءة المفصلة.
- تعديل جماعي: `bulkUpdateFoodNutrition` في المستودع + `ui/BulkFoodEdit.kt` (موثق الحجم المطابق) — التحقق من كل الصفوف قبل الكتابة (تعليق موثق).

### 4.3 ماء وصيام (`domain/WaterFasting.kt` — موثق)
هدف ماء من الوزن ويوم التدريب (`WaterGoal.goalMl/resolveGoalMl/cupsForGoal`، كوب 250مل افتراضيًا)، `WaterDay` إضافة/إزالة كوب، خطط صيام بساعات (`FastingPlan`) وجلسة (منقضي/متبقي/نسبة/اكتمال/إنهاء)، نافذة أكل، وتقويم هجري (`HijriCalendar`: تحويل، رمضان، أيام بيض 13–15، أيام حتى رمضان). المستودعات `WaterRepository/FastingRepository` فوق جداول المجموعة الأصلية.

## 5. التمارين والتحليل
- مكتبة تمارين offline: `ui/Exercises.kt` (`ExerciseLibraryScreen/Content`، فلترة عضلات — **غير موثق** تفاصيل الفلاتر هنا)، 28 فيديو mp4 في `res/raw` (أسماؤها في الشجرة: squat, deadlift, bench, lat pulldown... إلخ) تعمل دون شبكة، وشاشة credits للمصادر.
- جلسات جيم: `GymRepository` (**غير موثق** المحتوى؛ الموثق من `AppRepository`: `activeWorkout/history/startWorkout/addWorkoutSet/finishWorkout` فوق `gym_sessions/gym_session_sets`) وشاشتا `GymWorkoutScreen` و`screens/ActiveWorkoutScreen` (الثانية موثقة الحجم).
- قوة: `StrengthTrends` — 1RM تقديري من وزن×تكرارات، واتجاه لكل تمرين (UP/FLAT/DOWN/NOT_ENOUGH_DATA) من نقاط مجموعات.
- تحليل/تقدم: `ui/ProgressScreen.kt` و`data/repo/ActivityCalendar.kt` و`domain/CreatineAchievements.kt` و`domain/MoodMedsCheckIn.kt` و`domain/Assistant.kt`: موجودة في الشجرة بأحجامها، **غير موثق** محتواها. الموثق أن `AppViewModel` يكشف `activityDays` و`assistantSnapshot` و`burnedTodayKcal` كـStateFlow.
- وزن/جسم: `weight_entry` مع تركيب جسم اختياري (دهون/عضلات/ماء/عظام/BMR) وحقل `reportImageUri` (انظر §9)، و`daily_wellness` (خطوات/نبض راحة/نوم/مصدر) يغذيه الاستيراد.

## 6. النسخ الاحتياطي — schema 3 على main (لا 4)
`data/Backup.kt` (موثق): `backupFormatVersion = 3`، JSON بـkotlinx-serialization (pretty، تجاهل مفاتيح مجهولة). `BackupFile{schema, app="sport-system", exportedAt, datasetVersion, profile?, foods[], meals[], weights[], usualMeal?}` وDTOs: `ProfileDto, FoodDto` (يشمل `copyOfId` و`aliasesAr/kind/sourceNote/sourceLabel`)، `MealDto` (يشمل `nutritionFoodId`)، `WeightDto` (يشمل تركيب الجسم و`reportImageUri`). القراءة تقبل schema 1..3 فقط وترفض غيرها؛ `usualMeal` يُستعاد فقط عند schema ≥3؛ الاستعادة داخل transaction. **التغطية: 5 جداول فقط من 37** (profile/food/meal_entry/weight_entry + usual meal خارج Room) — الوصفات والماء والصيام وswarm وgym وwellness غير مشمولة.
- **#225 (نسخ كل الـ37 جدولًا / schema 4): غير مدمج على `ba69e9e`** — الدليل: `Backup.kt` في الشجرة 6946 بايت مطابق للنسخة ذات `backupFormatVersion = 3`، ولا DTOs إضافية. (حالة الـPR نفسه على GitHub **غير موثقة** بسبب 429؛ الحكم على محتوى main فقط.)
- `AutoBackup.kt` (3649) و`AutoBackupScheduler.kt` (4415) و`CsvExport.kt` (3482) و`ui/BackupIo.kt` (2196): موجودة في الشجرة، **غير موثق** محتواها (جدولة أسبوعية/SAF وتصدير CSV لا تُنسب هنا).

```mermaid
flowchart LR
    DB[("Room v6")] -->|exportJson transaction| BF["BackupFile schema=3<br/>profile+foods+meals+weights+usualMeal"]
    BF -->|importJson يقبل 1..3| DB
    DB -.->|غير مشمول| X["32 جدولًا: وصفات/ماء/صيام/swarm/gym/wellness"]
```

## 7. الواجهات
تنقّل سفلي بخمس تبويبات (#226، موثق من `Screens.kt`): **اليوم** (`today`)، **أكل** (`food`)، **تمارين** (`exercises`)، **الجسم** (`weight`)، **المزيد** (`more` → MoreHub يفتح dashboard/diary/goals/assistant/settings/backup). مسارات إضافية في نفس المبدّل: `gym, recipes, progress, water, fasting, ble-devices` وغيرها (**غير موثق** اكتمال القائمة). بوابة onboarding: شاشات اللوحة/الأهداف تطلب تسجيل الوزن أولًا إن غاب البروفايل.
- شاشات موثقة الحجم المطابق: `Content.kt` (Onboarding/Today/AddFood/Weight/Backup + MacroCard)، `Exercises.kt`، `WellnessScreens.kt` (ماء/صيام)، `screens/DashboardScreen.kt`، `screens/ActiveWorkoutScreen.kt`، `BulkFoodEdit.kt`، `HuaweiImportScreen.kt`، `AssistantScreen` **غير موثق**، `RecipesScreen/GymWorkoutScreen/ProgressScreen` **غير موثق** المحتوى، `screens/{Diary,Goals,LogWorkout,Settings,BleDevicePicker}Screen.kt` **غير موثق** المحتوى.
- حالة: `AppViewModel : AndroidViewModel` واحد، StateFlow للبروفايل/وجبات اليوم/الأطعمة/الأوزان/الأيام المسجلة/المحروق/مجموعة البيانات/الوجبة المعتادة/النشاط اليومي/المساعد؛ حذف وجبة مع تأكيد وundo (وجوده موثق من رسالة دمج #222 في سجل main، تفاصيله **غير موثق**).
- ثيم: `ui/Theme.kt` + `ui/theme/{Tokens,Components,Type,Shape}.kt` (موثقة الأحجام)، خط Noto Sans Arabic مدمج (844676 بايت)، أيقونة launcher تكيفية (#224)، أرقام عربية/غربية عبر `LocalizedNumber` (تحليل أرقام محلية في الإدخال والاستيراد).

## 8. BLE: ميزان Hagrid والساعة
ملفات موجودة في شجرة `ba69e9e` بأحجامها، **محتواها غير موثق** في هذه المسودة (لا نسخ مطابقة الحجم): `data/ble/HagridScaleLink.kt` (27878)، `BleScaleRepository.kt` (20625)، `BleSessionService.kt` (13510)، `HagridScaleReading.kt` (9374)، `ScaleFrames.kt` (8876)، `HagridPacket.kt` (8635)، `HrBleRepository.kt` (8503)، `HagridCrypto.kt` (7582)، `ScaleWeightIntake.kt` (4683)، `HeartRateFrames.kt` (2870)، `BleDeviceStore.kt` (2489)، واختبار `HagridWireTest.kt` (20781). أي وصف لبروتوكول Hagrid (تشفير/حزم/إطارات) هنا سيكون تخمينًا فلا يُكتب.
- موثق المحتوى: `domain/BleWatch.kt` — UUIDs قياسية، تحليل نبض (`HeartRateParser`) وRSC (`RscParser`)، حالات ربط، مصادر خطوات (RSC_CUMULATIVE/PROPRIETARY_CANDIDATE/IMPORT/MANUAL/UNKNOWN)، فحص مرشحي خطوات من الخصائص، تمييز UUIDs الخاصة بـHuawei، تلخيص جلسة نبض، ومطابقة اسم ساعة. و`data/ble/HuaweiWatchBleManager.kt` موثق الحجم المطابق (محتواه لم يُلخّص هنا — **غير موثق** التفاصيل).
- استيراد Huawei (موثق): `HuaweiImport.kt` يحلل CSV وJSON وZIP إلى `HuaweiDraft` مع تحقق وتأكيد صريح قبل الحفظ (`validate/confirm`)، وأرقام محلية؛ الشاشة `HuaweiImportScreen.kt`. هذا مسار الاستيراد اليدوي، لا مزامنة حية موثقة.

## 9. OCR تقرير Huawei — #217 غير مدمج على main
الدليل من `ba69e9e`: لا ملف OCR/ML Kit في شجرة `app/src/main`، ولا اعتماد ML Kit في `app/build.gradle.kts` المطابق الحجم، وحقل `weight_entry.reportImageUri` موجود في المخطط وDTO كمرجع صورة فقط. إذن **#217 غير مدمج**؛ حالة الـPR نفسه **غير موثقة** (429). أي استخراج قيم من صورة تقرير غير موجود على main بحسب هذا الدليل.

## 10. CI والتوقيع وAPK
Workflows موجودة في `.github/workflows/` عند `ba69e9e` (الأسماء والأحجام موثقة من الشجرة، المحتوى **غير موثق**): `android.yml` (12687)، `apk-proof.yml` (17383)، `screen-tour.yml` (6942)، `release-apk.yml` (3415)، `evidence-publish.yml` (2234). مشغّلاتها وخطواتها لا تُنسب هنا.
- التوقيع موثق من `app/build.gradle.kts`: `signingConfigs.release` يقرأ `KEYSTORE_PATH` من البيئة (ومعه كلمات السر من البيئة — أسماؤها الدقيقة **غير موثق** هنا) ويُفعَّل فقط إن وُجد المسار؛ `release` build type يستخدمه. رسالة دمج #223 على main: «sign release APK from Actions secrets (P0-1)». وجود أسرار مضبوطة فعليًا في GitHub أو APK موقّع منشور: **غير موثق**.
- لا توجد في الشجرة ملفات keystore (فحص أسماء فقط).

```mermaid
flowchart LR
    PR[PR] --> A[android.yml] & B[apk-proof.yml] & C[screen-tour.yml]
    A & B & C -.->|محتوى غير موثق| G{بوابات}
    SEC[Actions secrets] --> R[release-apk.yml] --> APK[APK موقّع — غير موثق النشر]
```

## 11. فجوات ومخاطر معمارية (من الكود الموثق)
1. ازدواج مخطط: مجموعتان متوازيتان (أصلية/swarm) بلا FK بينهما وDAOs مكشوفة جزئيًا لجداول swarm — مصدر التباس دائم (مثل `food` مقابل `foods`).
2. نسخ احتياطي يغطي 5/37 جدولًا؛ استعادة على جهاز جديد تفقد الوصفات والماء والصيام والجيم والعافية.
3. علاقات منطقية بلا قيود FK عدا 3 — سلامة الربط مسؤولية الكود.
4. مخططات مصدّرة تبدأ من v3؛ هجرات 1→2 و2→3 بلا مخطط مرجعي في الريبو.
5. `6.json` identityHash `3f827631...` — سلامته مقابل توليد Room فعلي **غير موثق** في هذه المسودة.

## 12. ما يحتاج إعادة تحقق عند رفع 429
محتوى: `CalorieEngine, ExerciseCalories, Hagrid*, BleScaleRepository, Assistant, NetworkGate, AutoBackup*, CsvExport, FoodCatalog, ExerciseCatalog, Phase2Entities, data/entity/*, SettingsStore, UsualMeal, GymRepository, ActivityCalendar`، شاشات غير المطابقة، وملفات workflows الخمسة، وحالة PRs #217/#225 على GitHub، وتطابق محتوى النسخ مطابقة الحجم مع `ba69e9e` بفحص blob SHA.
