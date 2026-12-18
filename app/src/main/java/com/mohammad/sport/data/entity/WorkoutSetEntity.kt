package com.mohammad.sport.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "exercise_entry_sets")
data class WorkoutSetEntity(
    @PrimaryKey val id: String,
    val entryId: String,
    val setIndex: Int,
    val reps: Int,
    val weightKg: Double,
    val rpe: Double? = null,
    val isWarmup: Int,
    val loggedAt: Long
)
