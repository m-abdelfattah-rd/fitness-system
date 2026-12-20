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
    val status: String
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
