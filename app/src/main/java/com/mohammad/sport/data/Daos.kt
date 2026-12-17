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
