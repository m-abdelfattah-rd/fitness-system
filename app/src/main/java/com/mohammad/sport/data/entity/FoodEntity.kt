package com.mohammad.sport.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "foods")
data class FoodEntity(
    @PrimaryKey val id: String,
    val name: String,
    val nameEn: String? = null,
    val brand: String? = null,
    val kcalPer100: Double,
    val proteinPer100: Double,
    val carbsPer100: Double,
    val fatPer100: Double,
    val defaultPortionGrams: Double,
    val portionLabel: String? = null,
    val barcode: String? = null,
    val source: String,
    val updatedAt: Long
)
