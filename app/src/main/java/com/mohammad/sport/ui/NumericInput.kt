package com.mohammad.sport.ui

import com.mohammad.sport.domain.parseLocalizedDecimal
import com.mohammad.sport.domain.parseLocalizedInteger

/** القيم اللي اتقريت من فورم الوزن بعد التحقق. مفيش رقم هنا جه من `?:`. */
internal data class WeightInputValues(
    val weightKg: Double,
    val bodyFatPct: Double?,
    val musclePct: Double?,
    val waterPct: Double?,
    val boneKg: Double?,
    val bmrKcal: Int?
)

internal sealed interface WeightInputValidation {
    data class Valid(val values: WeightInputValues) : WeightInputValidation
    data class Invalid(val message: String) : WeightInputValidation
}

/**
 * عقد فورم الوزن: الوزن مطلوب وأكبر من 20 كجم. النسب اختيارية، لكن اللي بيتكتب منها
 * لازم يتقري ويكون بين 0 و100 — قيمة مش مفهومة بتترفض برسالة، مش بتتشال في صمت.
 */
internal fun validateWeightInput(
    weight: String,
    fat: String,
    muscle: String,
    water: String,
    bone: String,
    bmr: String
): WeightInputValidation {
    val weightKg = parseLocalizedDecimal(weight)
        ?.takeIf { it > 20.0 }
        ?: return WeightInputValidation.Invalid("اكتب وزنًا صحيحًا أكبر من 20 كجم.")

    fun percent(value: String, label: String): Pair<Double?, String?> {
        if (value.isBlank()) return null to null
        val parsed = parseLocalizedDecimal(value)
        return if (parsed != null && parsed in 0.0..100.0) {
            parsed to null
        } else {
            null to "اكتب نسبة $label بين 0 و100."
        }
    }

    val (bodyFat, fatError) = percent(fat, "الدهون")
    if (fatError != null) return WeightInputValidation.Invalid(fatError)
    val (musclePct, muscleError) = percent(muscle, "العضلات")
    if (muscleError != null) return WeightInputValidation.Invalid(muscleError)
    val (waterPct, waterError) = percent(water, "المياه")
    if (waterError != null) return WeightInputValidation.Invalid(waterError)

    val boneKg = if (bone.isBlank()) null else parseLocalizedDecimal(bone)
    if (bone.isNotBlank() && (boneKg == null || boneKg <= 0.0)) {
        return WeightInputValidation.Invalid("اكتب وزن عظم صحيحًا أكبر من صفر أو اتركه فارغًا.")
    }

    val bmrKcal = if (bmr.isBlank()) null else parseLocalizedInteger(bmr)
    if (bmr.isNotBlank() && (bmrKcal == null || bmrKcal <= 0)) {
        return WeightInputValidation.Invalid("اكتب رقم BMR صحيحًا أكبر من صفر أو اتركه فارغًا.")
    }

    return WeightInputValidation.Valid(
        WeightInputValues(weightKg, bodyFat, musclePct, waterPct, boneKg, bmrKcal)
    )
}
