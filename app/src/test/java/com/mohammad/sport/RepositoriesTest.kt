package com.mohammad.sport

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mohammad.sport.data.AppDb
import com.mohammad.sport.data.Backup
import com.mohammad.sport.data.BackupFile
import com.mohammad.sport.data.DailyWellnessEntity
import com.mohammad.sport.data.DailyWellnessDto
import com.mohammad.sport.data.FastDayLogEntity
import com.mohammad.sport.data.FastSessionEntity
import com.mohammad.sport.data.MealEntryEntity
import com.mohammad.sport.data.OffProductEntity
import com.mohammad.sport.data.UsdaFoodEntity
import com.mohammad.sport.data.WaterEntryEntity
import com.mohammad.sport.data.WorkoutSessionEntity
import com.mohammad.sport.data.repo.BarcodeRepository
import com.mohammad.sport.data.repo.DailyWellnessRepository
import com.mohammad.sport.data.repo.FastingRepository
import com.mohammad.sport.data.repo.FoodSearchRepository
import com.mohammad.sport.data.repo.RecipeRepository
import com.mohammad.sport.data.repo.WaterRepository
import com.mohammad.sport.data.repo.WorkoutRepository
import com.mohammad.sport.domain.Recipe
import com.mohammad.sport.domain.RecipeIngredient
import com.mohammad.sport.domain.RecipeNutritionPer100g
import java.time.LocalDate
import java.time.ZoneId
import java.time.YearMonth
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class RepositoriesTest {
    private lateinit var db: AppDb

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDb::class.java)
            .addCallback(AppDb.ftsSyncCallback)
            .build()
    }

    @After
    fun closeDatabase() {
        db.close()
    }

    @Test
    fun barcodeRepositoryKeepsSourceKcalAndTracksMisses() = runBlocking {
        val repository = BarcodeRepository(db) { 123L }
        val sourceFood = com.mohammad.sport.domain.MappedFood(
            id = "off:12345670",
            nameAr = "منتج",
            nameEn = "Product",
            kcal100 = 231.5,
            protein100 = 4.0,
            carbs100 = 20.0,
            fat100 = 12.0,
            defaultPortionGrams = 42.0,
            source = "OPEN_FOOD_FACTS",
            barcode = "12345670",
            sourceLabel = "Open Food Facts (ODbL)",
            kind = "PRODUCT_LABEL"
        )

        repository.save(sourceFood)
        val savedFood = repository.find(sourceFood.barcode)
        assertEquals(sourceFood.kcal100, savedFood?.kcal100 ?: 0.0, 0.0)
        assertEquals(sourceFood.barcode, savedFood?.barcode)

        repository.recordMiss("87654321")
        repository.recordMiss("87654321")
        val pending = db.barcodePendingDao().get("87654321")
        assertNotNull(pending)
        assertEquals(2, pending?.attempts)
        assertEquals(123L, pending?.firstSeenAt)
        assertEquals(123L, pending?.lastTryAt)
    }

    @Test
    fun offlineSearchUsesBothLocalFtsIndexes() = runBlocking {
        db.offProductDao().upsert(
            OffProductEntity(
                barcode = "12345670",
                name = "عدس مطبوخ",
                source = "OPEN_FOOD_FACTS",
                fetchedAt = 1L
            )
        )
        db.usdaFoodDao().upsert(
            listOf(
                UsdaFoodEntity(
                    fdcId = 12L,
                    description = "عدس مطبوخ",
                    dataType = "Foundation"
                )
            )
        )

        assertEquals(1, db.foodSearchDao().searchOff("\"عدس\"", 20).size)
        assertEquals(1, db.foodSearchDao().searchUsda("\"عدس\"", 20).size)
        val results = FoodSearchRepository(db).search("عدس مطبوخ")
        assertEquals(setOf("OPEN_FOOD_FACTS", "USDA"), results.map { it.source }.toSet())
        assertEquals(2, results.size)
        assertEquals(emptyList<com.mohammad.sport.data.repo.FoodSearchUi>(), FoodSearchRepository(db).search("   "))
    }

    @Test
    fun recipeRepositoryStoresNutritionSnapshotsAndStepsAtomically() = runBlocking {
        val recipe = Recipe(
            id = "domain-recipe",
            name = "شوفان بالحليب",
            ingredients = listOf(
                RecipeIngredient(
                    foodId = "food:oats",
                    nameSnapshot = "شوفان",
                    grams = 80.0,
                    nutritionPer100g = RecipeNutritionPer100g(
                        kcal = 389.0,
                        proteinG = 16.9,
                        carbsG = 66.3,
                        fatG = 6.9
                    )
                )
            ),
            servings = 2.0,
            cookedYieldGrams = 160.0
        )

        val repository = RecipeRepository(db)
        val id = repository.save(recipe, listOf("اخلط المكونات"), now = 55L)
        val saved = repository.get(id)
        assertNotNull(saved)
        assertEquals(155.6, saved?.kcalPerServing ?: 0.0, 0.000001)
        assertEquals("شوفان", saved?.ingredients?.single()?.name)
        assertEquals("اخلط المكونات", saved?.steps?.single())

        repository.delete(id)
        assertNull(repository.get(id))
        assertEquals(0, db.recipeDao().ingredients(id).size)
    }

    @Test
    fun recipeRepositoryLogsServingWithSourceNutritionSnapshot() = runBlocking {
        val recipe = Recipe(
            id = "logged-recipe",
            name = "وجبة اختبار",
            ingredients = listOf(
                RecipeIngredient(
                    foodId = "food:source",
                    nameSnapshot = "صنف مصدر",
                    grams = 100.0,
                    nutritionPer100g = RecipeNutritionPer100g(
                        kcal = 260.0,
                        proteinG = 20.0,
                        carbsG = 30.0,
                        fatG = 8.0
                    )
                )
            ),
            servings = 2.0
        )
        val repository = RecipeRepository(db)
        val recipeId = repository.save(recipe, now = 1L)

        repository.logServing(
            id = recipeId,
            servings = 1.5,
            day = LocalDate.of(2026, 12, 18).toEpochDay(),
            meal = "LUNCH",
            loggedAt = 2L,
            mealId = "logged-recipe-meal"
        )

        val meal = db.mealDao().all().single()
        assertEquals("RECIPE", meal.sourceType)
        assertEquals(recipeId.toString(), meal.sourceId)
        assertEquals("recipe-snapshot:$recipeId", meal.nutritionFoodId)
        assertEquals(meal.nutritionFoodId, meal.foodId)
        assertEquals(75.0, meal.grams, 0.000001)
        assertEquals(195.0, meal.kcal ?: 0.0, 0.000001)
        assertEquals(15.0, meal.proteinG ?: 0.0, 0.000001)
        val snapshot = db.foodDao().all().single { it.id == meal.nutritionFoodId }
        assertEquals(260.0, snapshot.kcal100, 0.000001)

        val backup = Backup.build(
            now = 3L,
            profile = null,
            foods = db.foodDao().all(),
            meals = db.mealDao().all(),
            weights = emptyList()
        )
        val restored = Backup.decode(Backup.encode(backup))
        assertEquals(meal.nutritionFoodId, restored.meals.single().nutritionFoodId)
        assertEquals(meal.foodId, restored.foods.single().id)
    }

    @Test
    fun recipeRepositoryRollsBackWhenAChildInsertFails() = runBlocking {
        db.openHelper.writableDatabase.execSQL(
            """CREATE TRIGGER reject_test_recipe_step
                BEFORE INSERT ON recipe_step
                WHEN NEW.text = 'abort'
                BEGIN
                    SELECT RAISE(ABORT, 'forced test failure');
                END""".trimIndent()
        )
        val recipe = Recipe(
            id = "rollback-test",
            name = "اختبار التراجع",
            ingredients = listOf(
                RecipeIngredient(
                    foodId = "food:test",
                    nameSnapshot = "صنف",
                    grams = 100.0,
                    nutritionPer100g = RecipeNutritionPer100g(kcal = 100.0)
                )
            )
        )

        assertThrows(SQLiteConstraintException::class.java) {
            runBlocking { RecipeRepository(db).save(recipe, listOf("تحضير", "abort"), now = 1L) }
        }
        assertEquals(emptyList<Long>(), db.recipeDao().all().map { it.id })
        assertEquals(0, db.openHelper.writableDatabase.query("SELECT COUNT(*) FROM recipe_ingredient").use {
            it.moveToFirst()
            it.getInt(0)
        })
    }

    @Test
    fun waterRepositoryPersistsDatedEntriesAndGoals() = runBlocking {
        val repository = WaterRepository(db)
        val date = LocalDate.of(2026, 12, 17)
        val timestamp = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        repository.log(amountMl = 250, timestamp = timestamp)
        repository.setGoal(date, 2250)

        assertEquals(250, db.waterDao().entriesForDate(date.toString()).sumOf { it.amountMl })
        assertEquals(2250, repository.goal(date)?.goalMl)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.log(amountMl = 0, timestamp = timestamp) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.setGoal(date, 6010) }
        }
        Unit
    }

    @Test
    fun waterUndoRemovesOnlyTheInsertedEntry() = runBlocking {
        val repository = WaterRepository(db)
        val date = LocalDate.of(2026, 12, 17)
        val timestamp = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val firstId = repository.log(amountMl = 250, timestamp = timestamp)
        repository.log(amountMl = 500, timestamp = timestamp + 1)

        repository.remove(firstId)

        assertEquals(listOf(500), db.waterDao().entriesForDate(date.toString()).map { it.amountMl })
    }

    @Test
    fun workoutRepositoryLogsOrderedSetsAndFinishesSession() = runBlocking {
        val repository = WorkoutRepository(db)
        val sessionId = repository.start("تمرين علوي", startedAt = 10L)
        assertThrows(IllegalStateException::class.java) {
            runBlocking { repository.start("تمرين آخر", startedAt = 11L) }
        }
        repository.addSet(sessionId, "ضغط صدر", reps = 8, weightKg = 30.5, loggedAt = 12L)
        repository.addSet(sessionId, "ضغط صدر", reps = 6, weightKg = 35.0, loggedAt = 13L)
        repository.finish(sessionId, endedAt = 14L)
        val session = repository.history().single()
        assertEquals("completed", session.status)
        assertEquals(14L, session.endedAt)
        assertEquals(listOf(1, 2), session.sets.map { it.setNumber })
        assertEquals(listOf(30.5, 35.0), session.sets.map { it.weightKg })
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.addSet(sessionId, "ضغط صدر", 5, 40.0, 15L) }
        }
        Unit
    }

    @Test
    fun dailyWellnessPreservesSleepAndWalkingAndBuildsActivityCalendar() = runBlocking {
        val date = LocalDate.of(2026, 12, 17)
        val repository = DailyWellnessRepository(db)
        repository.recordSleep(date, minutes = 420, updatedAt = 10L)
        repository.recordWalking(date, minutes = 35, updatedAt = 11L)

        assertEquals(
            DailyWellnessEntity(date.toString(), sleepMinutes = 420, walkMinutes = 35, updatedAt = 11L),
            db.dailyWellnessDao().getForDate(date.toString())
        )

        db.mealDao().insert(MealEntryEntity("meal", date.toEpochDay(), "LUNCH", "food", 100.0, 1L))
        db.waterDao().insert(WaterEntryEntity(ts = 2L, localDate = date.toString(), amountMl = 250))
        db.fastSessionDao().insert(
            FastSessionEntity(startedAt = 3L, expectedEnd = 4L, status = "completed", localDate = date.toString())
        )
        db.fastDayLogDao().upsert(
            FastDayLogEntity(
                hijriDate = "1448-06-07",
                gregorianDate = date.toString(),
                offsetUsed = 0,
                status = "completed",
                updatedAt = 5L
            )
        )
        db.workoutSessionDao().insert(
            WorkoutSessionEntity(
                name = "تمرين",
                startedAt = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                status = "completed"
            )
        )

        val activityDay = repository.activityCalendar(YearMonth.from(date), date).last()
        assertEquals(listOf("أكل", "مياه", "صيام", "جيم", "نوم", "مشي"), activityDay.activities)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.recordSleep(date, minutes = 0, updatedAt = 12L) }
        }
        Unit
    }

    @Test
    fun wellnessBackupRoundTripPreservesValuesAndRejectsInvalidDurations() = runBlocking {
        val saved = DailyWellnessEntity(
            localDate = "2026-12-17",
            sleepMinutes = 420,
            walkMinutes = 35,
            updatedAt = 11L
        )
        val backup = Backup.build(
            now = 12L,
            profile = null,
            foods = emptyList(),
            meals = emptyList(),
            weights = emptyList(),
            dailyWellness = listOf(saved)
        )
        Backup.restore(db, Backup.encode(backup))
        assertEquals(saved, db.dailyWellnessDao().getForDate(saved.localDate))

        val invalid = BackupFile(
            schema = Backup.backupFormatVersion,
            dailyWellness = listOf(DailyWellnessDto("2026-12-18", walkMinutes = 0, updatedAt = 12L))
        )
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { Backup.restore(db, Backup.encode(invalid)) }
        }
        Unit
    }

    @Test
    fun fastingRepositoryRejectsSecondActiveSessionWithoutChangingFirst() = runBlocking {
        val repository = FastingRepository(db)
        val date = LocalDate.of(2026, 12, 17)
        val firstId = repository.start(null, startedAt = 100L, expectedEnd = 200L, localDate = date)

        assertThrows(IllegalStateException::class.java) {
            runBlocking { repository.start(null, 300L, 400L, date) }
        }
        assertEquals(firstId, repository.activeSession()?.id)
        assertEquals(1, db.fastSessionDao().forDate(date.toString()).size)

        repository.finish(firstId, endedAt = 200L)
        assertNull(repository.activeSession())
    }

    @Test
    fun fastingRepositoryMarksEarlyFinishAndCompletionCorrectly() = runBlocking {
        val repository = FastingRepository(db)
        val date = LocalDate.of(2026, 12, 17)
        val earlyId = repository.start(null, 100L, 200L, date)
        repository.finish(earlyId, endedAt = 150L, reason = "travel")
        val early = db.fastSessionDao().forDate(date.toString()).single()
        assertEquals("ended_early", early.status)
        assertEquals("travel", early.endReason)

        val completedId = repository.start(null, 300L, 400L, date)
        repository.finish(completedId, endedAt = 400L)
        val completed = db.fastSessionDao().forDate(date.toString()).first()
        assertEquals("completed", completed.status)
    }
}
