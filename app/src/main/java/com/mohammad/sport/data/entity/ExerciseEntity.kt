package com.mohammad.sport.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val nameAr: String? = null,
    val muscleGroup: String,
    val equipment: String? = null,
    val videoAsset: String? = null,
    val source: String,
    val updatedAt: Long
)
