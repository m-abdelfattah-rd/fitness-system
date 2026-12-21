package com.mohammad.sport.ui

import com.mohammad.sport.data.repo.BulkFoodNutritionEdit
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

data class ManualFoodInput(
    val nameAr: String,
    val values: FoodNutritionInput,
    val defaultPortionGrams: Double? = null,
    val portionLabel: String? = null
)

sealed interface ManualFoodValidation {
    data class Valid(val input: ManualFoodInput) : ManualFoodValidation
    data class Invalid(val message: String) : ManualFoodValidation
}

/** صنف جديد يدوي: الاسم والقيم لكل 100 جم، والحصة اختيارية بس لو اتكتبت لازم تبقى موجبة. */
internal fun validateManualFood(
    name: String, kcal: String, protein: String, carbs: String, fat: String,
    portionGrams: String, portionLabel: String
): ManualFoodValidation {
    val cleanName = name.trim()
    if (cleanName.isEmpty()) return ManualFoodValidation.Invalid("اكتب اسم الصنف.")
    val nutrition = validateFoodNutrition(kcal, protein, carbs, fat)
    if (nutrition is FoodNutritionValidation.Invalid) return ManualFoodValidation.Invalid(nutrition.message)
    val portion = if (portionGrams.isBlank()) null else parseLocalizedDecimal(portionGrams)
        ?.takeIf { it.isFinite() && it > 0.0 && it <= 5000.0 }
        ?: return ManualFoodValidation.Invalid("اكتب وزن حصة بالجرام أكبر من صفر، أو سيبه فاضي.")
    return ManualFoodValidation.Valid(
        ManualFoodInput(cleanName, (nutrition as FoodNutritionValidation.Valid).values, portion,
            portionLabel.trim().takeIf { it.isNotEmpty() })
    )
}

/** صف تعديل جماعي كنصوص خانات (#208)، قبل ما يتحول لقيم. */
internal data class BulkFoodRowText(
    val id: String,
    val name: String,
    val kcal: String,
    val protein: String,
    val carbs: String,
    val fat: String
)

/**
 * قراءة صفوف التعديل الجماعي كلها: بترجع التعديلات الصالحة وأخطاء الصفوف
 * الغلط بمعرّف كل صف وسببه مكتوب باسم الصنف، عشان يتعرض تحت الصف نفسه.
 * لو فيه أي خطأ، الحفظ كله ممنوع — اللي بينادي ما بيبعتش التعديلات أصلًا.
 */
internal fun readBulkFoodRows(
    rows: List<BulkFoodRowText>
): Pair<List<BulkFoodNutritionEdit>, Map<String, String>> {
    val edits = mutableListOf<BulkFoodNutritionEdit>()
    val errors = linkedMapOf<String, String>()
    for (row in rows) {
        when (val validation = validateFoodNutrition(row.kcal, row.protein, row.carbs, row.fat)) {
            is FoodNutritionValidation.Valid -> edits += BulkFoodNutritionEdit(
                id = row.id,
                name = row.name,
                kcal100 = validation.values.kcal100,
                protein100 = validation.values.protein100,
                carbs100 = validation.values.carbs100,
                fat100 = validation.values.fat100
            )
            is FoodNutritionValidation.Invalid ->
                errors[row.id] = "«${row.name}»: ${validation.message}"
        }
    }
    return edits to errors
}
