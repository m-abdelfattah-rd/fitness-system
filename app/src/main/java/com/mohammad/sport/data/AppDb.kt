package com.mohammad.sport.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
        WorkoutSessionEntity::class,
        WorkoutSetEntity::class,
        DailyWellnessEntity::class
    ],
    version = 6,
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
    abstract fun recipeDao(): RecipeDao
    abstract fun waterDao(): WaterDao
    abstract fun fastProtocolDao(): FastProtocolDao
    abstract fun fastSessionDao(): FastSessionDao
    abstract fun fastDayLogDao(): FastDayLogDao
    abstract fun workoutSessionDao(): WorkoutSessionDao
    abstract fun workoutSetDao(): WorkoutSetDao
    abstract fun dailyWellnessDao(): DailyWellnessDao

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
                db.execSQL(
                    """CREATE TRIGGER fast_session_single_active_before_insert
                        BEFORE INSERT ON fast_session
                        WHEN NEW.status = 'active'
                            AND EXISTS (SELECT 1 FROM fast_session WHERE status = 'active')
                        BEGIN
                            SELECT RAISE(ABORT, 'Only one fasting session may be active');
                        END""".trimIndent()
                )
                db.execSQL(
                    """CREATE TRIGGER fast_session_single_active_before_update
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

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE workout_session (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            name TEXT NOT NULL,
                            started_at INTEGER NOT NULL,
                            ended_at INTEGER,
                            status TEXT NOT NULL
                        )""".trimIndent()
                )
                db.execSQL("CREATE INDEX idx_workout_session_status ON workout_session(status)")
                db.execSQL("CREATE INDEX idx_workout_session_started ON workout_session(started_at)")
                db.execSQL(
                    """CREATE TABLE workout_set (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            session_id INTEGER NOT NULL,
                            exercise_name TEXT NOT NULL,
                            set_number INTEGER NOT NULL,
                            reps INTEGER NOT NULL,
                            weight_kg REAL NOT NULL,
                            logged_at INTEGER NOT NULL,
                            FOREIGN KEY(session_id) REFERENCES workout_session(id)
                                ON UPDATE NO ACTION ON DELETE CASCADE
                        )""".trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX idx_workout_set_order ON workout_set(session_id, exercise_name, set_number)"
                )
                db.execSQL(
                    "CREATE INDEX idx_workout_set_exercise_time ON workout_set(exercise_name, logged_at)"
                )
                db.execSQL(
                    """CREATE TRIGGER workout_session_single_active_before_insert
                            BEFORE INSERT ON workout_session
                            WHEN NEW.status = 'active'
                                AND EXISTS (SELECT 1 FROM workout_session WHERE status = 'active')
                            BEGIN
                                SELECT RAISE(ABORT, 'Only one gym session may be active');
                            END""".trimIndent()
                )
                db.execSQL(
                    """CREATE TRIGGER workout_session_single_active_before_update
                            BEFORE UPDATE OF status ON workout_session
                            WHEN NEW.status = 'active'
                                AND EXISTS (
                                    SELECT 1 FROM workout_session
                                    WHERE status = 'active' AND id != OLD.id
                                )
                            BEGIN
                                SELECT RAISE(ABORT, 'Only one gym session may be active');
                            END""".trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE daily_wellness (
                        local_date TEXT NOT NULL,
                        sleep_minutes INTEGER,
                        walk_minutes INTEGER,
                        updated_at INTEGER NOT NULL,
                        PRIMARY KEY(local_date)
                    )""".trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE daily_wellness ADD COLUMN steps INTEGER")
            }
        }

        internal val ftsSyncCallback = object : RoomDatabase.Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                ensureFtsSyncTriggers(db, "off_product", "off_product_fts", listOf("name", "brand"))
                ensureFtsSyncTriggers(db, "usda_food", "usda_food_fts", listOf("description"))
            }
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
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                .addCallback(ftsSyncCallback)
                .build().also { instance = it }
        }
    }
}
