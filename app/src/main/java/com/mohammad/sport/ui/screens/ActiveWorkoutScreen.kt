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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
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

/**
 * ActiveWorkoutScreen — بورته من SparkyFitnessMobile/src/screens/ActiveWorkoutScreen.tsx
 * (سطر `screen` في docs/swarm/PORT-MAP.tsv).
 *
 * تمرين شغال: التمرين الحالي + السِتات المسجلة + زر إضافة سِت وإنهاء.
 * كل السِتات بتيجي جاهزة من الـViewModel، والشاشة مابتحسبش أوزان ولا تكرارات.
 */
data class WorkoutSetRow(
    val index: Int,
    val reps: Int,
    val weightKg: Double,
    val isWarmup: Boolean = false
)

@Composable
fun ActiveWorkoutScreen(
    exerciseName: String,
    sets: List<WorkoutSetRow>,
    onAddSet: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("active-workout-screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "التمرين الحالي",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = exerciseName,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.testTag("active-workout-name")
        )
        Text(
            text = "${sets.size} سِت مسجل",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.testTag("active-workout-set-count")
        )
        if (sets.isEmpty()) {
            Text(
                text = "لسه مفيش سِت. اضغط أضف سِت.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("active-workout-empty")
            )
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(sets, key = { it.index }) { set ->
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("active-set-${set.index}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "سِت ${set.index}", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            // Bidi: "×" is neutral, so reps and weight collapse into one LTR run and
                            // the row reads weight-first in RTL. Named units keep them apart, so the run
                            // order in an RTL paragraph is reps, عدّة،, weight, كجم.
                            text = "${set.reps} عدّة، ${formatWeight(set.weightKg)} كجم",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("active-set-${set.index}-line")
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onAddSet,
                modifier = Modifier.weight(1f).testTag("active-workout-add-set"),
                shape = RoundedCornerShape(12.dp)
            ) { Text("أضف سِت") }
            Button(
                onClick = onFinish,
                modifier = Modifier.weight(1f).testTag("active-workout-finish"),
                shape = RoundedCornerShape(12.dp)
            ) { Text("خلص التمرين") }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
    }
}

private fun formatWeight(value: Double): String {
    val rounded = Math.round(value * 10.0) / 10.0
    return if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString() else rounded.toString()
}
