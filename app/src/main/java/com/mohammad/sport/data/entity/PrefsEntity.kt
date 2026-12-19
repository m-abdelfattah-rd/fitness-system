package com.mohammad.sport.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_preferences")
data class PrefsEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val unitSystem: String,
    val locale: String,
    val theme: String,
    val calorieGoal: Int? = null,
    val waterGoalMl: Int? = null,
    val updatedAt: Long
)
