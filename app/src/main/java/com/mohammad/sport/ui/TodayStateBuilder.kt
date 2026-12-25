package com.mohammad.sport.ui

import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.MealEntryEntity
import com.mohammad.sport.data.ProfileEntity
import com.mohammad.sport.data.WeightEntryEntity
import com.mohammad.sport.domain.Nutrition
import java.time.LocalDate
import java.time.Year

/**
 * حساب واحد لحالة اليوم، بتستخدمه الشاشة والويدجت مع بعض: نفس الهدف من البروفايل والوزن،
 * ونفس سعرات كل صنف من خريطة الأكل، ونفس ميل الوزن والاقتراح الأسبوعي. مفيش أي قراءة من
 * الـViewModel هنا، كله بيدخل كمعاملات، فالنتيجة قابلة للاختبار ومش بتعتمد على الـcomposition.
 */
fun buildTodayState(
    profile: ProfileEntity,
    weightKg: Double,
    weights: List<WeightEntryEntity>,
    meals: List<MealEntryEntity>,
    foods: List<FoodEntity>,
    dayEpochDay: Long,
    burnedKcal: Int,
    loggedDays: Int
): TodayState {
    val age = (Year.now().value - profile.birthYear).coerceIn(12, 90)
    val bmr = Nutrition.bmrMifflin(profile.sex, weightKg, profile.heightCm, age)
    val tdee = Nutrition.tdee(bmr, profile.activity)
    val target = profile.targetKcalOverride?.toDouble() ?: Nutrition.baseTargetKcal(tdee, profile.goal)
    val macros = Nutrition.macros(target, weightKg, profile.goal)
    val byId = foods.associateBy { it.id }

    var consumed = 0.0
    var protein = 0.0
    var carbs = 0.0
    var fat = 0.0
    for (e in meals) {
        val f = byId[e.nutritionFoodId ?: e.foodId] ?: continue
        val factor = e.grams / 100.0
        consumed += f.kcal100 * factor
        protein += f.protein100 * factor
        carbs += f.carbs100 * factor
        fat += f.fat100 * factor
    }

    // اقتراح محرك التغذية الأسبوعي: ميل الوزن من القياسات + عدد الأيام المسجلة.
    val trend = Nutrition.weightTrendKgPerWeek(weights.map { it.dateEpochDay to it.weightKg })

    return TodayState(
        dateLabel = LocalDate.ofEpochDay(dayEpochDay).toString(),
        consumedKcal = consumed.toInt(),
        burnedKcal = burnedKcal,
        targetKcal = target.toInt(),
        proteinG = protein.toInt(),
        carbsG = carbs.toInt(),
        fatG = fat.toInt(),
        targetProteinG = macros.proteinG.toInt(),
        targetCarbsG = macros.carbsG.toInt(),
        targetFatG = macros.fatG.toInt(),
        meals = meals.map { e ->
            val f = byId[e.nutritionFoodId ?: e.foodId]
            MealRowUi(
                id = e.id,
                name = f?.nameAr ?: "صنف محذوف",
                grams = e.grams.toInt(),
                mealLabel = MEAL_OPTIONS.firstOrNull { it.first == e.meal }?.second ?: e.meal,
                kcal = ((f?.kcal100 ?: 0.0) * e.grams / 100.0).toInt(),
                mealKey = e.meal
            )
        },
        currentWeightKg = weightKg,
        weeklyAdjustmentKcal = Nutrition.weeklyAdjustmentKcal(trend, loggedDays),
        weightTrendKgPerWeek = trend,
        loggedDays = loggedDays
    )
}
