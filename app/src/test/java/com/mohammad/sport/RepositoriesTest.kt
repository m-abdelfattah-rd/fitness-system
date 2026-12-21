package com.mohammad.sport

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mohammad.sport.data.AppDb
import com.mohammad.sport.data.OffProductEntity
import com.mohammad.sport.data.UsdaFoodEntity
import com.mohammad.sport.data.repo.BarcodeRepository
import com.mohammad.sport.data.repo.FastingRepository
import com.mohammad.sport.data.repo.FoodSearchRepository
import com.mohammad.sport.data.repo.RecipeRepository
import com.mohammad.sport.data.repo.WaterRepository
import com.mohammad.sport.domain.Recipe
import com.mohammad.sport.domain.RecipeIngredient
import com.mohammad.sport.domain.RecipeNutritionPer100g
import java.time.LocalDate
import java.time.ZoneId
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
    fun barcodeSavePreservesBrandForBrandSearch() = runBlocking {
        val repository = BarcodeRepository(db) { 456L }
        repository.save(
            com.mohammad.sport.domain.MappedFood(
                id = "off:12345670", nameAr = "زبادي", nameEn = "Yogurt",
                kcal100 = 60.0, protein100 = 3.0, carbs100 = 5.0, fat100 = 3.0,
                defaultPortionGrams = 100.0, source = "OPEN_FOOD_FACTS",
                barcode = "12345670", sourceLabel = "Open Food Facts (ODbL)",
                kind = "PRODUCT_LABEL", brand = "جهينة"
            )
        )
        assertEquals("جهينة", repository.find("12345670")?.brand)
        val results = FoodSearchRepository(db).search("جهينة")
        assertEquals(listOf("زبادي"), results.map { it.name })
        assertEquals(listOf("جهينة"), results.map { it.brand })
    }

    @Test
    fun foodSearchSplitsLimitBetweenOffAndUsda() = runBlocking {
        repeat(4) { i ->
            db.offProductDao().upsert(
                OffProductEntity(barcode = "1000000$i", name = "عدس منتج $i", source = "OPEN_FOOD_FACTS", fetchedAt = 1L)
            )
        }
        db.usdaFoodDao().upsert((1L..4L).map { UsdaFoodEntity(fdcId = it, description = "عدس خام $it", dataType = "Foundation") })
        val results = FoodSearchRepository(db).search("عدس", limit = 4)
        assertEquals(4, results.size)
        assertEquals(2, results.count { it.source == "OPEN_FOOD_FACTS" })
        assertEquals(2, results.count { it.source == "USDA" })
    }

    @Test
    fun searchCacheRoundTripNormalizesQueryAndOverwritesStalePayload() = runBlocking {
        val repository = FoodSearchRepository(db)
        repository.cache("  Lentil   Soup ", "OPEN_FOOD_FACTS", "[\"old\"]", fetchedAt = 100L)
        val first = repository.cached("lentil soup", "OPEN_FOOD_FACTS")
        assertEquals("lentil soup", first?.queryNorm)
        assertEquals("[\"old\"]", first?.resultJson)
        assertEquals(100L, first?.fetchedAt)
        assertNull(repository.cached("lentil soup", "USDA"))
        repository.cache("LENTIL SOUP", "OPEN_FOOD_FACTS", "[\"new\"]", fetchedAt = 200L)
        val overwritten = repository.cached(" lentil   soup", "OPEN_FOOD_FACTS")
        assertEquals("[\"new\"]", overwritten?.resultJson)
        assertEquals(200L, overwritten?.fetchedAt)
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
