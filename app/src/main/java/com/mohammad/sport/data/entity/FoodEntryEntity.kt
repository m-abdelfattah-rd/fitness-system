package com.mohammad.sport.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A logged food entry. The nutrition values are copied from the food at logging
 * time (see [fromFood]) so editing a food later never rewrites history and the
 * totals of a past day never move.
 */
@Entity(tableName = "food_entries")
data class FoodEntryEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val foodId: String? = null,
    val variantId: String? = null,
    val localDate: String,
    val mealTypeId: String? = null,
    val grams: Double,
    val kcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val kcalPer100Snapshot: Double,
    val foodNameSnapshot: String,
    val loggedAt: Long,
    val sourceType: String? = null,
    val sourceId: String? = null
) {
    companion object {
        fun fromFood(
            id: String,
            food: FoodEntity,
            grams: Double,
            localDate: String,
            profileId: String,
            mealTypeId: String? = null,
            loggedAt: Long,
            sourceType: String? = null,
            sourceId: String? = null
        ): FoodEntryEntity {
            val factor = grams / 100.0
            return FoodEntryEntity(
                id = id,
                profileId = profileId,
                foodId = food.id,
                variantId = null,
                localDate = localDate,
                mealTypeId = mealTypeId,
                grams = grams,
                kcal = food.kcalPer100 * factor,
                proteinG = food.proteinPer100 * factor,
                carbsG = food.carbsPer100 * factor,
                fatG = food.fatPer100 * factor,
                kcalPer100Snapshot = food.kcalPer100,
                foodNameSnapshot = food.name,
                loggedAt = loggedAt,
                sourceType = sourceType,
                sourceId = sourceId
            )
        }
    }
}
