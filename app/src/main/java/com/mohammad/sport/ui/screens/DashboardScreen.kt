package com.mohammad.sport.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mohammad.sport.ui.TodayState
import kotlin.math.max
import kotlin.math.min

/**
 * DashboardScreen — بورته من SparkyFitnessMobile/src/screens/DashboardScreen.tsx
 * (سطر `screen` في docs/swarm/PORT-MAP.tsv).
 *
 * حلقة سعرات + حلقات ماكروز + كروت اليوم. الشاشة بتاخد [TodayState] جاهزة
 * ومابتحسبش حاجة بنفسها، عشان تفضل قابلة للتيست من غير ViewModel.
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
            .padding(16.dp)
            .testTag("dashboard-screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "لوحة اليوم",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(text = state.dateLabel, style = MaterialTheme.typography.bodyMedium)

        CalorieRing(
            consumed = state.consumedKcal,
            target = state.targetKcal,
            burned = state.burnedKcal
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MacroCard(
                label = "بروتين",
                valueG = state.proteinG,
                targetG = state.targetProteinG,
                color = MaterialTheme.colorScheme.primary,
                testTag = "dashboard-macro-protein",
                modifier = Modifier.weight(1f)
            )
            MacroCard(
                label = "كارب",
                valueG = state.carbsG,
                targetG = state.targetCarbsG,
                color = MaterialTheme.colorScheme.tertiary,
                testTag = "dashboard-macro-carbs",
                modifier = Modifier.weight(1f)
            )
            MacroCard(
                label = "دهون",
                valueG = state.fatG,
                targetG = state.targetFatG,
                color = MaterialTheme.colorScheme.secondary,
                testTag = "dashboard-macro-fat",
                modifier = Modifier.weight(1f)
            )
        }

        DayCard(title = "الوزن الحالي") {
            Text(
                text = "${formatOneDecimal(state.currentWeightKg)} كجم",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.testTag("dashboard-weight")
            )
        }

        DayCard(title = "أكل النهارده") {
            Text(
                text = "${state.meals.size} صنف مسجل",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("dashboard-meal-count")
            )
            Spacer(Modifier.height(4.dp))
            state.meals.take(3).forEach { meal ->
                Text(
                    text = "${meal.mealLabel}: ${meal.name} — ${meal.kcal} سعرة",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (state.meals.isEmpty()) {
                Text(
                    text = "مفيش أكل مسجل لسه",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionPill(text = "أضف أكل", onClick = onAddFood, modifier = Modifier.weight(1f))
            ActionPill(text = "اليوميات", onClick = onOpenDiary, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun CalorieRing(consumed: Int, target: Int, burned: Int = 0) {
    val fraction = if (target <= 0) 0f else min(1f, consumed.toFloat() / target.toFloat())
    val remaining = max(0, target - consumed + burned)
    val track = MaterialTheme.colorScheme.surfaceVariant
    val accent = MaterialTheme.colorScheme.primary
    val pct = (fraction * 100).toInt()
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()
        .semantics { contentDescription = "سعرات اليوم: $consumed من $target سعرة، $pct٪ من الهدف، فاضل $remaining" }) {
        Canvas(modifier = Modifier.size(180.dp).testTag("dashboard-calorie-ring")) {
            val stroke = 18.dp.toPx()
            drawArc(
                color = track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke)
            )
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = 360f * fraction,
                useCenter = false,
                style = Stroke(width = stroke)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$consumed",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("dashboard-kcal-consumed")
            )
            Text(text = "من $target سعرة", style = MaterialTheme.typography.bodySmall)
            Text(text = "فاضل $remaining", style = MaterialTheme.typography.bodySmall)
            if (burned > 0) {
                Text(
                    text = "+$burned حرق",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("dashboard-burned")
                )
            }
        }
    }
}

@Composable
private fun MacroCard(
    label: String,
    valueG: Int,
    targetG: Int,
    color: Color,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val fraction = if (targetG <= 0) 0f else min(1f, valueG.toFloat() / targetG.toFloat())
    Card(
        modifier = modifier.testTag(testTag)
            .semantics { contentDescription = "$label: $valueG جم من الهدف $targetG جم، ${(fraction * 100).toInt()}٪" },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelLarge)
            // Bidi (#93 item 1): value and goal on separate lines, so no lone separator can
            // collapse them into one LTR run that an RTL reader meets goal-first.
            Text(
                text = "$valueG جم",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("$testTag-value")
            )
            Text(
                text = "من الهدف $targetG جم",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("$testTag-target")
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(color)
                )
            }
        }
    }
}

@Composable
private fun DayCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            content()
        }
    }
}

@Composable
private fun ActionPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

private fun formatOneDecimal(value: Double): String {
    val rounded = Math.round(value * 10.0) / 10.0
    return if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString() else rounded.toString()
}
