package com.mohammad.sport.data.entity

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * يوم واحد من قرايات الساعة أو من استيراد Huawei: خطوات، نبض راحة، ودقايق نوم.
 *
 * صف واحد لكل تاريخ (index فريد على localDate)، وأي قراية مش موجودة تفضل null —
 * مفيش صفر بيتكتب مكان قراية مفيش عليها دليل.
 */
@Entity(tableName = "daily_wellness", indices = [Index(value = ["localDate"], unique = true)])
data class DailyWellnessEntity(
    @PrimaryKey val id: String,
    val localDate: String,
    val steps: Int? = null,
    val restingHeartRate: Int? = null,
    val sleepMinutes: Int? = null,
    val source: String,
    val updatedAt: Long
)

@Dao
interface DailyWellnessDao {
    @Query("SELECT * FROM daily_wellness ORDER BY localDate DESC LIMIT :limit")
    suspend fun latest(limit: Int): List<DailyWellnessEntity>

    @Query("SELECT * FROM daily_wellness WHERE localDate = :date LIMIT 1")
    suspend fun byDate(date: String): DailyWellnessEntity?

    /** قراية اليوم كـFlow، عشان الشاشة تتحدث لوحدها. */
    @Query("SELECT * FROM daily_wellness WHERE localDate = :date LIMIT 1")
    fun flowForDate(date: String): Flow<DailyWellnessEntity?>

    /** قرايات مدى من التواريخ، لبناء تقويم الشهر مرة واحدة. */
    @Query("SELECT * FROM daily_wellness WHERE localDate BETWEEN :start AND :end")
    suspend fun forRange(start: String, end: String): List<DailyWellnessEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: DailyWellnessEntity)
}
