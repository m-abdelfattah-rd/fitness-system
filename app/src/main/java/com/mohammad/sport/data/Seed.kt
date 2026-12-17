package com.mohammad.sport.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class SeedFood(
    val id: String,
    val nameAr: String,
    val nameEn: String? = null,
    val kcal100: Double,
    val protein100: Double,
    val carbs100: Double,
    val fat100: Double,
    val defaultPortionGrams: Double? = null,
    val portionLabel: String? = null
)

object Seed {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): List<FoodEntity> =
        json.decodeFromString<List<SeedFood>>(text).map {
            FoodEntity(
                id = it.id,
                nameAr = it.nameAr,
                nameEn = it.nameEn,
                kcal100 = it.kcal100,
                protein100 = it.protein100,
                carbs100 = it.carbs100,
                fat100 = it.fat100,
                defaultPortionGrams = it.defaultPortionGrams,
                portionLabel = it.portionLabel,
                source = "SEED"
            )
        }
}
