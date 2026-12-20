package com.mohammad.sport

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mohammad.sport.data.AppDb
import com.mohammad.sport.data.RecipeEntity
import com.mohammad.sport.data.repo.AppRepository
import com.mohammad.sport.data.repo.LogServingReason
import com.mohammad.sport.data.repo.LogServingResult
import com.mohammad.sport.domain.Recipe
import com.mohammad.sport.domain.RecipeIngredient
import com.mohammad.sport.domain.RecipeNutritionPer100g
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

/**
 * عقد تسجيل حصة من وصفة: الجرامات بتيجي من وزن الحصة، والقيم بتتاخد من لقطة الوصفة،
 * واللقطة بتتكتب مرة واحدة وبتتعاد. وأي حالة مش مسموحة بترجع نتيجة مرفوضة بسبب واضح
 * بدل ما ترمي استثناء على الشاشة، ومفيش صف بيتكتب في الحالة دي.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class RecipeServingTest {
    private lateinit var db: AppDb
    private lateinit var repository: AppRepository

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDb::class.java)
            .addCallback(AppDb.ftsSyncCallback)
            .build()
        repository = AppRepository(context, db)
    }

    @After
    fun closeDatabase() {
        db.close()
    }

    /** وصفة ٢٠٠ جرام على حصتين: كل حصة ١٠٠ جرام، والسعرات ٢٣٥ للحصة. */
    private suspend fun savedRecipe(servings: Double = 2.0): Long = repository.saveRecipe(
        Recipe(
            id = "r-$servings",
            name = "شوفان بالموز",
            ingredients = listOf(
                RecipeIngredient(
                    foodId = "f1",
                    nameSnapshot = "شوفان",
                    grams = 100.0,
                    nutritionPer100g = RecipeNutritionPer100g(380.0, 13.0, 60.0, 7.0)
                ),
                RecipeIngredient(
                    foodId = "f2",
                    nameSnapshot = "موز",
                    grams = 100.0,
                    nutritionPer100g = RecipeNutritionPer100g(90.0, 1.0, 23.0, 0.3)
                )
            ),
            servings = servings
        )
    )

    @Test
    fun oneServingUsesTheGramsOfOneServingAndTheRecipeSnapshot() = runBlocking {
        val id = savedRecipe()
        val result = repository.logRecipeMeal(
            id = id, servings = 1.0, day = DAY, meal = "breakfast",
            loggedAt = 1_000L, mealId = "m1"
        )
        assertTrue("التسجيل نجح", result is LogServingResult.Logged)

        val meal = db.mealDao().flowForDay(DAY).first().single()
        assertEquals(100.0, meal.grams, 0.001)
        assertEquals(100.0, meal.quantityG!!, 0.001)
        assertEquals("RECIPE", meal.sourceType)
        assertEquals(id.toString(), meal.sourceId)
        assertEquals("recipe-snapshot:$id", meal.foodId)
        assertEquals(235.0, meal.kcal!!, 0.001)
        assertEquals(7.0, meal.proteinG!!, 0.001)
        assertEquals(41.5, meal.carbsG!!, 0.001)
        assertEquals(3.65, meal.fatG!!, 0.001)

        val snapshot = db.foodDao().all().single { it.id == "recipe-snapshot:$id" }
        assertEquals(235.0, snapshot.kcal100, 0.001)
        assertEquals(7.0, snapshot.protein100, 0.001)
        assertEquals(41.5, snapshot.carbs100, 0.001)
        assertEquals(3.65, snapshot.fat100, 0.001)
        assertEquals("RECIPE_SNAPSHOT", snapshot.source)
        assertEquals("recipe_snapshot", snapshot.kind)
    }

    @Test
    fun moreServingsScaleGramsAndMacrosTogether() = runBlocking {
        val id = savedRecipe()
        repository.logRecipeMeal(
            id = id, servings = 1.5, day = DAY, meal = "lunch",
            loggedAt = 2_000L, mealId = "m2"
        )
        val meal = db.mealDao().flowForDay(DAY).first().single()
        assertEquals(150.0, meal.grams, 0.001)
        assertEquals(352.5, meal.kcal!!, 0.001)
        assertEquals(10.5, meal.proteinG!!, 0.001)
        assertEquals(62.25, meal.carbsG!!, 0.001)
        assertEquals(5.475, meal.fatG!!, 0.001)
    }

    @Test
    fun theSnapshotIsWrittenOnceAndReusedOnTheNextServing() = runBlocking {
        val id = savedRecipe()
        repository.logRecipeMeal(
            id = id, servings = 1.0, day = DAY, meal = "breakfast",
            loggedAt = 1_000L, mealId = "m1"
        )
        repository.logRecipeMeal(
            id = id, servings = 2.0, day = DAY, meal = "dinner",
            loggedAt = 3_000L, mealId = "m3"
        )
        assertEquals(1, db.foodDao().all().count { it.id == "recipe-snapshot:$id" })
        assertEquals(2, db.mealDao().flowForDay(DAY).first().size)
        val snapshot = db.foodDao().all().single { it.id == "recipe-snapshot:$id" }
        assertEquals(235.0, snapshot.kcal100, 0.001)
    }

    @Test
    fun zeroServingsIsRejectedAndNothingIsWritten() = runBlocking {
        val id = savedRecipe()
        val result = repository.logRecipeMeal(
            id = id, servings = 0.0, day = DAY, meal = "breakfast",
            loggedAt = 1_000L, mealId = "m1"
        )
        assertEquals(LogServingReason.INVALID_INPUT, (result as LogServingResult.Rejected).reason)
        assertTrue(db.mealDao().flowForDay(DAY).first().isEmpty())
        assertTrue(db.foodDao().all().none { it.id == "recipe-snapshot:$id" })
    }

    @Test
    fun anUnknownRecipeIsRejected() = runBlocking {
        val result = repository.logRecipeMeal(
            id = 9_999L, servings = 1.0, day = DAY, meal = "breakfast",
            loggedAt = 1_000L, mealId = "m1"
        )
        assertEquals(LogServingReason.RECIPE_NOT_FOUND, (result as LogServingResult.Rejected).reason)
        assertTrue(db.mealDao().flowForDay(DAY).first().isEmpty())
    }

    @Test
    fun aRecipeWithoutWeightIsRejected() = runBlocking {
        val id = db.recipeDao().insert(
            RecipeEntity(
                name = "وصفة من غير وزن",
                servings = 2.0,
                totalWeightG = null,
                kcalPerServing = 100.0,
                proteinPerServing = 1.0,
                carbsPerServing = 1.0,
                fatPerServing = 1.0,
                createdAt = 1L,
                updatedAt = 1L
            )
        )
        val result = repository.logRecipeMeal(
            id = id, servings = 1.0, day = DAY, meal = "breakfast",
            loggedAt = 1_000L, mealId = "m1"
        )
        assertEquals(LogServingReason.WEIGHT_UNKNOWN, (result as LogServingResult.Rejected).reason)
        assertTrue(db.mealDao().flowForDay(DAY).first().isEmpty())
    }

    @Test
    fun aRecipeWithoutNutritionIsRejected() = runBlocking {
        val id = db.recipeDao().insert(
            RecipeEntity(
                name = "وصفة من غير قيم",
                servings = 2.0,
                totalWeightG = 200.0,
                kcalPerServing = null,
                proteinPerServing = null,
                carbsPerServing = null,
                fatPerServing = null,
                createdAt = 1L,
                updatedAt = 1L
            )
        )
        val result = repository.logRecipeMeal(
            id = id, servings = 1.0, day = DAY, meal = "breakfast",
            loggedAt = 1_000L, mealId = "m1"
        )
        assertEquals(LogServingReason.NUTRITION_UNKNOWN, (result as LogServingResult.Rejected).reason)
        assertTrue(db.mealDao().flowForDay(DAY).first().isEmpty())
    }

    private companion object {
        const val DAY = 20_000L
    }
}
