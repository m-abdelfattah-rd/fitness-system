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

    @Query("SELECT * FROM food WHERE id = :id")
    suspend fun getById(id: String): FoodEntity?

    /** نسخة المستخدم الوحيدة لصنف أصلي، إن وجدت (#202). */
    @Query("SELECT * FROM food WHERE source = 'USER_COPY' AND copyOfId = :copyOfId LIMIT 1")
    suspend fun userCopyOf(copyOfId: String): FoodEntity?

    /** نسخة المستخدم لباركود، عشان بحث الباركود يرجّعها هي بدل صف OFF الأصلي. */
    @Query(
        "SELECT * FROM food WHERE source = 'USER_COPY' AND (barcode = :barcode OR copyOfId = :offId) LIMIT 1"
    )
    suspend fun userCopyByBarcode(barcode: String, offId: String): FoodEntity?

    /**
     * تصحيح قيم صنف. بيغيّر الصف المحلي بس؛ كتالوج الأصول المشترك ما بيتلمسش،
     * وFoodDatasetUpgrade بيسيب الصف اللي بصمته اتغيّرت بدل ما يكتب فوقه.
     */
    @Query("UPDATE food SET kcal100 = :kcal100, protein100 = :protein100, carbs100 = :carbs100, fat100 = :fat100 WHERE id = :id")
    suspend fun updateNutrition(id: String, kcal100: Double, protein100: Double, carbs100: Double, fat100: Double): Int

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

    /** أحدث الوجبات عبر كل الأيام، عشان قسم «أكلته قريب» في إضافة الأكل. */
    @Query("SELECT * FROM meal_entry ORDER BY loggedAt DESC LIMIT :limit")
    fun flowRecent(limit: Int): Flow<List<MealEntryEntity>>

    /** الأيام اللي فيها أكل مسجل، عشان تقويم النشاط. */
    @Query("SELECT DISTINCT dateEpochDay FROM meal_entry WHERE dateEpochDay BETWEEN :start AND :end")
    suspend fun daysWithMeals(start: Long, end: Long): List<Long>

    @Query("SELECT * FROM meal_entry")
    suspend fun all(): List<MealEntryEntity>

    /** عدد الأيام اللي فيها أكل مسجل — المدخل لشرط العشرة أيام في اقتراح محرك التغذية. */
    @Query("SELECT COUNT(DISTINCT dateEpochDay) FROM meal_entry")
    fun flowLoggedDays(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(e: MealEntryEntity)

    @Query("UPDATE meal_entry SET foodId = :replacement, nutritionFoodId = COALESCE(nutritionFoodId, :snapshotId) WHERE foodId = :oldId")
    suspend fun repointKeepingNutrition(oldId: String, replacement: String, snapshotId: String): Int

    @Query("UPDATE meal_entry SET nutritionFoodId = :archive WHERE nutritionFoodId = :foodId OR (nutritionFoodId IS NULL AND foodId = :foodId)")
    suspend fun pinNutrition(foodId: String, archive: String): Int

    /** تعديل سطر مسجل: الجرامات والوجبة بس؛ القيم الغذائية المثبتة ما تتلمسش. */
    @Query("UPDATE meal_entry SET grams = :grams, meal = :meal WHERE id = :id")
    suspend fun updateGramsAndMeal(id: String, grams: Double, meal: String): Int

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

    /** الأيام اللي فيها مياه مسجلة. */
    @Query(
        "SELECT DISTINCT local_date FROM water_entry WHERE local_date BETWEEN :start AND :end"
    )
    suspend fun datesWithEntries(start: String, end: String): List<String>

    @Query("SELECT * FROM water_entry WHERE local_date = :localDate ORDER BY ts, id")
    suspend fun entriesForDate(localDate: String): List<WaterEntryEntity>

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

    /** الأيام اللي فيها صيام مسجل. */
    @Query(
        "SELECT DISTINCT local_date FROM fast_session WHERE local_date BETWEEN :start AND :end"
    )
    suspend fun datesWithSessions(start: String, end: String): List<String>

    @Query("SELECT * FROM fast_session WHERE local_date = :date ORDER BY started_at DESC, id DESC")
    suspend fun forDate(date: String): List<FastSessionEntity>

    @Insert
    suspend fun insert(session: FastSessionEntity): Long

    @Query("UPDATE fast_session SET ended_at = :endedAt, status = :status, end_reason = :endReason WHERE id = :id")
    suspend fun finish(id: Long, endedAt: Long, status: String, endReason: String?): Int
}

@Dao
interface FastDayLogDao {
    @Query("SELECT * FROM fast_day_log WHERE hijri_date = :date")
    suspend fun get(date: String): FastDayLogEntity?

    /** الأيام اللي فيها سجل صيام. */
    @Query(
        "SELECT DISTINCT gregorian_date FROM fast_day_log " +
            "WHERE gregorian_date BETWEEN :start AND :end"
    )
    suspend fun datesWithLogs(start: String, end: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: FastDayLogEntity)
}
