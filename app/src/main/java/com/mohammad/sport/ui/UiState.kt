package com.mohammad.sport.ui

import com.mohammad.sport.data.ProfileEntity

data class OnboardingState(
    val sex: String = "",
    val birthYear: String = "",
    val heightCm: String = "",
    val activity: String = "",
    val goal: String = ""
)

/** A profile that passed validation; the only thing onboarding is allowed to save. */
data class OnboardingProfile(
    val sex: String,
    val birthYear: Int,
    val heightCm: Double,
    val activity: String,
    val goal: String
)

data class OnboardingErrors(
    val birthYear: String? = null,
    val heightCm: String? = null,
    val selections: String? = null
)

data class MealRowUi(
    val id: String,
    val name: String,
    val grams: Int,
    val mealLabel: String,
    val kcal: Int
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
    /** اللي اتحرق بالتمرين النهارده؛ صفر يعني مفيش تمرين مسجل أو الوزن مش متسجل. */
    val burnedKcal: Int = 0
)

data class CandidateUi(
    val id: String,
    val name: String,
    val kcal100: Int,
    val grams: Int? = null,
    val sourceLabel: String? = null,
    val exactKcal100: Double = kcal100.toDouble(),
    val exactGrams: Double? = grams?.toDouble()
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
