package com.mohammad.sport.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mohammad.sport.ui.TodayState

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
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("goals-screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
        Spacer(Modifier.height(4.dp))
        Text(
            text = "الأرقام دي جاية من محرك السعرات: Mifflin-St Jeor + معامل النشاط + الهدف.",
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            text = "الهدف بيعدّل نفسه باقتراح أسبوعي بحواجز ±200 سعرة.",
            style = MaterialTheme.typography.bodySmall
        )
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
