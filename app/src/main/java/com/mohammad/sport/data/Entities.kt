package com.mohammad.sport.data

import androidx.room.ColumnInfo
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
    val barcode: String? = null,
    @ColumnInfo(defaultValue = "'[]'") val aliasesAr: List<String> = emptyList(),
    @ColumnInfo(defaultValue = "'legacy'") val kind: String = "legacy",
    val sourceNote: String? = null,
    @ColumnInfo(defaultValue = "'إدخال يدوي'") val sourceLabel: String = "إدخال يدوي",
    /** نسخة المستخدم الشخصية (source = USER_COPY) مربوطة بمعرّف الصنف الأصلي؛ الأصل نفسه null. */
    val copyOfId: String? = null
)

@Entity(tableName = "meal_entry")
data class MealEntryEntity(
    @PrimaryKey val id: String,
    val dateEpochDay: Long,
    val meal: String,
    val foodId: String,
    val grams: Double,
    val loggedAt: Long,
    val nutritionFoodId: String? = null,
    @ColumnInfo(name = "source_type") val sourceType: String? = null,
    @ColumnInfo(name = "source_id") val sourceId: String? = null,
    @ColumnInfo(name = "quantity_g") val quantityG: Double? = null,
    val kcal: Double? = null,
    @ColumnInfo(name = "protein_g") val proteinG: Double? = null,
    @ColumnInfo(name = "carbs_g") val carbsG: Double? = null,
    @ColumnInfo(name = "fat_g") val fatG: Double? = null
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

@Entity(tableName = "food_dataset")
data class FoodDatasetEntity(
    @PrimaryKey val id: Int = 1,
    val version: String,
    val sourceDigestsJson: String,
    val needsReviewIds: List<String>
)
