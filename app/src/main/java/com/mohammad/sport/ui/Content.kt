package com.mohammad.sport.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val MEAL_OPTIONS = listOf("BREAKFAST" to "فطار", "LUNCH" to "غدا", "DINNER" to "عشا", "SNACK" to "سناك")

@Composable
fun ChoiceRow(label: String, options: List<Pair<String, String>>, selected: String, onPick: (String) -> Unit) {
    Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        options.forEach { pair ->
            FilterChip(selected = selected == pair.first, onClick = { onPick(pair.first) }, label = { Text(pair.second) })
        }
    }
}

@Composable
fun OnboardingContent(
    state: OnboardingState,
    onSex: (String) -> Unit,
    onYear: (String) -> Unit,
    onHeight: (String) -> Unit,
    onActivity: (String) -> Unit,
    onGoal: (String) -> Unit,
    onStart: () -> Unit,
    errors: OnboardingErrors = OnboardingErrors()
) {
    Column(
        Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("منظومتي", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("بياناتك الأساسية مرة واحدة، وبعدها كل حاجة أوتوماتيك.", fontSize = 14.sp)
        ChoiceRow("النوع", listOf("MALE" to "ذكر", "FEMALE" to "أنثى"), state.sex, onSex)
        OutlinedTextField(
            value = state.birthYear,
            onValueChange = onYear,
            label = { Text("سنة الميلاد") },
            isError = errors.birthYear != null,
            supportingText = { errors.birthYear?.let { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("onboarding-year")
        )
        OutlinedTextField(
            value = state.heightCm,
            onValueChange = onHeight,
            label = { Text("الطول سم") },
            isError = errors.heightCm != null,
            supportingText = { errors.heightCm?.let { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth().testTag("onboarding-height")
        )
        errors.selections?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        ChoiceRow(
            "النشاط",
            listOf("SEDENTARY" to "قليل", "LIGHT" to "خفيف", "MODERATE" to "متوسط", "ACTIVE" to "عالي"),
            state.activity,
            onActivity
        )
        ChoiceRow("الهدف", listOf("CUT" to "تنشيف", "MAINTAIN" to "ثبات", "BULK" to "تضخيم"), state.goal, onGoal)
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth().testTag("onboarding-start")) { Text("يلا نبدأ") }
    }
}

@Composable
fun TodayContent(
    state: TodayState,
    onAddUsual: () -> Unit = {},
    onSaveUsual: (String) -> Unit = {},
    onDelete: (String) -> Unit,
    onRecipes: () -> Unit = {},
    onWater: () -> Unit = {},
    onFasting: () -> Unit = {}
) {
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("اليوم", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(state.dateLabel, fontSize = 12.sp)
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("سعرات", fontSize = 13.sp)
                    Text("اتستهلك " + state.consumedKcal, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text("الهدف " + state.targetKcal + " سعرة · فاضل " + (state.targetKcal - state.consumedKcal), fontSize = 13.sp)
                    if (state.totalIncomplete) {
                        Text("إجمالي اليوم غير مكتمل: فيه وجبة سعراتها غير معروفة", fontSize = 13.sp)
                    }
                    ProgressBar(if (state.targetKcal > 0) state.consumedKcal.toFloat() / state.targetKcal else 0f)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MacroCard("بروتين", state.proteinG, state.targetProteinG, Modifier.weight(1f))
                MacroCard("كارب", state.carbsG, state.targetCarbsG, Modifier.weight(1f))
                MacroCard("دهون", state.fatG, state.targetFatG, Modifier.weight(1f))
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onRecipes, modifier = Modifier.fillMaxWidth().testTag("open-recipes")) {
                Text("وصفاتي وحساب مكوناتها")
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("متابعة يومك", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onWater, modifier = Modifier.weight(1f).testTag("open-water")) {
                            Text("الماء")
                        }
                        OutlinedButton(onClick = onFasting, modifier = Modifier.weight(1f).testTag("open-fasting")) {
                            Text("الصيام")
                        }
                    }
                }
            }
            }
        }
        if (state.showUsualMeal) {
            item {
                var choosing by remember { mutableStateOf(false) }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("أكلي المعتاد", style = MaterialTheme.typography.titleMedium)
                        if (state.usualMealCount > 0) {
                            Button(onClick = onAddUsual, enabled = !state.usualMealBusy,
                                modifier = Modifier.testTag("usual-add")) { Text("أضف أكلي المعتاد") }
                            Text("${state.usualMealCount} أصناف · هتتسجل لوجبة الوقت الحالي", fontSize = 12.sp)
                        } else {
                            Text("اختار وجبة سجلتها النهاردة عشان تضيفها تاني بضغطة.", fontSize = 12.sp)
                        }
                        if (state.usualMealOptions.isNotEmpty()) {
                            TextButton(onClick = { choosing = !choosing }, enabled = !state.usualMealBusy,
                                modifier = Modifier.testTag("usual-choose")) {
                                Text(if (state.usualMealCount > 0) "غيّر الوجبة المعتادة" else "احفظ وجبة معتادة")
                            }
                        }
                        if (choosing) state.usualMealOptions.forEach { (key, label) ->
                            TextButton(onClick = { choosing = false; onSaveUsual(key) }, enabled = !state.usualMealBusy,
                                modifier = Modifier.testTag("usual-save-$key")) { Text("احفظ $label كأكلي المعتاد") }
                        }
                        state.usualMealNote?.let { Text(it, fontSize = 12.sp) }
                    }
                }
            }
        }
        item { HorizontalDivider() }
        if (state.meals.isEmpty()) {
            item { Text("مفيش أكل مسجل النهاردة. اضغط تبويب أكل.", fontSize = 14.sp) }
        }
        items(state.meals) { row ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(row.name, fontWeight = FontWeight.Medium)
                        Text(row.grams.toString() + " جم · " + row.mealLabel, fontSize = 12.sp)
                    }
                    Text(row.kcal?.let { it.toString() + " سعرة" } ?: "سعرات غير معروفة", fontSize = 13.sp)
                    IconButton(onClick = { onDelete(row.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف")
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(8.dp))
            Text("الوزن الحالي: " + state.currentWeightKg + " كجم", fontSize = 13.sp)
        }
    }
}

