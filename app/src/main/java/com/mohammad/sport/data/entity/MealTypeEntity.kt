package com.mohammad.sport.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "meal_types")
data class MealTypeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val nameAr: String,
    val sortOrder: Int,
    val defaultTime: String? = null
)
