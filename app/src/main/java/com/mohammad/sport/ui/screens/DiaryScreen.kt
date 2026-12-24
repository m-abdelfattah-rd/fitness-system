package com.mohammad.sport.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mohammad.sport.ui.ChoiceRow
import com.mohammad.sport.ui.MEAL_OPTIONS
import com.mohammad.sport.ui.MealRowUi
import com.mohammad.sport.ui.TodayState
import com.mohammad.sport.ui.toDoubleOrNullAr

/**
 * DiaryScreen — بورته من SparkyFitnessMobile/src/screens/DiaryScreen.tsx
 * (سطر `screen` في PORT-MAP.tsv).
 *
 * اليوم مقسوم بالوجبة: كل وجبة ليها إجمالي سعرات، وتحتها الأصناف.
 * الترتيب ثابت (فطار، غدا، عشا، سناك) وأي وجبة مش معروفة بتقع في الآخر
 * بدل ما تختفي — عشان ما نضيّعش سطر مسجل.
 *
 * ضغطة على السطر بتفتح محرر جوّه الكارت: الوزن بالجرام + الوجبة، والحفظ
 * بيرجع للـViewModel. المحرر جوّه الشاشة مش AlertDialog: الحوارات في
 * Robolectric بتكسر التشغيل (شوف ملاحظة حوارات الميه في ScreenRendersTest).
 */
private val MealOrder = listOf("فطار", "غدا", "عشا", "سناك")

@Composable
fun DiaryScreen(
    state: TodayState,
    modifier: Modifier = Modifier,
    onEdit: (id: String, grams: Double, meal: String) -> Unit = { _, _, _ -> }
) {
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    val grouped = groupByMeal(state.meals)
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("diary-screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "يوميات الأكل",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(text = state.dateLabel, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "الإجمالي ${state.consumedKcal} من ${state.targetKcal} سعرة",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.testTag("diary-total")
                )
                if (state.burnedKcal > 0) {
                    Text(
                        text = "حرق التمرين ${state.burnedKcal} سعرة",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.testTag("diary-burned")
                    )
                }
            }
        }
        if (grouped.isEmpty()) {
            item {
                Text(
                    text = "مفيش أكل مسجل في اليوم ده",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.testTag("diary-empty")
                )
            }
        }
        items(grouped.keys.toList(), key = { it }) { meal ->
            val rows = grouped[meal].orEmpty()
            MealSection(
                meal = meal,
                rows = rows,
                editingId = editingId,
                onStartEdit = { editingId = it },
                onCancel = { editingId = null },
                onSave = { id, grams, mealKey ->
                    onEdit(id, grams, mealKey)
                    editingId = null
                }
            )
        }
    }
}

@Composable
private fun MealSection(
    meal: String,
    rows: List<MealRowUi>,
    editingId: String?,
    onStartEdit: (String) -> Unit,
    onCancel: () -> Unit,
    onSave: (String, Double, String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("diary-meal-$meal"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = meal,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${rows.sumOf { it.kcal }} سعرة",
                    style = MaterialTheme.typography.labelLarge
                )
            }
            if (rows.isEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "مفيش حاجة مسجلة هنا",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            rows.forEach { row ->
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
                Spacer(Modifier.height(6.dp))
                if (editingId == row.id) {
                    MealRowEditor(row = row, onCancel = onCancel, onSave = onSave)
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { onStartEdit(row.id) }
                            .testTag("diary-row-${row.id}"),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            Column {
                                Text(text = row.name, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = "${row.grams} جم",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Text(
                            text = "${row.kcal}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * محرر سطر واحد. نص الوزن اللي مش مقروء بيوقف الحفظ وبيقول السبب،
 * ومفيش أي رقم افتراضي بيتحفظ بدل اللي المستخدم كتبه.
 */
@Composable
private fun MealRowEditor(
    row: MealRowUi,
    onCancel: () -> Unit,
    onSave: (String, Double, String) -> Unit
) {
    val startMeal = row.mealKey.ifBlank {
        MEAL_OPTIONS.firstOrNull { it.second == row.mealLabel }?.first ?: MEAL_OPTIONS.first().first
    }
    var gramsText by remember(row.id) { mutableStateOf(row.grams.toString()) }
    var mealKey by remember(row.id) { mutableStateOf(startMeal) }
    val grams = gramsText.toDoubleOrNullAr()
    val valid = grams != null && grams > 0.0
    Column(
        modifier = Modifier.fillMaxWidth().testTag("diary-edit-${row.id}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(text = row.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        OutlinedTextField(
            value = gramsText,
            onValueChange = { gramsText = it },
            label = { Text("الوزن بالجرام") },
            isError = !valid,
            modifier = Modifier.fillMaxWidth().testTag("diary-edit-grams-${row.id}")
        )
        if (!valid) {
            Text(
                text = "اكتب وزن بالجرام أكبر من صفر",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("diary-edit-error-${row.id}")
            )
        }
        ChoiceRow("الوجبة", MEAL_OPTIONS, mealKey) { mealKey = it }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { grams?.let { if (it > 0.0) onSave(row.id, it, mealKey) } },
                enabled = valid,
                modifier = Modifier.testTag("diary-edit-save-${row.id}")
            ) {
                Text("احفظ")
            }
            TextButton(
                onClick = onCancel,
                modifier = Modifier.testTag("diary-edit-cancel-${row.id}")
            ) {
                Text("إلغاء")
            }
        }
    }
}

private fun groupByMeal(meals: List<MealRowUi>): Map<String, List<MealRowUi>> {
    val byLabel = meals.groupBy { it.mealLabel }
    val known = MealOrder.filter { byLabel.containsKey(it) }
    val unknown = byLabel.keys.filter { it !in MealOrder }.sorted()
    return (known + unknown).associateWith { byLabel.getValue(it) }
}
