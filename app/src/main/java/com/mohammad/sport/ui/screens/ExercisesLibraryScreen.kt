package com.mohammad.sport.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * ExercisesLibraryScreen — بورته من SparkyFitnessMobile/src/screens/ExercisesLibraryScreen.tsx
 * (سطر `screen` في docs/swarm/PORT-MAP.tsv).
 *
 * مكتبة التمارين: فلتر بالمجموعة العضلية، وكل صف بيفتح التمرين.
 * الشاشة مابتقراش الكتالوج بنفسها — بتاخد [ExerciseListItem] جاهزة،
 * عشان تفضل قابلة للتيست ومن غير ربط مباشر بملفات الفيديوهات.
 */
data class ExerciseListItem(
    val id: String,
    val nameAr: String,
    val muscleGroup: String,
    val equipment: String? = null
)

@Composable
fun ExercisesLibraryScreen(
    items: List<ExerciseListItem>,
    selectedGroup: String?,
    onGroupSelected: (String?) -> Unit,
    onExerciseClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val groups = items.map { it.muscleGroup }.distinct().sorted()
    val visible = if (selectedGroup == null) items else items.filter { it.muscleGroup == selectedGroup }
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("exercises-library-screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "مكتبة التمارين",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = selectedGroup == null,
                onClick = { onGroupSelected(null) },
                label = { Text("الكل") },
                modifier = Modifier.testTag("exercise-group-all")
            )
            groups.forEach { group ->
                FilterChip(
                    selected = selectedGroup == group,
                    onClick = { onGroupSelected(group) },
                    label = { Text(group) },
                    modifier = Modifier.testTag("exercise-group-$group")
                )
            }
        }
        if (visible.isEmpty()) {
            Text(
                text = "مفيش تمارين في المجموعة دي",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("exercises-empty")
            )
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(visible, key = { it.id }) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onExerciseClick(item.id) }
                        .testTag("exercise-row-${item.id}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(text = item.nameAr, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = listOfNotNull(item.muscleGroup, item.equipment).joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}
