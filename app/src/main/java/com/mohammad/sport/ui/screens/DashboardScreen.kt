package com.mohammad.sport.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mohammad.sport.ui.TodayState
import com.mohammad.sport.ui.theme.SparkyColor
import com.mohammad.sport.ui.theme.SportCard
import com.mohammad.sport.ui.theme.SportCardTitle
import com.mohammad.sport.ui.theme.SportMacroTile
import com.mohammad.sport.ui.theme.SportPrimaryButton
import com.mohammad.sport.ui.theme.SportRing
import com.mohammad.sport.ui.theme.SportSpacing
import com.mohammad.sport.ui.theme.SportTokens
import kotlin.math.max
import kotlin.math.min

/**
 * DashboardScreen — بورته من SparkyFitnessMobile/src/screens/DashboardScreen.tsx
 * وبطاقاتها من src/components/{CalorieRingCard,MacroCard}.tsx.
 *
 * الحلقة 160dp بسماكة 12 (CalorieRingCard.tsx:63–69)، وقيمتها الكبيرة هي الفاضل
 * (CalorieRingCard.tsx:71–85)، والمتناول والهدف إحصائيات جانبية (SideStat، سطور 16–23).
 * الماكروز 3 خلايا مضغوطة جوه كارت واحد (MacroCard.tsx:90–175 مع compact).
 * الشاشة بتاخد [TodayState] جاهزة ومابتحسبش حاجة بنفسها.
 */
@Composable
fun DashboardScreen(
    state: TodayState,
    onAddFood: () -> Unit = {},
    onOpenDiary: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(SportSpacing.lg)
            .testTag("dashboard-screen"),
        verticalArrangement = Arrangement.spacedBy(SportSpacing.md)
    ) {
        Text(
            text = "لوحة اليوم",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = state.dateLabel,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        SportCard(modifier = Modifier.fillMaxWidth()) {
            CalorieRing(consumed = state.consumedKcal, target = state.targetKcal)
        }

        SportCard(modifier = Modifier.fillMaxWidth(), contentPadding = SportSpacing.md) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SportSpacing.md)
            ) {
                SportMacroTile(
                    label = "بروتين",
                    consumed = state.proteinG,
                    goal = state.targetProteinG,
                    color = SportTokens.colors.macroProtein,
                    unit = "جم",
                    modifier = Modifier.weight(1f).testTag("dashboard-macro-protein")
                )
                SportMacroTile(
                    label = "كارب",
                    consumed = state.carbsG,
                    goal = state.targetCarbsG,
                    color = SportTokens.colors.macroCarb,
                    unit = "جم",
                    modifier = Modifier.weight(1f).testTag("dashboard-macro-carbs")
                )
                SportMacroTile(
                    label = "دهون",
                    consumed = state.fatG,
                    goal = state.targetFatG,
                    color = SportTokens.colors.macroFat,
                    unit = "جم",
                    modifier = Modifier.weight(1f).testTag("dashboard-macro-fat")
                )
            }
        }

        DayCard(title = "الوزن الحالي") {
            Text(
                text = "${formatOneDecimal(state.currentWeightKg)} كجم",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("dashboard-weight")
            )
        }

        DayCard(title = "أكل النهارده") {
            Text(
                text = "${state.meals.size} صنف مسجل",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("dashboard-meal-count")
            )
            Spacer(Modifier.height(SportSpacing.xs))
            state.meals.take(3).forEach { meal ->
                Text(
                    text = "${meal.mealLabel}: ${meal.name} — ${meal.kcal} سعرة",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (state.meals.isEmpty()) {
                Text(
                    text = "مفيش أكل مسجل لسه",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(SportSpacing.sm)) {
            SportPrimaryButton(text = "أضف أكل", onClick = onAddFood, modifier = Modifier.weight(1f))
            SportPrimaryButton(text = "اليوميات", onClick = onOpenDiary, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun CalorieRing(consumed: Int, target: Int) {
    val fraction = if (target <= 0) 0f else min(1f, consumed.toFloat() / target.toFloat())
    val remaining = max(0, target - consumed)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        SideStat(label = "متناول", value = consumed, modifier = Modifier.testTag("dashboard-kcal-consumed"))
        SportRing(
            progress = fraction,
            modifier = Modifier.testTag("dashboard-calorie-ring")
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$remaining",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "سعرة فاضلة",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "من $target سعرة",
                    style = MaterialTheme.typography.bodySmall,
                    color = SparkyColor.TextMuted
                )
            }
        }
        SideStat(label = "الهدف", value = target)
    }
}

/** إحصائية جانبية على جنب الحلقة — CalorieRingCard.tsx:16–23 (20 bold + 12 ثانوي). */
@Composable
private fun SideStat(label: String, value: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "$value",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DayCard(title: String, content: @Composable () -> Unit) {
    SportCard(modifier = Modifier.fillMaxWidth()) {
        SportCardTitle(text = title)
        Spacer(Modifier.height(6.dp))
        content()
    }
}

private fun formatOneDecimal(value: Double): String {
    val rounded = Math.round(value * 10.0) / 10.0
    return if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString() else rounded.toString()
}
