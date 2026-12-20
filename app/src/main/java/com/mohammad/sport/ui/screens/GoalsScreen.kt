package com.mohammad.sport.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mohammad.sport.ui.TodayState
import java.util.Locale
import kotlin.math.abs

/**
 * GoalsScreen — بورته من SparkyFitnessMobile/src/screens/GoalsScreen.tsx
 * (سطر `screen` في docs/swarm/PORT-MAP.tsv).
 *
 * أهداف السعرات والماكروز للنهارده. الأرقام بتيجي جاهزة من [TodayState]
 * (محرك السعرات هو اللي بيحسبها) — الشاشة بتعرضها وبتقول من فين جاية.
 */
@Composable
fun GoalsScreen(
    state: TodayState,
    modifier: Modifier = Modifier
) {
    Column(
        // الشاشة دي مش بتسكرول من قبل، وكانت بتطلع أطول من المساحة المتاحة بعد ما
        // الفوتر بقى سطرين، فآخر سطر بيتقطع عند شريط التنقل. السكرول بيضمن إن كل حاجة
        // توصل، والمسافات الأضيق (8 بدل 12) بتخلي الفوتر كامل يبان من غير سكرول.
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("goals-screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "أهداف اليوم",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(text = state.dateLabel, style = MaterialTheme.typography.bodyMedium)

        GoalCard(
            label = "سعرات",
            value = "${state.targetKcal}",
            unit = "سعرة",
            consumed = "${state.consumedKcal} مسجل",
            testTag = "goals-kcal"
        )
        if (state.burnedKcal > 0) {
            Text(
                text = "حرق التمرين ${state.burnedKcal} سعرة",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("goals-burned")
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GoalCard(
                label = "بروتين",
                value = "${state.targetProteinG}",
                unit = "جم",
                consumed = "${state.proteinG} مسجل",
                testTag = "goals-protein",
                modifier = Modifier.weight(1f)
            )
            GoalCard(
                label = "كارب",
                value = "${state.targetCarbsG}",
                unit = "جم",
                consumed = "${state.carbsG} مسجل",
                testTag = "goals-carbs",
                modifier = Modifier.weight(1f)
            )
            GoalCard(
                label = "دهون",
                value = "${state.targetFatG}",
                unit = "جم",
                consumed = "${state.fatG} مسجل",
                testTag = "goals-fat",
                modifier = Modifier.weight(1f)
            )
        }
        WeeklyCoachCard(state)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "الأرقام دي جاية من محرك السعرات:",
            style = MaterialTheme.typography.bodySmall
        )
        // الصيغة مش جملة عربية: بتترسم في اتجاهها الخاص (LTR) عشان تتقرأ من الشمال
        // لليمين زي ما مكتوبة — العزل لوحده بيسيبها جزيرة جوه فقرة RTL فبتطلع في
        // آخر الشمال و"الهدف." في آخر اليمين، وده مقلوب على قارئ عربي.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                text = "Mifflin-St Jeor + معامل النشاط + الهدف.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth().testTag("goals-source-footnote"),
                textAlign = TextAlign.Start
            )
        }
        Text(
            text = "الهدف بيعدّل نفسه باقتراح أسبوعي بحواجز ±200 سعرة.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

/**
 * كارت اقتراح الأسبوع: بيحوّل [com.mohammad.sport.domain.Nutrition.weeklyAdjustmentKcal]
 * من رقم في المحرك لسطر بيتقري. لو البيانات مش كفاية بيقول كده بصراحة بدل ما يعرض صفر
 * كأنه اقتراح.
 */
@Composable
private fun WeeklyCoachCard(state: TodayState) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("goals-weekly-coach"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "اقتراح الأسبوع",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = weeklyCoachMessage(
                    adjustmentKcal = state.weeklyAdjustmentKcal,
                    trendKgPerWeek = state.weightTrendKgPerWeek,
                    loggedDays = state.loggedDays
                ),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("goals-weekly-coach-text")
            )
        }
    }
}

/** أقل عدد أيام فيها أكل مسجل قبل ما المحرك يقترح حاجة (نفس شرط [com.mohammad.sport.domain.Nutrition.weeklyAdjustmentKcal]). */
internal const val COACH_MIN_LOGGED_DAYS = 10

/**
 * نص اقتراح الأسبوع. الأرقام كلها بغربية عن قصد (سياسة الأرقام في التطبيق)،
 * والميل بيتقري لأقرب عُشر بالكيلوجرام في الأسبوع.
 */
internal fun weeklyCoachMessage(
    adjustmentKcal: Int,
    trendKgPerWeek: Double?,
    loggedDays: Int
): String {
    if (trendKgPerWeek == null || loggedDays < COACH_MIN_LOGGED_DAYS) {
        return "الاقتراح ده محتاج $COACH_MIN_LOGGED_DAYS يوم فيه أكل مسجل وقياس وزن على أسبوعين على الأقل. مسجل عندك $loggedDays يوم لحد دلوقتي."
    }
    if (abs(trendKgPerWeek) < 0.05) {
        return "وزنك ثابت تقريبًا على مدى الأسبوع، فمفيش تعديل مقترح. كمّل على نفس الهدف."
    }
    val trend = String.format(Locale.US, "%.1f", abs(trendKgPerWeek))
    val direction = if (trendKgPerWeek < 0) "نازل" else "طالع"
    return when {
        adjustmentKcal > 0 ->
            "وزنك $direction $trend كجم في الأسبوع، فبنقترح نزود $adjustmentKcal سعرة في اليوم."
        adjustmentKcal < 0 ->
            "وزنك $direction $trend كجم في الأسبوع، فبنقترح نقلل ${-adjustmentKcal} سعرة في اليوم."
        else ->
            "وزنك $direction $trend كجم في الأسبوع، ومحرك التغذية مش مقترح تعديل على الهدف."
    }
}

@Composable
private fun GoalCard(
    label: String,
    value: String,
    unit: String,
    consumed: String,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth().testTag(testTag),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(text = " $unit", style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(text = consumed, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
