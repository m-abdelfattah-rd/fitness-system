package com.mohammad.sport.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = 1,
    val sex: String,
    val birthYear: Int,
    val heightCm: Double,
    val activity: String,
    val goal: String,
    val targetKcalOverride: Int? = null
)

@Entity(tableName = "food")
data class FoodEntity(
    @PrimaryKey val id: String,
    val nameAr: String,
    val nameEn: String? = null,
    val kcal100: Double,
    val protein100: Double,
    val carbs100: Double,
    val fat100: Double,
    val defaultPortionGrams: Double? = null,
    val portionLabel: String? = null,
    val source: String = "MANUAL",
    val barcode: String? = null
)

@Entity(tableName = "meal_entry")
data class MealEntryEntity(
    @PrimaryKey val id: String,
    val dateEpochDay: Long,
    val meal: String,
    val foodId: String,
    val grams: Double,
    val loggedAt: Long
)

@Entity(tableName = "weight_entry")
data class WeightEntryEntity(
    @PrimaryKey val id: String,
    val dateEpochDay: Long,
    val weightKg: Double,
    val bodyFatPct: Double? = null,
    val musclePct: Double? = null,
    val waterPct: Double? = null,
    val boneKg: Double? = null,
    val bmrKcal: Int? = null,
    val source: String = "MANUAL",
    val reportImageUri: String? = null
)