@Composable
fun MacroCard(label: String, value: Int, target: Int, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(10.dp)) {
            Text(label, fontSize = 12.sp)
            Text(value.toString(), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("من " + target, fontSize = 11.sp)
        }
    }
}

@Composable
fun ProgressBar(fraction: Float) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFFE0E0E0))) {
        Box(Modifier.fillMaxWidth(clamped).height(10.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF1B6B4A)))
    }
}

internal fun foodNumber(value: Double): String = java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()

private fun foodValueLabel(kind: String): String = when (kind) {
    "direct" -> "قيمة مباشرة من المصدر"
    "branded_label" -> "بطاقة المنتج"
    "proxy" -> "مرجع بديل"
    "lab_basis_conversion" -> "تحويل تحليل معملي"
    "label_derived" -> "قيمة مشتقة من بيانات المصدر"
    "recipe_estimate" -> "تقدير لوصفة مرجعية"
    else -> "قيمة مرجعية"
}

@Composable
fun AddFoodContent(
    state: AddFoodState,
    onQuery: (String) -> Unit,
    onPick: (CandidateUi) -> Unit,
    onGrams: (String) -> Unit,
    onMeal: (String) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    var reviewExpanded by remember { mutableStateOf(false) }
    var noteExpanded by remember(state.selected?.name, state.selected?.sourceLabel) { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().imePadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("إضافة أكل", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        state.datasetError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        state.datasetVersion?.let { Text("إصدار قاعدة الأكل: \u2066$it\u2069", fontSize = 11.sp) }
        if (state.needsReview.isNotEmpty() && state.selected == null) {
            TextButton(onClick = { reviewExpanded = !reviewExpanded }) {
                Text(if (reviewExpanded) "إخفاء قائمة المراجعة" else "أصناف قديمة محتاجة تأكيد (${state.needsReview.size})")
            }
            if (reviewExpanded) {
                Column(Modifier.height(100.dp).verticalScroll(rememberScrollState())) {
                    Text("الأصناف دي ما اتبدلتش تلقائيًا في وجباتك.", fontSize = 12.sp)
                    state.needsReview.forEach { Text(it, fontSize = 12.sp) }
                }
            }
        }
        OutlinedTextField(
            value = state.query,
            onValueChange = onQuery,
            label = { Text("اكتب الأكل، مثلا: 200 جرام فراخ") },
            modifier = Modifier.fillMaxWidth().testTag("food-query")
        )
        state.queryError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        val selected = state.selected
        if (selected == null) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(state.candidates) { c ->
                    Card(Modifier.fillMaxWidth().testTag("food-candidate-${c.id}").clickable {
                        focusManager.clearFocus()
                        onPick(c)
                    }) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(c.name, fontWeight = FontWeight.Medium)
                                Text(foodNumber(c.exactKcal100) + " سعرة / 100 جم", fontSize = 12.sp)
                                c.sourceLabel?.let { Text(it, fontSize = 11.sp) }
                            }
                            Text(
                                c.exactGrams?.let { foodNumber(it) + " جم" } ?: "أدخل الوزن بعد الاختيار",
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        } else {
            Card(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(selected.name, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(foodNumber(selected.exactKcal100) + " سعرة / 100 جم", fontSize = 12.sp)
                    selected.valueKind?.let { kind ->
                        AssistChip(
                            onClick = { noteExpanded = !noteExpanded },
                            label = { Text(foodValueLabel(kind)) },
                            modifier = Modifier.testTag("food-value-type")
                        )
                    }
                    selected.sourceLabel?.let { Text("المصدر: $it", fontSize = 11.sp) }
                    if (selected.sourceNote?.contains("FAO", ignoreCase = true) == true || selected.sourceLabel?.contains("FAO", ignoreCase = true) == true) {
                        Text("ترخيص FAO: استخدام غير تجاري", fontSize = 11.sp)
                    }
                    if (noteExpanded) selected.sourceNote?.let {
                        Text(it, fontSize = 11.sp, modifier = Modifier.height(100.dp).verticalScroll(rememberScrollState()).testTag("food-source-note"))
                    }
                    OutlinedTextField(
                        value = selected.gramsText,
                        onValueChange = onGrams,
                        label = { Text("الوزن بالجرام") },
                        isError = state.gramsError != null,
                        supportingText = { state.gramsError?.let { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("food-grams")
                    )
                    ChoiceRow("الوجبة", MEAL_OPTIONS, selected.meal, onMeal)
                    Text(
                        selected.kcalForGrams?.let { "هيتسجل $it سعرة" } ?: "أدخل وزن الطعام لحساب السعرات.",
                        fontSize = 13.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onSave) { Text("سجل") }
                        TextButton(onClick = onBack) { Text("رجوع") }
                    }
                }
            }
        }
    }
}

@Composable
fun WeightContent(
    state: WeightState,
    onWeight: (String) -> Unit,
    onFat: (String) -> Unit,
    onMuscle: (String) -> Unit,
    onWater: (String) -> Unit,
    onBone: (String) -> Unit,
    onBmr: (String) -> Unit,
    onPickImage: () -> Unit,
    onSave: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("الجسم والوزن", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("الوزن من الميزان، وباقي الأرقام من تقرير Huawei Health. كل رقم بيتأكد قبل الحفظ.", fontSize = 12.sp)
        OutlinedTextField(state.weight, onWeight, label = { Text("الوزن كجم") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(state.fat, onFat, label = { Text("نسبة الدهون %") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(state.muscle, onMuscle, label = { Text("العضلات %") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(state.water, onWater, label = { Text("المياه %") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(state.bone, onBone, label = { Text("العظم كجم") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(state.bmr, onBmr, label = { Text("BMR من التقرير") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onPickImage) { Text("صورة تقرير هواوي") }
            Button(onClick = onSave) { Text("تأكيد وحفظ") }
        }
        state.inputError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        state.note?.let { Text(it, fontSize = 12.sp) }
        HorizontalDivider()
        Text("آخر القياسات", fontWeight = FontWeight.Medium)
        state.history.forEach { line -> Text(line, fontSize = 12.sp) }
    }
}

@Composable
fun BackupContent(state: BackupState, onExport: () -> Unit, onImport: () -> Unit, enabled: Boolean = true) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("النسخ الاحتياطي", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("كل بياناتك على الموبايل بس. صدّر نسخة كل أسبوع واحفظها على اللابتوب أو جوجل درايف.", fontSize = 13.sp)
        Button(onClick = onExport, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text("تصدير نسخة") }
        Button(onClick = onImport, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text("استيراد نسخة") }
        if (state.message.isNotBlank()) {
            val color = if (state.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            Text(state.message, fontSize = 13.sp, color = color)
        }
    }
}
