package com.mohammad.sport.data.entity

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: ProfileEntity)

    @Query("SELECT * FROM profiles ORDER BY createdAt ASC LIMIT 1")
    suspend fun current(): ProfileEntity?
}

@Dao
interface FoodDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(food: FoodEntity)

    @Update
    suspend fun update(food: FoodEntity)

    @Query("SELECT * FROM foods WHERE id = :id")
    suspend fun byId(id: String): FoodEntity?
}

@Dao
interface FoodEntryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: FoodEntryEntity)

    @Query("SELECT * FROM food_entries WHERE localDate = :localDate ORDER BY loggedAt ASC")
    suspend fun forDate(localDate: String): List<FoodEntryEntity>

    @Query("SELECT COALESCE(SUM(kcal), 0.0) FROM food_entries WHERE localDate = :localDate")
    suspend fun kcalTotal(localDate: String): Double

    @Query("DELETE FROM food_entries WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface WorkoutDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: WorkoutEntity)

    @Query("SELECT * FROM exercise_entries WHERE localDate = :localDate ORDER BY startedAt ASC")
    fun flowForDate(localDate: String): Flow<List<WorkoutEntity>>

    /** الأيام اللي فيها تمرين مسجل. */
    @Query(
        "SELECT DISTINCT localDate FROM exercise_entries WHERE localDate BETWEEN :start AND :end"
    )
    suspend fun datesWithEntries(start: String, end: String): List<String>
}
