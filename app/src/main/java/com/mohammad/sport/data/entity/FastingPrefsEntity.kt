package com.mohammad.sport.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_fasting_preferences")
data class FastingPrefsEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val protocol: String,
    val targetHours: Int,
    val startTime: String,
    val endTime: String,
    val allowWater: Int,
    val allowCoffee: Int,
    val updatedAt: Long
)
