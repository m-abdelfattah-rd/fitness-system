package com.mohammad.sport.ui

import com.mohammad.sport.domain.parseLocalizedDecimal

/**
 * قراءة قيم الصنف اللي المستخدم بيصحّحها. الأرقام العربية مقبولة وبتتحوّل،
 * واللي مش مفهوم بيترفض برسالة بتقول أنهي خانة — مفيش صفر صامت بدل رقم مش مقروء.
 * الحدود: سعرات 1..900 لكل 100 جم، وكل ماكرو 0..100 جم لكل 100 جم.
 */
internal fun validateFoodNutrition(
    kcal: String,
    protein: String,
    carbs: String,
    fat: String
): FoodNutritionValidation {
    val kcal100 = parseLocalizedDecimal(kcal)?.takeIf { it > 0.0 && it <= 900.0 }
        ?: return FoodNutritionValidation.Invalid("اكتب سعرات لكل 100 جم بين 1 و900.")
    fun macro(text: String): Double? =
        parseLocalizedDecimal(text)?.takeIf { it >= 0.0 && it <= 100.0 }
    val protein100 = macro(protein) ?: return FoodNutritionValidation.Invalid(
        "اكتب بروتين لكل 100 جم بين 0 و100."
    )
    val carbs100 = macro(carbs) ?: return FoodNutritionValidation.Invalid(
        "اكتب كارب لكل 100 جم بين 0 و100."
    )
    val fat100 = macro(fat) ?: return FoodNutritionValidation.Invalid(
        "اكتب دهون لكل 100 جم بين 0 و100."
    )
    return FoodNutritionValidation.Valid(
        FoodNutritionInput(kcal100, protein100, carbs100, fat100)
    )
}
