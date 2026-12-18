package com.mohammad.sport.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profile WHERE id = 1")
    fun flow(): Flow<ProfileEntity?>

    @Query("SELECT * FROM profile WHERE id = 1")
    suspend fun get(): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(p: ProfileEntity)

    @Query("DELETE FROM profile")
    suspend fun clear()
}

@Dao
interface FoodDao {
    @Query("SELECT * FROM food ORDER BY nameAr")
    fun flowAll(): Flow<List<FoodEntity>>

    @Query("SELECT * FROM food ORDER BY nameAr")
    suspend fun all(): List<FoodEntity>

    @Query("SELECT COUNT(*) FROM food")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<FoodEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(items: List<FoodEntity>)

    @Query("DELETE FROM food")
    suspend fun clear()
}

@Dao
interface MealDao {
    @Query("SELECT * FROM meal_entry WHERE dateEpochDay = :day ORDER BY loggedAt")
    fun flowForDay(day: Long): Flow<List<MealEntryEntity>>

    @Query("SELECT DISTINCT dateEpochDay FROM meal_entry WHERE dateEpochDay BETWEEN :startDay AND :endDay")
    suspend fun daysWithMeals(startDay: Long, endDay: Long): List<Long>

    @Query("SELECT * FROM meal_entry")
    suspend fun all(): List<MealEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(e: MealEntryEntity)

    @Query("UPDATE meal_entry SET foodId = :replacement, nutritionFoodId = COALESCE(nutritionFoodId, :snapshotId) WHERE foodId = :oldId")
    suspend fun repointKeepingNutrition(oldId: String, replacement: String, snapshotId: String): Int

    @Query("UPDATE meal_entry SET nutritionFoodId = :archive WHERE nutritionFoodId = :foodId OR (nutritionFoodId IS NULL AND foodId = :foodId)")
    suspend fun pinNutrition(foodId: String, archive: String): Int

    @Query("DELETE FROM meal_entry WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM meal_entry")
    suspend fun clear()
}

@Dao
interface WeightDao {
    @Query("SELECT * FROM weight_entry ORDER BY dateEpochDay DESC")
    fun flowAll(): Flow<List<WeightEntryEntity>>

    @Query("SELECT * FROM weight_entry ORDER BY dateEpochDay DESC")
    suspend fun all(): List<WeightEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(e: WeightEntryEntity)

    @Query("DELETE FROM weight_entry")
    suspend fun clear()
}

@Dao
interface FoodDatasetDao {
    @Query("SELECT * FROM food_dataset WHERE id = 1")
    suspend fun get(): FoodDatasetEntity?

    @Query("SELECT * FROM food_dataset WHERE id = 1")
    fun flow(): Flow<FoodDatasetEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun set(value: FoodDatasetEntity)
}

@Dao
interface OffProductDao {
    @Query("SELECT * FROM off_product WHERE barcode = :barcode")
    suspend fun get(barcode: String): OffProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(product: OffProductEntity)

    @Query("DELETE FROM off_product WHERE barcode = :barcode")
    suspend fun delete(barcode: String)
}

@Dao
interface BarcodePendingDao {
    @Query("SELECT * FROM barcode_pending WHERE barcode = :barcode")
    suspend fun get(barcode: String): BarcodePendingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(value: BarcodePendingEntity)

    @Query("DELETE FROM barcode_pending WHERE barcode = :barcode")
    suspend fun delete(barcode: String)
}

@Dao
interface UsdaFoodDao {
    @Query("SELECT * FROM usda_food WHERE fdc_id = :fdcId")
    suspend fun get(fdcId: Long): UsdaFoodEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(items: List<UsdaFoodEntity>)
}

@Dao
interface FoodSearchDao {
    @Query("SELECT * FROM off_product_fts WHERE off_product_fts MATCH :match LIMIT :limit")
    suspend fun searchOff(match: String, limit: Int): List<OffProductFtsEntity>

    @Query("SELECT * FROM usda_food_fts WHERE usda_food_fts MATCH :match LIMIT :limit")
    suspend fun searchUsda(match: String, limit: Int): List<UsdaFoodFtsEntity>
}

@Dao
interface SearchCacheDao {
    @Query("SELECT * FROM search_cache WHERE query_norm = :query AND source = :source LIMIT 1")
    suspend fun get(query: String, source: String): SearchCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(value: SearchCacheEntity)
}

@Dao
interface RecipeDao {
    @Query("SELECT * FROM recipe WHERE id = :id")
    suspend fun get(id: Long): RecipeEntity?

    @Query("SELECT * FROM recipe ORDER BY updated_at DESC, id DESC")
    suspend fun all(): List<RecipeEntity>

    @Query("SELECT * FROM recipe_ingredient WHERE recipe_id = :recipeId ORDER BY position")
    suspend fun ingredients(recipeId: Long): List<RecipeIngredientEntity>

    @Query("SELECT * FROM recipe_step WHERE recipe_id = :recipeId ORDER BY position")
    suspend fun steps(recipeId: Long): List<RecipeStepEntity>

    @Insert
    suspend fun insert(recipe: RecipeEntity): Long

