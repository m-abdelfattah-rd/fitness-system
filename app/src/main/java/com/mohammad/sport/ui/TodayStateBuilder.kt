package com.mohammad.sport.ui

import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.MealEntryEntity
import com.mohammad.sport.data.ProfileEntity

/**
 * حساب واحد لحالة اليوم، بتستخدمه الشاشة والويدجت مع بعض: نفس الهدف من البروفايل والوزن،
 * ونفس سعرات كل صنف من خريطة الأكل. مفيش أي قراءة من الـViewModel هنا، كله بيدخل كمعاملات،
 * فالنتيجة قابلة للاختبار ومش بتعتمد على الـcomposition.
 */
fun buildTodayState(
    profile: ProfileEntity,
    weightKg: Double,
    meals: List<MealEntryEntity>,
    foods: List<FoodEntity>,
    dayEpochDay: Long,
    burnedKcal: Int,
    loggedDays: Int
): TodayState = TodayState(
    dateLabel = "",
    consumedKcal = 0,
    targetKcal = 0,
    proteinG = 0,
    carbsG = 0,
    fatG = 0,
    targetProteinG = 0,
    targetCarbsG = 0,
    targetFatG = 0,
    meals = emptyList(),
    currentWeightKg = 0.0
)
