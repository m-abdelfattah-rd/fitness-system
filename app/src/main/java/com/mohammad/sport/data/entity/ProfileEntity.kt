package com.mohammad.sport.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val sex: String? = null,
    val birthYear: Int? = null,
    val heightCm: Double? = null,
    val activityLevel: String? = null,
    val goal: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)
