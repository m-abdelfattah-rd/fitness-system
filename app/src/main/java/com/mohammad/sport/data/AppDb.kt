package com.mohammad.sport.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** إصدار المخطط الحالي — أي كود أو تيست بيقارن الإصدار بيقرا من هنا، مش رقم مكتوب. */
const val APP_DB_SCHEMA_VERSION = 7

@Database(
    entities = [
        ProfileEntity::class,
        FoodEntity::class,
        MealEntryEntity::class,
        WeightEntryEntity::class,
        FoodDatasetEntity::class,
        OffProductEntity::class,
        OffProductFtsEntity::class,
        BarcodePendingEntity::class,
        UsdaFoodEntity::class,
        UsdaFoodFtsEntity::class,
        SearchCacheEntity::class,
        RecipeEntity::class,
        RecipeIngredientEntity::class,
        RecipeStepEntity::class,
        WaterEntryEntity::class,
        WaterGoalEntity::class,
        FastProtocolEntity::class,
        FastSessionEntity::class,
        FastDayLogEntity::class,
        com.mohammad.sport.data.entity.ProfileEntity::class,
        com.mohammad.sport.data.entity.PrefsEntity::class,
        com.mohammad.sport.data.entity.FoodEntity::class,
        com.mohammad.sport.data.entity.FoodVariantEntity::class,
        com.mohammad.sport.data.entity.FoodEntryEntity::class,
        com.mohammad.sport.data.entity.MealTypeEntity::class,
        com.mohammad.sport.data.entity.ExerciseEntity::class,
        com.mohammad.sport.data.entity.WorkoutEntity::class,
        com.mohammad.sport.data.entity.WorkoutSetEntity::class,
        com.mohammad.sport.data.entity.MeasurementEntity::class,
        com.mohammad.sport.data.entity.WaterEntity::class,
        com.mohammad.sport.data.entity.SleepEntity::class,
        com.mohammad.sport.data.entity.FastingEntity::class,
        com.mohammad.sport.data.entity.FastingPrefsEntity::class,
        com.mohammad.sport.data.entity.GoalsEntity::class,
        com.mohammad.sport.data.entity.DailyWellnessEntity::class,
        com.mohammad.sport.data.entity.GymSessionEntity::class,
        com.mohammad.sport.data.entity.GymSessionSetEntity::class,
        com.mohammad.sport.data.entity.WorkoutProgramItemEntity::class
    ],
    version = APP_DB_SCHEMA_VERSION,
    exportSchema = true
)
@TypeConverters(FoodConverters::class)
abstract class AppDb : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun foodDao(): FoodDao
    abstract fun mealDao(): MealDao
    abstract fun weightDao(): WeightDao
    abstract fun foodDatasetDao(): FoodDatasetDao
    abstract fun offProductDao(): OffProductDao
    abstract fun barcodePendingDao(): BarcodePendingDao
    abstract fun usdaFoodDao(): UsdaFoodDao
    abstract fun foodSearchDao(): FoodSearchDao
    abstract fun searchCacheDao(): SearchCacheDao
    abstract fun offSearchDao(): OffSearchDao
    abstract fun recipeDao(): RecipeDao
    abstract fun waterDao(): WaterDao
    abstract fun fastProtocolDao(): FastProtocolDao
    abstract fun fastSessionDao(): FastSessionDao
    abstract fun fastDayLogDao(): FastDayLogDao

    abstract fun swarmProfileDao(): com.mohammad.sport.data.entity.ProfileDao
    abstract fun swarmFoodDao(): com.mohammad.sport.data.entity.FoodDao
    abstract fun swarmFoodEntryDao(): com.mohammad.sport.data.entity.FoodEntryDao
    abstract fun workoutDao(): com.mohammad.sport.data.entity.WorkoutDao
    abstract fun dailyWellnessDao(): com.mohammad.sport.data.entity.DailyWellnessDao
    abstract fun gymSessionDao(): com.mohammad.sport.data.entity.GymSessionDao
    abstract fun gymSessionSetDao(): com.mohammad.sport.data.entity.GymSessionSetDao
    abstract fun workoutProgramDao(): com.mohammad.sport.data.entity.WorkoutProgramDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE food ADD COLUMN aliasesAr TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE food ADD COLUMN kind TEXT NOT NULL DEFAULT 'legacy'")
                db.execSQL("ALTER TABLE food ADD COLUMN sourceNote TEXT")
                db.execSQL("ALTER TABLE food ADD COLUMN sourceLabel TEXT NOT NULL DEFAULT 'إدخال يدوي'")
                db.execSQL("ALTER TABLE meal_entry ADD COLUMN nutritionFoodId TEXT")
                db.execSQL("CREATE TABLE IF NOT EXISTS food_dataset (id INTEGER NOT NULL PRIMARY KEY, version TEXT NOT NULL, sourceDigestsJson TEXT NOT NULL, needsReviewIds TEXT NOT NULL)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE meal_entry ADD COLUMN source_type TEXT")
                db.execSQL("ALTER TABLE meal_entry ADD COLUMN source_id TEXT")
                db.execSQL("ALTER TABLE meal_entry ADD COLUMN quantity_g REAL")
                db.execSQL("ALTER TABLE meal_entry ADD COLUMN kcal REAL")
                db.execSQL("ALTER TABLE meal_entry ADD COLUMN protein_g REAL")
                db.execSQL("ALTER TABLE meal_entry ADD COLUMN carbs_g REAL")
                db.execSQL("ALTER TABLE meal_entry ADD COLUMN fat_g REAL")

                db.execSQL(
                    """CREATE TABLE off_product (
                        barcode TEXT NOT NULL,
                        name TEXT,
                        brand TEXT,
                        quantity_text TEXT,
                        serving_quantity_g REAL,
                        kcal_100g REAL,
                        kcal_source_value REAL,
                        kcal_source_unit TEXT,
                        kcal_derived INTEGER NOT NULL DEFAULT 0,
                        protein_100g REAL,
                        carbs_100g REAL,
                        fat_100g REAL,
                        fiber_100g REAL,
                        sugar_100g REAL,
                        salt_100g REAL,
                        serving_weight_g REAL,
                        serving_weight_src TEXT,
                        image_url TEXT,
                        source TEXT NOT NULL,
                        is_partial INTEGER NOT NULL DEFAULT 0,
                        fetched_at INTEGER NOT NULL,
                        last_modified_t INTEGER,
                        raw_json TEXT,
                        PRIMARY KEY(barcode)
                    )""".trimIndent()
                )
                db.execSQL("CREATE INDEX idx_off_product_name ON off_product(name)")
                db.execSQL(
                    "CREATE VIRTUAL TABLE off_product_fts USING fts4(name, brand, content=`off_product`, tokenize=unicode61)"
                )
                createFtsSyncTriggers(db, "off_product", "off_product_fts", listOf("name", "brand"))

                db.execSQL(
                    """CREATE TABLE barcode_pending (
                        barcode TEXT NOT NULL,
                        first_seen_at INTEGER NOT NULL,
                        attempts INTEGER NOT NULL DEFAULT 0,
                        last_try_at INTEGER,
                        PRIMARY KEY(barcode)
                    )""".trimIndent()
                )
                db.execSQL(
                    """CREATE TABLE usda_food (
                        fdc_id INTEGER NOT NULL,
                        description TEXT NOT NULL,
                        data_type TEXT NOT NULL,
                        kcal_100g REAL,
                        protein_100g REAL,
                        carbs_100g REAL,
                        fat_100g REAL,
                        fiber_100g REAL,
                        sugar_100g REAL,
                        PRIMARY KEY(fdc_id)
                    )""".trimIndent()
                )
                db.execSQL(
                    "CREATE VIRTUAL TABLE usda_food_fts USING fts4(description, content=`usda_food`, tokenize=unicode61)"
                )
                createFtsSyncTriggers(db, "usda_food", "usda_food_fts", listOf("description"))

                db.execSQL(
                    """CREATE TABLE search_cache (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        query_norm TEXT NOT NULL,
                        source TEXT NOT NULL,
                        result_json TEXT NOT NULL,
                        fetched_at INTEGER NOT NULL
                    )""".trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX idx_search_cache_q ON search_cache(query_norm, source)"
                )
                db.execSQL(
                    """CREATE TABLE recipe (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        servings REAL NOT NULL DEFAULT 1,
                        total_weight_g REAL,
                        kcal_per_serving REAL,
                        protein_per_serving REAL,
                        carbs_per_serving REAL,
                        fat_per_serving REAL,
                        created_at INTEGER NOT NULL,
                        updated_at INTEGER NOT NULL
                    )""".trimIndent()
                )
                db.execSQL(
                    """CREATE TABLE recipe_ingredient (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        recipe_id INTEGER NOT NULL,
                        position INTEGER NOT NULL,
                        name TEXT NOT NULL,
                        source_type TEXT NOT NULL,
                        source_id TEXT,
                        quantity_g REAL NOT NULL,
                        kcal_100g REAL,
                        protein_100g REAL,
                        carbs_100g REAL,
                        fat_100g REAL,
                        FOREIGN KEY(recipe_id) REFERENCES recipe(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )""".trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX idx_recipe_ing_recipe ON recipe_ingredient(recipe_id, position)"
                )
                db.execSQL(
                    """CREATE TABLE recipe_step (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        recipe_id INTEGER NOT NULL,
                        position INTEGER NOT NULL,
                        text TEXT NOT NULL,
                        FOREIGN KEY(recipe_id) REFERENCES recipe(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )""".trimIndent()
                )
                db.execSQL("CREATE INDEX idx_recipe_step ON recipe_step(recipe_id, position)")
                db.execSQL(
                    """CREATE TABLE water_entry (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        ts INTEGER NOT NULL,
                        local_date TEXT NOT NULL,
                        amount_ml INTEGER NOT NULL CHECK(amount_ml BETWEEN 10 AND 2000),
                        source TEXT NOT NULL DEFAULT 'quick'
                    )""".trimIndent()
                )
                db.execSQL("CREATE INDEX idx_water_date ON water_entry(local_date, ts)")
                db.execSQL(
                    """CREATE TABLE water_goal (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        goal_ml INTEGER NOT NULL,
                        effective_from TEXT NOT NULL
                    )""".trimIndent()
                )
                db.execSQL(
                    """CREATE TABLE fast_protocol (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        fast_hours REAL NOT NULL,
                        eat_hours REAL NOT NULL,
                        start_local TEXT NOT NULL,
                        is_active INTEGER NOT NULL DEFAULT 0
                    )""".trimIndent()
                )
                db.execSQL(
                    """CREATE TABLE fast_session (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        protocol_id INTEGER,
                        started_at INTEGER NOT NULL,
                        expected_end INTEGER NOT NULL,
                        ended_at INTEGER,
                        status TEXT NOT NULL,
                        end_reason TEXT,
                        local_date TEXT NOT NULL,
                        FOREIGN KEY(protocol_id) REFERENCES fast_protocol(id)
                            ON UPDATE NO ACTION ON DELETE NO ACTION
                    )""".trimIndent()
                )
                db.execSQL("CREATE INDEX idx_fast_date ON fast_session(local_date)")
                // قاعدة "جلسة صيام نشطة واحدة" كانت هنا (MIGRATION_2_3)، فكانت بتوصل للمُحدِّثين
                // بس ومش للتنصيبة الجديدة على version = 4. اتنقلت لـftsSyncCallback.onOpen
                // تحت عشان تشتغل في الحالتين (IF NOT EXISTS).
                db.execSQL(
                    """CREATE TABLE fast_day_log (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        hijri_date TEXT NOT NULL,
                        gregorian_date TEXT NOT NULL,
                        offset_used INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        is_ramadan INTEGER NOT NULL DEFAULT 0,
                        note TEXT,
                        updated_at INTEGER NOT NULL
                    )""".trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX idx_fast_day ON fast_day_log(hijri_date)")
            }
        }

        /**
         * بيشتغل بعد كل فتح، سواء القاعدة اتعملت جديدة أو اتحدّثت. اللي جواه لازم يبقى
         * IF NOT EXISTS: التريجرز والـviews مش جزء من الـschema اللي Room بيتحقق منه، فلو
         * اتكتبت في ميجريشن بس، التنصيبة الجديدة مابتاخدهاش.
         */
        internal val ftsSyncCallback = object : RoomDatabase.Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                ensureFtsSyncTriggers(db, "off_product", "off_product_fts", listOf("name", "brand"))
                ensureFtsSyncTriggers(db, "usda_food", "usda_food_fts", listOf("description"))
                ensureFastingSessionTriggers(db)
            }
        }

        /** جلسة صيام نشطة واحدة بس — على التنصيبة الجديدة والمُحدّثة زي بعض. */
        private fun ensureFastingSessionTriggers(db: SupportSQLiteDatabase) {
            db.execSQL(
                """CREATE TRIGGER IF NOT EXISTS fast_session_single_active_before_insert
                    BEFORE INSERT ON fast_session
                    WHEN NEW.status = 'active'
                        AND EXISTS (SELECT 1 FROM fast_session WHERE status = 'active')
                    BEGIN
                        SELECT RAISE(ABORT, 'Only one fasting session may be active');
                    END""".trimIndent()
            )
            db.execSQL(
                """CREATE TRIGGER IF NOT EXISTS fast_session_single_active_before_update
                    BEFORE UPDATE OF status ON fast_session
                    WHEN NEW.status = 'active'
                        AND EXISTS (
                            SELECT 1 FROM fast_session
                            WHERE status = 'active' AND id != OLD.id
                        )
                    BEGIN
                        SELECT RAISE(ABORT, 'Only one fasting session may be active');
                    END""".trimIndent()
            )
        }

        private fun ensureFtsSyncTriggers(
            db: SupportSQLiteDatabase,
            contentTable: String,
            ftsTable: String,
            columns: List<String>
        ) {
            val query = """
                SELECT 1 FROM sqlite_master
                WHERE type = 'trigger'
                    AND name IN (
                        'room_fts_content_sync_${ftsTable}_AFTER_INSERT',
                        '${ftsTable}_after_insert'
                    )
                LIMIT 1
            """.trimIndent()
            val hasInsertTrigger = db.query(query).use { it.moveToFirst() }
            if (!hasInsertTrigger) createFtsSyncTriggers(db, contentTable, ftsTable, columns)
        }

        /**
         * v4 — the SparkyFitness-shaped data layer (see docs/swarm/PORT-MAP.tsv).
         * Every table here is registered there; the port guard rejects any new
         * data/entity file that is not.
         *
         * food_entries keeps the nutrition values as they were at logging time
         * (kcal/proteinG/carbsG/fatG plus kcalPer100Snapshot and the food name),
         * so editing a food never rewrites a past day's totals.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS profiles (
                        id TEXT NOT NULL,
                        displayName TEXT NOT NULL,
                        sex TEXT,
                        birthYear INTEGER,
                        heightCm REAL,
                        activityLevel TEXT,
                        goal TEXT,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS user_preferences (
                        id TEXT NOT NULL,
                        profileId TEXT NOT NULL,
                        unitSystem TEXT NOT NULL,
                        locale TEXT NOT NULL,
                        theme TEXT NOT NULL,
                        calorieGoal INTEGER,
                        waterGoalMl INTEGER,
                        updatedAt INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS foods (
                        id TEXT NOT NULL,
                        name TEXT NOT NULL,
                        nameEn TEXT,
                        brand TEXT,
                        kcalPer100 REAL NOT NULL,
                        proteinPer100 REAL NOT NULL,
                        carbsPer100 REAL NOT NULL,
                        fatPer100 REAL NOT NULL,
                        defaultPortionGrams REAL NOT NULL,
                        portionLabel TEXT,
                        barcode TEXT,
                        source TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS food_variants (
                        id TEXT NOT NULL,
                        foodId TEXT NOT NULL,
                        label TEXT NOT NULL,
                        grams REAL NOT NULL,
                        kcal REAL NOT NULL,
                        proteinG REAL NOT NULL,
                        carbsG REAL NOT NULL,
                        fatG REAL NOT NULL,
                        isDefault INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS food_entries (
                        id TEXT NOT NULL,
                        profileId TEXT NOT NULL,
                        foodId TEXT,
                        variantId TEXT,
                        localDate TEXT NOT NULL,
                        mealTypeId TEXT,
                        grams REAL NOT NULL,
                        kcal REAL NOT NULL,
                        proteinG REAL NOT NULL,
                        carbsG REAL NOT NULL,
                        fatG REAL NOT NULL,
                        kcalPer100Snapshot REAL NOT NULL,
                        foodNameSnapshot TEXT NOT NULL,
                        loggedAt INTEGER NOT NULL,
                        sourceType TEXT,
                        sourceId TEXT,
                        PRIMARY KEY(id)
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS meal_types (
                        id TEXT NOT NULL,
                        name TEXT NOT NULL,
                        nameAr TEXT NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        defaultTime TEXT,
                        PRIMARY KEY(id)
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS exercises (
                        id TEXT NOT NULL,
                        name TEXT NOT NULL,
                        nameAr TEXT,
                        muscleGroup TEXT NOT NULL,
                        equipment TEXT,
                        videoAsset TEXT,
                        source TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS exercise_entries (
                        id TEXT NOT NULL,
                        profileId TEXT NOT NULL,
                        exerciseId TEXT NOT NULL,
                        localDate TEXT NOT NULL,
                        startedAt INTEGER NOT NULL,
                        endedAt INTEGER,
                        notes TEXT,
                        kcalBurned REAL,
                        PRIMARY KEY(id)
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS exercise_entry_sets (
                        id TEXT NOT NULL,
                        entryId TEXT NOT NULL,
                        setIndex INTEGER NOT NULL,
                        reps INTEGER NOT NULL,
                        weightKg REAL NOT NULL,
                        rpe REAL,
                        isWarmup INTEGER NOT NULL,
                        loggedAt INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS check_in_measurements (
                        id TEXT NOT NULL,
                        profileId TEXT NOT NULL,
                        localDate TEXT NOT NULL,
                        weightKg REAL,
                        bodyFatPct REAL,
                        musclePct REAL,
                        waterPct REAL,
                        boneKg REAL,
                        bmrKcal INTEGER,
                        source TEXT NOT NULL,
                        measuredAt INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS water_intake (
                        id TEXT NOT NULL,
                        profileId TEXT NOT NULL,
                        localDate TEXT NOT NULL,
                        amountMl INTEGER NOT NULL,
                        loggedAt INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS sleep_entries (
                        id TEXT NOT NULL,
                        profileId TEXT NOT NULL,
                        localDate TEXT NOT NULL,
                        sleepMinutes INTEGER NOT NULL,
                        deepMinutes INTEGER NOT NULL,
                        remMinutes INTEGER NOT NULL,
                        lightMinutes INTEGER NOT NULL,
                        awakeMinutes INTEGER NOT NULL,
                        bedTime TEXT,
                        wakeTime TEXT,
                        source TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS fasting_logs (
                        id TEXT NOT NULL,
                        profileId TEXT NOT NULL,
                        protocolId TEXT,
                        startedAt INTEGER NOT NULL,
                        endedAt INTEGER,
                        plannedMinutes INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        notes TEXT,
                        PRIMARY KEY(id)
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS user_fasting_preferences (
                        id TEXT NOT NULL,
                        profileId TEXT NOT NULL,
                        protocol TEXT NOT NULL,
                        targetHours INTEGER NOT NULL,
                        startTime TEXT NOT NULL,
                        endTime TEXT NOT NULL,
                        allowWater INTEGER NOT NULL,
                        allowCoffee INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS goals (
                        id TEXT NOT NULL,
                        profileId TEXT NOT NULL,
                        kind TEXT NOT NULL,
                        target REAL NOT NULL,
                        unit TEXT NOT NULL,
                        effectiveFrom TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )"""
                )
            }
        }

        /**
         * v5 — صف واحد لكل يوم من قرايات الساعة/الاستيراد (خطوات، نبض راحة، دقايق نوم).
         * القيمة اللي مش موجودة تفضل NULL، والـindex الفريد بيمنع صفين لنفس اليوم.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `daily_wellness` (
                        `id` TEXT NOT NULL,
                        `localDate` TEXT NOT NULL,
                        `steps` INTEGER,
                        `restingHeartRate` INTEGER,
                        `sleepMinutes` INTEGER,
                        `source` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )"""
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_daily_wellness_localDate` " +
                        "ON `daily_wellness` (`localDate`)"
                )
                // جلسات الجيم: جدولين جداد في نفس الترقية بدل ترقية تانية بعد كام ساعة.
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `gym_sessions` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `startedAt` INTEGER NOT NULL,
                        `endedAt` INTEGER,
                        `status` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `gym_session_sets` (
                        `id` TEXT NOT NULL,
                        `sessionId` TEXT NOT NULL,
                        `exerciseName` TEXT NOT NULL,
                        `setNumber` INTEGER NOT NULL,
                        `reps` INTEGER NOT NULL,
                        `weightKg` REAL NOT NULL,
                        `loggedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )"""
                )
            }
        }

        /**
         * v6 — نسخة المستخدم الشخصية (#202): عمود ربط اختياري على جدول food.
         * الصفوف القديمة copyOfId = NULL، ومفيش صف بيتكتب فوقه أو بيتمسح.
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `food` ADD COLUMN `copyOfId` TEXT")
            }
        }

        /**
         * v7 — برنامج الجيم الأسبوعي (#240): جدول تمارين اليوم بترتيبها، وعمود اختياري على
         * الجلسة بيقول اليوم اللي التمرينة بدأت منه. مفيش صف موجود بيتغيّر، والعمود بيبدأ NULL.
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `workout_program_item` (
                        `weekday` INTEGER NOT NULL,
                        `position` INTEGER NOT NULL,
                        `exerciseName` TEXT NOT NULL,
                        PRIMARY KEY(`weekday`, `position`)
                    )"""
                )
                db.execSQL("ALTER TABLE `gym_sessions` ADD COLUMN `programWeekday` INTEGER")
            }
        }

        /** كل الميجريشنز بالترتيب — التيستات بتستخدمها عشان تفضل شغالة مع كل إصدار جديد. */
        val MIGRATIONS = arrayOf(
            MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7
        )

        private fun createFtsSyncTriggers(
            db: SupportSQLiteDatabase,
            contentTable: String,
            ftsTable: String,
            columns: List<String>
        ) {
            val columnList = columns.joinToString(", ")
            val newValues = columns.joinToString(", ") { "NEW.`$it`" }
            db.execSQL(
                """CREATE TRIGGER ${ftsTable}_before_delete BEFORE DELETE ON $contentTable
                    BEGIN DELETE FROM $ftsTable WHERE docid = OLD.rowid; END""".trimIndent()
            )
            db.execSQL(
                """CREATE TRIGGER ${ftsTable}_before_update BEFORE UPDATE ON $contentTable
                    BEGIN DELETE FROM $ftsTable WHERE docid = OLD.rowid; END""".trimIndent()
            )
            db.execSQL(
                """CREATE TRIGGER ${ftsTable}_after_insert AFTER INSERT ON $contentTable
                    BEGIN INSERT INTO $ftsTable(docid, $columnList) VALUES (NEW.rowid, $newValues); END""".trimIndent()
            )
            db.execSQL(
                """CREATE TRIGGER ${ftsTable}_after_update AFTER UPDATE ON $contentTable
                    BEGIN INSERT INTO $ftsTable(docid, $columnList) VALUES (NEW.rowid, $newValues); END""".trimIndent()
            )
        }

        @Volatile
        private var instance: AppDb? = null

        fun get(context: Context): AppDb = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDb::class.java,
                "sport.db"
            ).addMigrations(*MIGRATIONS)
                .addCallback(ftsSyncCallback)
                .build().also { instance = it }
        }
    }
}
