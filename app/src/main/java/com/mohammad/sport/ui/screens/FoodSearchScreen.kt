package com.mohammad.sport.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mohammad.sport.ui.AddFoodState
import com.mohammad.sport.ui.CandidateUi

/**
 * FoodSearchScreen — بورته من SparkyFitnessMobile/src/screens/FoodSearchScreen.tsx
 * (سطر `screen` في docs/swarm/PORT-MAP.tsv).
 *
 * بحث في قاعدة الأكل المحلية واختيار صنف. الشاشة عرض بس: النص والنتايج
 * جايين من [AddFoodState]، والاختيار بيرجع للـViewModel.
 */
@Composable
fun FoodSearchScreen(
    state: AddFoodState,
    onQueryChange: (String) -> Unit,
    onCandidateSelected: (CandidateUi) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("food-search-screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "دوّر على أكل",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().testTag("food-search-input"),
            singleLine = true,
            label = { Text("اسم الأكل أو الباركود") }
        )
        state.datasetError?.let { error ->
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        if (state.candidates.isEmpty()) {
            Text(
                text = if (state.query.isBlank()) "اكتب حاجة تبدأ بيها" else "مفيش نتايج للبحث ده",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("food-search-empty")
            )
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.candidates, key = { it.id }) { candidate ->
                CandidateRow(candidate = candidate, onClick = { onCandidateSelected(candidate) })
            }
        }
    }
}

@Composable
private fun CandidateRow(candidate: CandidateUi, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("food-candidate-${candidate.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = candidate.name, style = MaterialTheme.typography.bodyLarge)
                candidate.sourceLabel?.let { label ->
                    Text(text = label, style = MaterialTheme.typography.bodySmall)
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${candidate.kcal100} / 100 جم",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}
