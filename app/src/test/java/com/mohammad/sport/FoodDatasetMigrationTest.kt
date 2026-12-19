package com.mohammad.sport

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.mohammad.sport.data.AppDb
import com.mohammad.sport.data.Backup
import com.mohammad.sport.data.DailyWellnessEntity
import com.mohammad.sport.data.FoodCatalog
import com.mohammad.sport.data.FoodDatasetUpgrade
import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.Seed
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class FoodDatasetMigrationTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Test fun realV1MealRowsKeepTheirSavedTotals() = runBlocking {
        val databaseName = "food-v1-${UUID.randomUUID()}.db"
        val legacy = ctx.assets.open("foods_ar.json").bufferedReader().use { Seed.parse(it.readText()) }
        val catalog = ctx.assets.open("egypt-food-offline.json").bufferedReader().use { FoodCatalog.read(it.readText()) }
        val matching = legacy.first { it.id == "f007" }
        val edited = legacy.first { it.id == "f009" }.copy(kcal100 = 777.0)
        val unmatched = FoodEntity("f-unknown-test", "اسم فريد مش موجود", kcal100 = 123.0,
            protein100 = 4.0, carbs100 = 5.0, fat100 = 6.0, source = "SEED")
        val ambiguous = FoodEntity("f-ambiguous-test", "اسم قديم للاختبار", kcal100 = 210.0,
            protein100 = 10.0, carbs100 = 20.0, fat100 = 11.0, source = "SEED")
        val brandedCollision = legacy.first { it.id == "f017" }
        val testCatalog = catalog.copy(foods = catalog.foods.mapIndexed { i, row ->
            if (i < 2) row.copy(aliasesAr = row.aliasesAr + ambiguous.nameAr) else row
        })
        val manual = FoodEntity("custom", "صنف المستخدم", kcal100 = 250.0, protein100 = 5.0,
            carbs100 = 10.0, fat100 = 15.0, source = "MANUAL")
        val config = SupportSQLiteOpenHelper.Configuration.builder(ctx).name(databaseName)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    createV1(db)
                    for (f in listOf(matching, edited, unmatched, ambiguous, brandedCollision, manual)) {
                        db.execSQL("INSERT INTO food VALUES (?,?,?,?,?,?,?,?,?,?,?)", arrayOf(f.id, f.nameAr,
                            f.nameEn, f.kcal100, f.protein100, f.carbs100, f.fat100, f.defaultPortionGrams,
                            f.portionLabel, f.source, f.barcode))
                        db.execSQL("INSERT INTO meal_entry VALUES (?,?,?,?,?,?)",
                            arrayOf("meal-${f.id}", 20804L, "LUNCH", f.id, 175.0, 10L))
                    }
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = error("Unexpected upgrade")
            }).build()
        val baseline = FrameworkSQLiteOpenHelperFactory().create(config).use { helper ->
            val oldMeals = helper.writableDatabase.query("""
                SELECT f.kcal100, f.protein100, f.carbs100, f.fat100, m.grams
                FROM meal_entry m JOIN food f ON f.id=m.foodId WHERE m.dateEpochDay=20804 ORDER BY m.id
            """.trimIndent()).use { rows ->
                buildList { while (rows.moveToNext()) add(List(5) { rows.getDouble(it) }) }
            }
            assertEquals(6, oldMeals.size)
            (0..3).map { nutrient -> oldMeals.sumOf { it[nutrient] * it[4] / 100 } }
        }
        val db = Room.databaseBuilder(ctx, AppDb::class.java, databaseName)
            .addMigrations(
                AppDb.MIGRATION_1_2,
                AppDb.MIGRATION_2_3,
                AppDb.MIGRATION_3_4,
                AppDb.MIGRATION_4_5,
                AppDb.MIGRATION_5_6
            ).build()
        try {
            assertEquals(6, db.mealDao().all().size)
            assertEquals(baseline, totals(db))
            val expectedTables = setOf(
                "off_product", "off_product_fts", "barcode_pending",
                "usda_food", "usda_food_fts", "search_cache", "recipe",
                "recipe_ingredient", "recipe_step", "water_entry", "water_goal",
                "fast_protocol", "fast_session", "fast_day_log", "workout_session", "workout_set",
                "daily_wellness"
            )
            val actualTables = tableNames(db)
            assertTrue(expectedTables.all { it in actualTables })
            assertFalse("hijri_offset" in actualTables)
            // AppDb is version 6: the v1 -> v6 chain must land on user_version 6
            // with daily_wellness (MIGRATION_4_5 + 5_6 steps) matching the entity.
            assertEquals(6, userVersion(db))
            assertEquals(
                setOf("local_date", "sleep_minutes", "walk_minutes", "steps", "updated_at"),
                tableColumns(db, "daily_wellness")
            )
            assertEquals(setOf("local_date", "updated_at"), notNullColumns(db, "daily_wellness"))
            val wellness = DailyWellnessEntity("2026-12-17", sleepMinutes = 420, walkMinutes = 35, updatedAt = 11L)
            db.dailyWellnessDao().upsert(wellness)
            assertEquals(wellness, db.dailyWellnessDao().getForDate(wellness.localDate))
            val mealColumns = tableColumns(db, "meal_entry")
            val snapshotColumns =
                setOf("source_type", "source_id", "quantity_g", "kcal", "protein_g", "carbs_g", "fat_g")
            assertTrue(snapshotColumns.all { it in mealColumns })
            assertTrue(snapshotColumns.none { it in notNullColumns(db, "meal_entry") })
            assertTrue(
                db.mealDao().all().all {
                    it.sourceType == null && it.sourceId == null && it.quantityG == null &&
                        it.kcal == null && it.proteinG == null && it.carbsG == null && it.fatG == null
                }
            )

            val sqlDb = db.openHelper.writableDatabase
            sqlDb.execSQL(
                "INSERT INTO off_product (barcode, name, brand, source, fetched_at) VALUES ('w5-test', 'offline index test', 'brand', 'off', 1)"
            )
            assertEquals(1, countFtsMatches(db, "offline"))
            sqlDb.execSQL("UPDATE off_product SET name = 'updated product' WHERE barcode = 'w5-test'")
            assertEquals(0, countFtsMatches(db, "offline"))
            assertEquals(1, countFtsMatches(db, "updated"))
            sqlDb.execSQL("DELETE FROM off_product WHERE barcode = 'w5-test'")
            assertEquals(0, countFtsMatches(db, "updated"))
            sqlDb.execSQL(
                "INSERT INTO off_product (barcode, name, source, fetched_at) VALUES ('w5-arabic-test', 'عدس مطبوخ', 'off', 2)"
            )
            assertEquals(1, countFtsMatches(db, "عدس"))

            sqlDb.execSQL(
                "INSERT INTO fast_session (started_at, expected_end, status, local_date) VALUES (10, 20, 'active', '2026-01-01')"
            )
            assertThrows(SQLiteConstraintException::class.java) {
                sqlDb.execSQL(
                    "INSERT INTO fast_session (started_at, expected_end, status, local_date) VALUES (20, 30, 'active', '2026-01-02')"
                )
            }
            sqlDb.execSQL(
                "INSERT INTO fast_session (started_at, expected_end, status, local_date) VALUES (30, 40, 'completed', '2026-01-03')"
            )
            assertThrows(SQLiteConstraintException::class.java) {
                sqlDb.execSQL("UPDATE fast_session SET status = 'active' WHERE status = 'completed'")
            }
            assertThrows(SQLiteConstraintException::class.java) {
                sqlDb.execSQL(
                    "INSERT INTO water_entry (ts, local_date, amount_ml) VALUES (1, '2026-01-01', 0)"
                )
            }
            sqlDb.execSQL(
                "INSERT INTO water_entry (ts, local_date, amount_ml) VALUES (2, '2026-01-01', 10)"
            )

            FoodDatasetUpgrade.install(db, legacy + listOf(unmatched, ambiguous), testCatalog)
            assertEquals("2026-12-17.1", db.foodDatasetDao().get()?.version)
            val meals = db.mealDao().all().associateBy { it.id }
            val migrated = requireNotNull(meals["meal-f007"])
            assertEquals("fdc:173424", migrated.foodId)
            assertNotNull(migrated.nutritionFoodId)
            assertEquals(175.0, migrated.grams, 0.0)
            assertEquals(baseline, totals(db))
            val stored = db.foodDao().all().associateBy { it.id }
            assertTrue(FoodDatasetUpgrade.isDeprecated(stored.getValue(matching.id)))
            assertEquals(edited.kcal100, stored.getValue(edited.id).kcal100, 0.0)
            assertFalse(FoodDatasetUpgrade.isDeprecated(stored.getValue(edited.id)))
            assertEquals(edited.id, meals.getValue("meal-${edited.id}").foodId)
            assertFalse(FoodDatasetUpgrade.isDeprecated(stored.getValue(unmatched.id)))
            assertEquals(unmatched.id, meals.getValue("meal-${unmatched.id}").foodId)
            for (food in listOf(ambiguous, brandedCollision, manual)) {
                assertEquals(food, stored.getValue(food.id))
                assertEquals(food.id, meals.getValue("meal-${food.id}").foodId)
            }
            val review = db.foodDatasetDao().get()?.needsReviewIds.orEmpty()
            assertTrue(listOf(edited.id, unmatched.id, ambiguous.id, brandedCollision.id).all { it in review })
            assertFalse(manual.id in review)
            assertEquals(235, stored.values.count { it.source == FoodDatasetUpgrade.V2_SOURCE })
            FoodDatasetUpgrade.install(db, legacy + listOf(unmatched, ambiguous), testCatalog)
            assertEquals(stored.size, db.foodDao().all().size)
            assertEquals(baseline, totals(db))
            println("Migration fixture: six saved meals, all daily nutrition totals unchanged, one exact ID re-pointed, edited, unmatched, ambiguous and branded-collision rows preserved for confirmation.")
        } finally {
            db.close()
            ctx.deleteDatabase(databaseName)
        }
    }

    @Test fun catalogHasSourceLabelsAndBackupsKeepPinnedNutrition() {
        val catalog = ctx.assets.open("egypt-food-offline.json").bufferedReader().use { FoodCatalog.read(it.readText()) }
        assertEquals(235, catalog.foods.size)
        assertTrue(catalog.foods.all { it.sourceLabel.isNotBlank() })
        val bread = catalog.foods.first { it.id == "eg:baladi-brown" }
        assertTrue(bread.sourceLabel.contains("FAO"))
        assertEquals(244.0, bread.kcal100, 0.0)
        assertTrue(bread.aliasesAr.contains("خبز بلدي"))
        val old = Backup.decode("{}")
        assertEquals(1, old.schema)
        val meal = com.mohammad.sport.data.MealEntryEntity("meal", 10, "LUNCH", bread.id, 175.0, 5, "snapshot:old")
        val current = Backup.decode(Backup.encode(Backup.build(0, null, listOf(bread), listOf(meal), emptyList(), catalog.version)))
        assertEquals(Backup.backupFormatVersion, current.schema)
        assertEquals(catalog.version, current.datasetVersion)
        assertEquals(bread, Backup.toFood(current.foods.single()))
        assertEquals(meal, Backup.toMeal(current.meals.single()))
    }

    @Test fun schemaOneBackupRestoresSavedMealThroughProductionPath() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ctx, AppDb::class.java).build()
        try {
            Backup.restore(db, """{
                "schema":1,"app":"sport-system","exportedAt":100,
                "foods":[{"id":"f007","nameAr":"بيض مسلوق","nameEn":"boiled egg",
                    "kcal100":155,"protein100":13,"carbs100":1.1,"fat100":11,
                    "defaultPortionGrams":55,"portionLabel":"بيضة","source":"SEED"}],
                "meals":[{"id":"v1-breakfast","dateEpochDay":20804,"meal":"BREAKFAST",
                    "foodId":"f007","grams":100,"loggedAt":100}]
            }""".trimIndent())
            assertEquals(listOf(155.0, 13.0, 1.1, 11.0), totals(db))
            val saved = db.mealDao().all().single()
            assertEquals("v1-breakfast", saved.id)
            assertEquals("f007", saved.foodId)
            assertNotNull(saved.nutritionFoodId)
        } finally {
            db.close()
        }
    }

    private suspend fun totals(db: AppDb): List<Double> {
        val byId = db.foodDao().all().associateBy { it.id }
        val meals = db.mealDao().all().sortedBy { it.id }
        return (0..3).map { field -> meals.sumOf { meal ->
            val food = byId.getValue(meal.nutritionFoodId ?: meal.foodId)
            listOf(food.kcal100, food.protein100, food.carbs100, food.fat100)[field] * meal.grams / 100
        } }
    }

    private fun userVersion(db: AppDb): Int =
        db.openHelper.writableDatabase.query("PRAGMA user_version").use { cursor ->
            assertTrue(cursor.moveToFirst())
            cursor.getInt(0)
        }

    private fun tableNames(db: AppDb): Set<String> =
        db.openHelper.writableDatabase.query(
            "SELECT name FROM sqlite_master WHERE type = 'table'"
        ).use { cursor ->
            buildSet { while (cursor.moveToNext()) add(cursor.getString(0)) }
        }

    private fun tableColumns(db: AppDb, table: String): Set<String> =
        db.openHelper.writableDatabase.query("PRAGMA table_info(`$table`)").use { cursor ->
            buildSet { while (cursor.moveToNext()) add(cursor.getString(1)) }
        }

    private fun notNullColumns(db: AppDb, table: String): Set<String> =
        db.openHelper.writableDatabase.query("PRAGMA table_info(`$table`)").use { cursor ->
            buildSet {
                while (cursor.moveToNext()) {
                    if (cursor.getInt(3) != 0) add(cursor.getString(1))
                }
            }
        }

    private fun countFtsMatches(db: AppDb, term: String): Int =
        db.openHelper.writableDatabase.query(
            "SELECT COUNT(*) FROM off_product_fts WHERE off_product_fts MATCH '$term'"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            cursor.getInt(0)
        }

    private fun createV1(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE profile (id INTEGER NOT NULL PRIMARY KEY, sex TEXT NOT NULL, birthYear INTEGER NOT NULL, heightCm REAL NOT NULL, activity TEXT NOT NULL, goal TEXT NOT NULL, targetKcalOverride INTEGER)")
        db.execSQL("CREATE TABLE food (id TEXT NOT NULL PRIMARY KEY, nameAr TEXT NOT NULL, nameEn TEXT, kcal100 REAL NOT NULL, protein100 REAL NOT NULL, carbs100 REAL NOT NULL, fat100 REAL NOT NULL, defaultPortionGrams REAL, portionLabel TEXT, source TEXT NOT NULL, barcode TEXT)")
        db.execSQL("CREATE TABLE meal_entry (id TEXT NOT NULL PRIMARY KEY, dateEpochDay INTEGER NOT NULL, meal TEXT NOT NULL, foodId TEXT NOT NULL, grams REAL NOT NULL, loggedAt INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE weight_entry (id TEXT NOT NULL PRIMARY KEY, dateEpochDay INTEGER NOT NULL, weightKg REAL NOT NULL, bodyFatPct REAL, musclePct REAL, waterPct REAL, boneKg REAL, bmrKcal INTEGER, source TEXT NOT NULL, reportImageUri TEXT)")
    }
}
