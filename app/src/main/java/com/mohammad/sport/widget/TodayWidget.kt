package com.mohammad.sport.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextDirection
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.mohammad.sport.data.repo.AppRepository
import com.mohammad.sport.ui.buildTodayState
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/**
 * كارت اليوم على الشاشة الرئيسية: السعرات المتبقية وعدد الوجبات، من نفس الحساب اللي
 * الشاشة بتستخدمه ([buildTodayState])، وأوفلاين بالكامل: كل الأرقام من قاعدة البيانات المحلية.
 */
class TodayWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val model = try {
            readTodayWidgetModel(context)
        } catch (e: Exception) {
            // الويدجت مش مكان رسالة خطأ؛ من غير بيانات بنقوله يفتح التطبيق.
            TodayWidgetModel.noData()
        }
        provideContent { TodayWidgetContent(model) }
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}

/** يقرا النهاردة من الريبو ويحوّلها لنموذج الويدجت. مفيش بروفايل أو وزن ⇒ [TodayWidgetModel.noData]. */
suspend fun readTodayWidgetModel(context: Context): TodayWidgetModel {
    val repository = AppRepository(context.applicationContext)
    val profile = repository.profile.first() ?: return TodayWidgetModel.noData()
    val weights = repository.weights.first()
    val weightKg = weights.firstOrNull()?.weightKg ?: return TodayWidgetModel.noData()
    val today = LocalDate.now()
    val day = today.toEpochDay()
    val state = buildTodayState(
        profile = profile,
        weightKg = weightKg,
        weights = weights,
        meals = repository.mealsForDay(day).first(),
        foods = repository.foods.first(),
        dayEpochDay = day,
        burnedKcal = repository.burnedToday(today).first().totalKcal.toInt(),
        loggedDays = repository.loggedDays().first()
    )
    return TodayWidgetModel.from(state)
}

@Composable
private fun TodayWidgetContent(model: TodayWidgetModel) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(Color(0xFF1C1B1F))
            .cornerRadius(20.dp)
            .padding(14.dp)
    ) {
        Text(
            text = model.title,
            style = TextStyle(
                color = ColorProvider(Color(0xFFB0AEB8)),
                fontSize = 13.sp,
                textDirection = TextDirection.Rtl,
                textAlign = TextAlign.Right
            )
        )
        Text(
            text = model.remainingLine,
            style = TextStyle(
                color = ColorProvider(Color(0xFFE6E1E5)),
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                textDirection = TextDirection.Rtl,
                textAlign = TextAlign.Right
            )
        )
        if (model.mealsLine.isNotEmpty()) {
            Text(
                text = model.mealsLine,
                style = TextStyle(
                    color = ColorProvider(Color(0xFF9BE7A8)),
                    fontSize = 13.sp,
                    textDirection = TextDirection.Rtl,
                    textAlign = TextAlign.Right
                )
            )
        }
    }
}
