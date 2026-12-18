package com.mohammad.sport.ui

import com.mohammad.sport.domain.parseLocalizedDecimal
import com.mohammad.sport.domain.parseLocalizedInteger
import java.time.Year

internal data class OnboardingValidation(
    val profile: OnboardingProfile?,
    val errors: OnboardingErrors
)

internal fun validateOnboardingInput(
    state: OnboardingState,
    currentYear: Int = Year.now().value
): OnboardingValidation {
    val year = parseLocalizedInteger(state.birthYear)
    val height = parseLocalizedDecimal(state.heightCm)
    val yearError = when {
        state.birthYear.isBlank() -> "اكتب سنة الميلاد."
        year == null -> "اكتب سنة صحيحة بالأرقام العربية أو الإنجليزية."
        year !in (currentYear - 90)..(currentYear - 12) -> "اختار سنة ميلاد لعمر بين 12 و90 سنة."
        else -> null
    }
    val heightError = when {
        state.heightCm.isBlank() -> "اكتب الطول بالسنتيمتر."
        height == null || height <= 0.0 -> "اكتب طولًا صحيحًا أكبر من صفر."
        else -> null
    }
    val selectionError = if (
        state.sex !in setOf("MALE", "FEMALE") ||
        state.activity !in setOf("SEDENTARY", "LIGHT", "MODERATE", "ACTIVE") ||
        state.goal !in setOf("CUT", "MAINTAIN", "BULK")
    ) {
        "اختار النوع ومستوى النشاط والهدف."
    } else {
        null
    }

    val errors = OnboardingErrors(yearError, heightError, selectionError)
    val profile = if (yearError == null && heightError == null && selectionError == null && year != null && height != null) {
        OnboardingProfile(state.sex, year, height, state.activity, state.goal)
    } else {
        null
    }
    return OnboardingValidation(profile, errors)
}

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
