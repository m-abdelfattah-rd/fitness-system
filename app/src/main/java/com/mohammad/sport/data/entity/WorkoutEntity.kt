package com.mohammad.sport.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "exercise_entries")
data class WorkoutEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val exerciseId: String,
    val localDate: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val notes: String? = null,
    val kcalBurned: Double? = null
)
