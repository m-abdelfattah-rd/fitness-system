package com.mohammad.sport.ui

import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.repo.BulkFoodNutritionEdit
import com.mohammad.sport.data.repo.BulkFoodNutritionResult

/**
 * تعديل جماعي لقيم كذا صنف في شاشة واحدة (#208) — مش إضافة لوجبة.
 * خطوتين: قائمة بحث/فلتر بالاسم مع تحديد متعدد، وبعدين صف لكل صنف مختار
 * فيه 4 خانات (سعرات/بروتين/كارب/دهون لكل 100 جم) متعبّية بقيمه الحالية.
 * حفظ واحد عبر مسار التصحيح الموجود؛ أي صف غلط يمنع الحفظ كله وسببه
 * مكتوب تحت الصف بالاسم. أرقام غربية وتسميات عربية.
 */
@Composable
fun BulkFoodEditContent(
    foods: List<FoodEntity>,
    showArabicNames: Boolean = true,
    onSave: (List<BulkFoodNutritionEdit>, (BulkFoodNutritionResult) -> Unit) -> Unit,
    onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var editing by remember { mutableStateOf(false) }
    var rows by remember { mutableStateOf<Map<String, BulkFoodRowText>>(emptyMap()) }
    var saveErrors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var saving by remember { mutableStateOf(false) }

    val selectedFoods = remember(foods, selectedIds) { foods.filter { it.id in selectedIds } }

    Column(
        Modifier.fillMaxSize().imePadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("تعديل جماعي", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (!editing) {
            Text(
                "اختار الأصناف اللي عايز تعدّل قيمها، وبعدين عدّلها كلها في شاشة واحدة.",
                style = MaterialTheme.typography.bodyMedium
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("ابحث بالاسم") },
                modifier = Modifier.fillMaxWidth().testTag("bulk-search")
            )
            val filtered = remember(query, foods) {
                val q = query.trim()
                if (q.isBlank()) foods else foods.filter {
                    it.nameAr.contains(q, ignoreCase = true) ||
                        (it.nameEn?.contains(q, ignoreCase = true) == true)
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f).testTag("bulk-pick-list"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        Text(
                            "مفيش أصناف بالاسم ده",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.fillMaxWidth().padding(16.dp).testTag("bulk-pick-empty")
                        )
                    }
                }
                items(filtered, key = { it.id }) { food ->
                    val picked = food.id in selectedIds
                    Card(
                        Modifier.fillMaxWidth().testTag("bulk-pick-${food.id}").clickable(role = Role.Button) {
                            selectedIds = if (picked) selectedIds - food.id else selectedIds + food.id
                        }
                    ) {
                        Row(
                            Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = picked,
                                onCheckedChange = { checked ->
                                    selectedIds =
                                        if (checked) selectedIds + food.id else selectedIds - food.id
                                }
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    foodDisplayName(food, showArabicNames),
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    foodNumber(food.kcal100) + " سعرة لكل 100 جم · \u2066" +
                                        food.sourceLabel + "\u2069",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
            Text(
                "المختار: " + selectedIds.size,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("bulk-selected-count")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        // الصفوف بتتعبّى بالقيم الحالية، واللي اتكتب قبل كده يفضل.
                        rows = selectedFoods.associate { food ->
                            food.id to (rows[food.id] ?: BulkFoodRowText(
                                id = food.id,
                                name = foodDisplayName(food, showArabicNames),
                                kcal = foodNumber(food.kcal100),
                                protein = foodNumber(food.protein100),
                                carbs = foodNumber(food.carbs100),
                                fat = foodNumber(food.fat100)
                            ))
                        }
                        saveErrors = emptyMap()
                        editing = true
                    },
                    enabled = selectedIds.isNotEmpty(),
                    modifier = Modifier.testTag("bulk-to-edit")
                ) { Text("عدّل المختار") }
                TextButton(onClick = onClose, modifier = Modifier.testTag("bulk-close")) {
                    Text("رجوع")
                }
            }
        } else {
            Text(
                "القيم لكل 100 جم. الحفظ واحد لكل الصفوف.",
                style = MaterialTheme.typography.bodyMedium
            )
            val rowList = selectedFoods.mapNotNull { rows[it.id] }
            val rowErrors = readBulkFoodRows(rowList).second
            LazyColumn(
                modifier = Modifier.weight(1f).testTag("bulk-edit-list"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(rowList, key = { it.id }) { row ->
                    fun update(changed: BulkFoodRowText) {
                        rows = rows + (row.id to changed)
                        saveErrors = saveErrors - row.id
                    }
                    Card(Modifier.fillMaxWidth().testTag("bulk-row-${row.id}")) {
                        Column(
                            Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(row.name, fontWeight = FontWeight.Medium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = row.kcal,
                                    onValueChange = { update(row.copy(kcal = it)) },
                                    label = { Text("سعرات") },
                                    modifier = Modifier.weight(1f).testTag("bulk-kcal-${row.id}")
                                )
                                OutlinedTextField(
                                    value = row.protein,
                                    onValueChange = { update(row.copy(protein = it)) },
                                    label = { Text("بروتين (جم)") },
                                    modifier = Modifier.weight(1f).testTag("bulk-protein-${row.id}")
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = row.carbs,
                                    onValueChange = { update(row.copy(carbs = it)) },
                                    label = { Text("كارب (جم)") },
                                    modifier = Modifier.weight(1f).testTag("bulk-carbs-${row.id}")
                                )
                                OutlinedTextField(
                                    value = row.fat,
                                    onValueChange = { update(row.copy(fat = it)) },
                                    label = { Text("دهون (جم)") },
                                    modifier = Modifier.weight(1f).testTag("bulk-fat-${row.id}")
                                )
                            }
                            val error = rowErrors[row.id] ?: saveErrors[row.id]
                            if (error != null) {
                                Text(
                                    text = error,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.testTag("bulk-error-${row.id}")
                                )
                            }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val (edits, errors) = readBulkFoodRows(rowList)
                        // صف غلط واحد يمنع الحفظ كله؛ السبب ظاهر تحت الصف بالاسم.
                        if (errors.isEmpty() && !saving) {
                            saving = true
                            onSave(edits) { result ->
                                saving = false
                                if (result.errors.isEmpty()) onClose() else saveErrors = result.errors
                            }
                        }
                    },
                    enabled = !saving,
                    modifier = Modifier.testTag("bulk-save")
                ) { Text("احفظ الكل") }
                TextButton(
                    onClick = { editing = false },
                    modifier = Modifier.testTag("bulk-back")
                ) { Text("رجوع للتحديد") }
            }
        }
    }
}
