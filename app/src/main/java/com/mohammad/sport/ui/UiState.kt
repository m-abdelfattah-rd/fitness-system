package com.mohammad.sport.ui

import com.mohammad.sport.data.ProfileEntity

data class OnboardingState(
    val sex: String = "MALE",
    val birthYear: String = "2003",
    val heightCm: String = "175",
    val activity: String = "LIGHT",
    val goal: String = "CUT"
)

data class MealRowUi(
    val id: String,
    val name: String,
    val grams: Int,
    val mealLabel: String,
    // Null = unknown (e.g. legacy recipe row without kcal snapshot); never display as 0.
    val kcal: Int?
)

data class TodayState(
    val dateLabel: String,
    val consumedKcal: Int,
    val targetKcal: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val targetProteinG: Int,
    val targetCarbsG: Int,
    val targetFatG: Int,
    val meals: List<MealRowUi>,
    val currentWeightKg: Double,
    val showUsualMeal: Boolean = false,
    val usualMealCount: Int = 0,
    val usualMealBusy: Boolean = false,
    val usualMealNote: String? = null,
    val usualMealOptions: List<Pair<String, String>> = emptyList(),
    // True when a meal has unknown kcal, so consumedKcal understates the day.
    val totalIncomplete: Boolean = false
)

data class CandidateUi(
    val id: String,
    val name: String,
    val kcal100: Int,
    val grams: Int,
    val sourceLabel: String? = null,
    val exactKcal100: Double = kcal100.toDouble(),
    val exactGrams: Double = grams.toDouble()
)

data class SelectedFoodUi(
    val name: String,
    val kcal100: Int,
    val gramsText: String,
    val meal: String,
    val kcalForGrams: Int,
    val valueKind: String? = null,
    val sourceLabel: String? = null,
    val sourceNote: String? = null,
    val exactKcal100: Double = kcal100.toDouble()
)

data class AddFoodState(
    val query: String,
    val candidates: List<CandidateUi>,
    val selected: SelectedFoodUi?,
    val datasetVersion: String? = null,
    val needsReview: List<String> = emptyList(),
    val datasetError: String? = null
)

data class WeightState(
    val weight: String = "",
    val fat: String = "",
    val muscle: String = "",
    val water: String = "",
    val bone: String = "",
    val bmr: String = "",
    val note: String? = null,
    val history: List<String> = emptyList()
)

sealed interface ProfileLoadState {
    data object Loading : ProfileLoadState
    data class Loaded(val profile: ProfileEntity?) : ProfileLoadState
}

data class BackupState(val message: String = "", val isError: Boolean = false)
