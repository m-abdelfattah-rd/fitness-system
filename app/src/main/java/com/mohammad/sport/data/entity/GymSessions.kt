package com.mohammad.sport.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * جلسة تمرين جيم واحدة: اسمها، بدايتها، نهايتها، وحالتها (active أو finished).
 *
 * الجلسة الشغالة واحدة بس في نفس الوقت — القيد ده بيتفرض في الريبو جوه ترانزاكشن،
 * مش في الداتابيز، عشان يفضل واضح ومختبر في Kotlin بدل trigger صامت.
 */
@Entity(tableName = "gym_sessions")
data class GymSessionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val status: String,
    /** يوم برنامج الأسبوع اللي التمرينة بدأت منه (1..7)، أو null لو بدأت يدوي. */
    val programWeekday: Int? = null
)

/**
 * مجموعة واحدة جوه جلسة: اسم التمرين اللي اتكتب في الشاشة، رقمها في التمرين ده،
 * العدّات والوزن. مفيش تمرين مربوط بكتالوج هنا — الاسم نص حر زي ما المستخدم كتبه.
 */
@Entity(tableName = "gym_session_sets")
data class GymSessionSetEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val exerciseName: String,
    val setNumber: Int,
    val reps: Int,
    val weightKg: Double,
    val loggedAt: Long
)

/**
 * برنامج أسبوعي محفوظ: لكل يوم في الأسبوع تمارينه بترتيبها.
 * المفتاح (اليوم، الترتيب) فتمرين واحد في المكان ده، وإعادة حفظ اليوم بتحل محل ترتيبه القديم.
 * weekday: 1 = الاثنين … 7 = الأحد (ISO-8601).
 */
@Entity(tableName = "workout_program_item", primaryKeys = ["weekday", "position"])
data class WorkoutProgramItemEntity(
    val weekday: Int,
    val position: Int,
    val exerciseName: String
)
