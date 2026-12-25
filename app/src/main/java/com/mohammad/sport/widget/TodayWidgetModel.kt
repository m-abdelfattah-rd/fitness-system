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
        /** (لسه مش مبني) */
        fun from(state: TodayState): TodayWidgetModel = TodayWidgetModel(
            hasData = false,
            title = "",
            remainingLine = "",
            mealsLine = "",
            remainingKcal = 0,
            mealsLogged = 0
        )

        /** (لسه مش مبني) */
        fun noData(): TodayWidgetModel = TodayWidgetModel(
            hasData = false,
            title = "",
            remainingLine = "",
            mealsLine = "",
            remainingKcal = 0,
            mealsLogged = 0
        )
    }
}
