package com.mohammad.sport.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mohammad.sport.ui.AddFoodState

/**
 * FoodEntryAddScreen — بورته من SparkyFitnessMobile/src/screens/FoodEntryAddScreen.tsx
 * (سطر `screen` في docs/swarm/PORT-MAP.tsv).
 *
 * تأكيد الصنف المختار: الكمية بالجرام + الوجبة، وبعدها الحفظ.
 * السعرات المعروضة محسوبة عند التسجيل وبتتخزن كما هي (نفس قاعدة food_entries).
 */
private val Meals = listOf("فطار", "غدا", "عشا", "سناك")

@Composable
fun FoodEntryAddScreen(
    state: AddFoodState,
    onGramsChange: (String) -> Unit,
    onMealSelected: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = state.selected
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("food-entry-add-screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "أضف الصنف",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        if (selected == null) {
            Text(
                text = "اختار صنف من البحث الأول",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("food-entry-empty")
            )
            return@Column
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(text = selected.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${selected.kcal100} سعرة لكل 100 جم",
                    style = MaterialTheme.typography.bodySmall
                )
                selected.sourceLabel?.let {
                    Text(text = it, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        OutlinedTextField(
            value = selected.gramsText,
            onValueChange = onGramsChange,
            modifier = Modifier.fillMaxWidth().testTag("food-grams"),
            singleLine = true,
            label = { Text("الكمية بالجرام") }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Meals.forEach { meal ->
                FilterChip(
                    selected = selected.meal == meal,
                    onClick = { onMealSelected(meal) },
                    label = { Text(meal) },
                    modifier = Modifier.testTag("food-meal-$meal")
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "هيتسجل ${selected.kcalForGrams} سعرة",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.testTag("food-kcal-preview")
        )
        Button(
            onClick = onSave,
            modifier = Modifier.fillMaxWidth().testTag("food-save"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("سجل")
        }
    }
}
