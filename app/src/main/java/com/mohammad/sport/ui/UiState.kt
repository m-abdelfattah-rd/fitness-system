package com.mohammad.sport.ui

import com.mohammad.sport.data.ProfileEntity

/**
 * الافتراضات دي قرار منتج (الأرقام اللي الفورم بيفتح بيها)، مش بديل لقيمة مش بتتقري:
 * لو حد مسح الخانة، readOnboarding (ui/Screens.kt) بتمنع الحفظ وبتقول السبب.
 */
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
    val kcal: Int,
    /** مفتاح الوجبة زي ما هو في قاعدة البيانات (BREAKFAST/LUNCH/DINNER/SNACK)، للتعديل مش للعرض. */
    val mealKey: String = ""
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
    val burnedKcal: Int = 0,
    /** اقتراح محرك التغذية الأسبوعي بسعرات/يوم؛ صفر يعني مفيش اقتراح (بيانات مش كفاية أو الوزن ثابت). */
    val weeklyAdjustmentKcal: Int = 0,
    /** ميل الوزن أسبوعيًا اللي الاقتراح اتحسب منه؛ null يعني مفيش قياسات كفاية. */
    val weightTrendKgPerWeek: Double? = null,
    /** عدد الأيام اللي فيها أكل مسجل — شرط المحرك إنه يبقى 10 على الأقل. */
    val loggedDays: Int = 0,
    /** الهدف المحسوب كان تحت حد الأمان واترفع له؛ الواجهة بتقول ده بهدوء. */
    val targetBelowFloor: Boolean = false,
    val targetFloorKcal: Int = 0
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
    val exactKcal100: Double = kcal100.toDouble(),
    /** الماكروز لكل 100 جم، عشان محرر تصحيح القيم يفتح على القيم الحالية مش على صفر. */
    val protein100: Double = 0.0,
    val carbs100: Double = 0.0,
    val fat100: Double = 0.0,
    /** الحصة الافتراضية، عشان فورم نسخ الصنف يفتح متعبّي بيها. */
    val defaultPortionGrams: Double? = null,
    val portionLabel: String? = null
)

data class FoodNutritionInput(
    val kcal100: Double,
    val protein100: Double,
    val carbs100: Double,
    val fat100: Double
)

sealed interface FoodNutritionValidation {
    data class Valid(val values: FoodNutritionInput) : FoodNutritionValidation
    data class Invalid(val message: String) : FoodNutritionValidation
}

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