    @Insert
    suspend fun insertIngredients(ingredients: List<RecipeIngredientEntity>)

    @Insert
    suspend fun insertSteps(steps: List<RecipeStepEntity>)

    @Query("DELETE FROM recipe WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface WaterDao {
    @Query("SELECT * FROM water_entry WHERE local_date = :localDate ORDER BY ts, id")
    fun flowForDate(localDate: String): Flow<List<WaterEntryEntity>>

    @Query("SELECT * FROM water_entry WHERE local_date = :localDate ORDER BY ts, id")
    suspend fun entriesForDate(localDate: String): List<WaterEntryEntity>

    @Query("SELECT DISTINCT local_date FROM water_entry WHERE local_date BETWEEN :startDate AND :endDate")
    suspend fun datesWithEntries(startDate: String, endDate: String): List<String>

    @Insert
    suspend fun insert(entry: WaterEntryEntity): Long

    @Query("DELETE FROM water_entry WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM water_goal WHERE effective_from <= :date ORDER BY effective_from DESC, id DESC LIMIT 1")
    suspend fun goalForDate(date: String): WaterGoalEntity?

    @Insert
    suspend fun insertGoal(goal: WaterGoalEntity): Long
}

@Dao
interface FastProtocolDao {
    @Query("SELECT * FROM fast_protocol WHERE id = :id")
    suspend fun get(id: Long): FastProtocolEntity?

    @Query("SELECT * FROM fast_protocol ORDER BY id")
    suspend fun all(): List<FastProtocolEntity>

    @Insert
    suspend fun insert(protocol: FastProtocolEntity): Long
}

@Dao
interface FastSessionDao {
    @Query("SELECT * FROM fast_session WHERE status = 'active' LIMIT 1")
    suspend fun active(): FastSessionEntity?

    @Query("SELECT * FROM fast_session WHERE local_date = :date ORDER BY started_at DESC, id DESC")
    suspend fun forDate(date: String): List<FastSessionEntity>

    @Query("SELECT DISTINCT local_date FROM fast_session WHERE local_date BETWEEN :startDate AND :endDate")
    suspend fun datesWithSessions(startDate: String, endDate: String): List<String>

    @Insert
    suspend fun insert(session: FastSessionEntity): Long

    @Query("UPDATE fast_session SET ended_at = :endedAt, status = :status, end_reason = :endReason WHERE id = :id")
    suspend fun finish(id: Long, endedAt: Long, status: String, endReason: String?): Int
}

@Dao
interface FastDayLogDao {
    @Query("SELECT * FROM fast_day_log WHERE hijri_date = :date")
    suspend fun get(date: String): FastDayLogEntity?

    @Query("SELECT DISTINCT gregorian_date FROM fast_day_log WHERE gregorian_date BETWEEN :startDate AND :endDate")
    suspend fun datesWithLogs(startDate: String, endDate: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: FastDayLogEntity)
}

@Dao
interface WorkoutSessionDao {
    @Query("SELECT * FROM workout_session WHERE status = 'active' LIMIT 1")
    suspend fun active(): WorkoutSessionEntity?

    @Query("SELECT * FROM workout_session ORDER BY started_at DESC, id DESC")
    suspend fun all(): List<WorkoutSessionEntity>

    @Query("SELECT started_at FROM workout_session WHERE started_at >= :startMillis AND started_at < :endMillis")
    suspend fun startTimesBetween(startMillis: Long, endMillis: Long): List<Long>

    @Insert
    suspend fun insert(session: WorkoutSessionEntity): Long

    @Query("UPDATE workout_session SET ended_at = :endedAt, status = 'completed' WHERE id = :id AND status = 'active'")
    suspend fun finish(id: Long, endedAt: Long): Int
}

@Dao
interface WorkoutSetDao {
    @Query("SELECT * FROM workout_set WHERE session_id = :sessionId ORDER BY logged_at, id")
    suspend fun forSession(sessionId: Long): List<WorkoutSetEntity>

    @Query("SELECT * FROM workout_set ORDER BY logged_at DESC, id DESC")
    suspend fun all(): List<WorkoutSetEntity>

    @Query("SELECT COUNT(*) FROM workout_set WHERE session_id = :sessionId AND exercise_name = :exerciseName")
    suspend fun countForExercise(sessionId: Long, exerciseName: String): Int

    @Insert
    suspend fun insert(set: WorkoutSetEntity): Long
}

@Dao
interface DailyWellnessDao {
    @Query("SELECT * FROM daily_wellness WHERE local_date = :localDate")
    suspend fun getForDate(localDate: String): DailyWellnessEntity?

    @Query("SELECT * FROM daily_wellness WHERE local_date = :localDate")
    fun flowForDate(localDate: String): Flow<DailyWellnessEntity?>

    @Query("SELECT * FROM daily_wellness WHERE local_date BETWEEN :startDate AND :endDate")
    suspend fun forRange(startDate: String, endDate: String): List<DailyWellnessEntity>

    @Query("SELECT * FROM daily_wellness ORDER BY local_date")
    suspend fun all(): List<DailyWellnessEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: DailyWellnessEntity)
}
