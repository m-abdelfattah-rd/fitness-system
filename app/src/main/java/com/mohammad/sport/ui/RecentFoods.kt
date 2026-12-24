package com.mohammad.sport.ui

import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.MealEntryEntity

/**
 * «أكلته قريب»: أحدث أصناف اتسجلت، من غير تكرار، بآخر جرامات اتسجلت بيها.
 * مفيش حقل مفضلة في FoodEntity، فالقسم ده أخيرة بس — المفضلة محتاجة
 * تغيير schema وقرار منفصل.
 * وجبات الوصفات (sourceType = RECIPE) ووجبات صنفها اتحذف بتتخطى، لأن
 * الضغطة لازم تفتح صنفًا حقيقيًا قابلًا للحفظ من جديد.
 */
fun recentFoods(
    meals: List<MealEntryEntity>,
    foods: List<FoodEntity>,
    showArabicNames: Boolean = true,
    limit: Int = 8
): List<CandidateUi> {
    if (limit <= 0) return emptyList()
    val byId = foods.associateBy { it.id }
    val seen = HashSet<String>()
    val out = ArrayList<CandidateUi>(limit)
    for (meal in meals.sortedByDescending { it.loggedAt }) {
        if (meal.sourceType == "RECIPE") continue
        val food = byId[meal.foodId] ?: continue
        if (!seen.add(food.id)) continue
        out += CandidateUi(
            id = food.id,
            name = foodDisplayName(food, showArabicNames),
            kcal100 = food.kcal100.toInt(),
            grams = meal.grams.toInt(),
            sourceLabel = food.sourceLabel,
            exactKcal100 = food.kcal100,
            exactGrams = meal.grams
        )
        if (out.size == limit) break
    }
    return out
}
