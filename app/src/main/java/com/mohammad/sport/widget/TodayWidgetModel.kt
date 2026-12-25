package com.mohammad.sport.widget

import com.mohammad.sport.ui.TodayState

/**
 * اللي الويدجت بيعرضه: السعرات المتبقية وعدد الوجبات، بالنص النهائي زي ما بيتكتب على
 * الشاشة الرئيسية. النموذج ده pure عشان يتختبر من غير مضيف ويدجت ولا جهاز.
 */
data class TodayWidgetModel(
    val hasData: Boolean,
    val title: String,
    val remainingLine: String,
    val mealsLine: String,
    val remainingKcal: Int,
    val mealsLogged: Int
) {
    companion object {
        const val TITLE = "النهاردة"
        const val NO_DATA_LINE = "افتح التطبيق وسجّل وزنك عشان يظهر العدّ"

        fun from(state: TodayState): TodayWidgetModel {
            val remaining = state.targetKcal - state.consumedKcal
            return TodayWidgetModel(
                hasData = true,
                title = TITLE,
                remainingLine = remainingLine(remaining),
                mealsLine = mealsLine(state.meals.size),
                remainingKcal = remaining,
                mealsLogged = state.meals.size
            )
        }

        /** مفيش بروفايل أو مفيش وزن مسجّل: بنقول للمستخدم يعمل إيه بدل ما نعرض أصفار كأنها بيانات. */
        fun noData(): TodayWidgetModel = TodayWidgetModel(
            hasData = false,
            title = TITLE,
            remainingLine = NO_DATA_LINE,
            mealsLine = "",
            remainingKcal = 0,
            mealsLogged = 0
        )

        private fun remainingLine(remaining: Int): String = when {
            remaining > 0 -> "فاضل $remaining سعرة"
            remaining < 0 -> "تجاوزت ${-remaining} سعرة"
            else -> "وصلت للهدف بالظبط"
        }

        private fun mealsLine(count: Int): String = when (count) {
            0 -> "مفيش وجبات مسجلة النهاردة"
            1 -> "وجبة واحدة"
            2 -> "وجبتين"
            in 3..10 -> "$count وجبات"
            else -> "$count وجبة"
        }
    }
}
