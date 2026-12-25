package com.mohammad.sport.data.entity

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/** قراءة وكتابة جلسات الجيم. الجلسة الشغالة واحدة بس، والقيد ده بيتفرض في الريبو. */
@Dao
interface GymSessionDao {
    @Query("SELECT * FROM gym_sessions WHERE status = 'active' ORDER BY startedAt DESC LIMIT 1")
    suspend fun active(): GymSessionEntity?

    @Query("SELECT * FROM gym_sessions ORDER BY startedAt DESC")
    suspend fun all(): List<GymSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: GymSessionEntity)

    @Query("UPDATE gym_sessions SET endedAt = :endedAt, status = 'finished' WHERE id = :id AND status = 'active'")
    suspend fun finish(id: String, endedAt: Long): Int
}

/** مجموعات الجلسة، مرتبة بالتمرين وبعدين برقم المجموعة. */
@Dao
interface GymSessionSetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(set: GymSessionSetEntity)

    @Query(
        "SELECT * FROM gym_session_sets WHERE sessionId = :sessionId " +
            "ORDER BY exerciseName ASC, setNumber ASC"
    )
    suspend fun forSession(sessionId: String): List<GymSessionSetEntity>

    @Query(
        "SELECT COUNT(*) FROM gym_session_sets WHERE sessionId = :sessionId " +
            "AND exerciseName = :exerciseName"
    )
    suspend fun countForExercise(sessionId: String, exerciseName: String): Int
}

/** برنامج الأسبوع: قراية اليوم بترتيبه، ومسح اليوم قبل ما يتحفظ من جديد. */
@Dao
interface WorkoutProgramDao {
    @Query("SELECT * FROM workout_program_item WHERE weekday = :weekday ORDER BY position ASC")
    suspend fun forDay(weekday: Int): List<WorkoutProgramItemEntity>

    @Query("DELETE FROM workout_program_item WHERE weekday = :weekday")
    suspend fun clearDay(weekday: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<WorkoutProgramItemEntity>)
}
