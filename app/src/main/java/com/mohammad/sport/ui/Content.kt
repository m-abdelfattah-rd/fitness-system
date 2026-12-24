package com.mohammad.sport.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import com.mohammad.sport.data.AutoBackup
import com.mohammad.sport.ui.theme.SportProgressBar
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mohammad.sport.domain.ExerciseCalories
import kotlinx.coroutines.launch

val MEAL_OPTIONS = listOf("BREAKFAST" to "فطار", "LUNCH" to "غدا", "DINNER" to "عشا", "SNACK" to "سناك")

@Composable
fun ChoiceRow(label: String, options: List<Pair<String, String>>, selected: String, onPick: (String) -> Unit) {
    Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        options.forEach { pair ->
            FilterChip(selected = selected == pair.first, onClick = { onPick(pair.first) }, label = { Text(pair.second, maxLines = 1) }, modifier = Modifier.weight(1f))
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
    error: String? = null,
    onStart: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("منظومتي", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("بياناتك الأساسية مرة واحدة، وبعدها كل حاجة أوتوماتيك.", style = MaterialTheme.typography.bodyMedium)
        ChoiceRow("النوع", listOf("MALE" to "ذكر", "FEMALE" to "أنثى"), state.sex, onSex)
        OutlinedTextField(state.birthYear, onYear, label = { Text("سنة الميلاد") }, modifier = Modifier.fillMaxWidth().testTag("onboarding-year"))
        OutlinedTextField(state.heightCm, onHeight, label = { Text("الطول سم") }, modifier = Modifier.fillMaxWidth().testTag("onboarding-height"))
        ChoiceRow(
            "النشاط",
            listOf("SEDENTARY" to "قليل", "LIGHT" to "خفيف", "MODERATE" to "متوسط", "ACTIVE" to "عالي"),
            state.activity,
            onActivity
        )
        ChoiceRow("الهدف", listOf("CUT" to "تنشيف", "MAINTAIN" to "ثبات", "BULK" to "تضخيم"), state.goal, onGoal)
        if (error != null) {
            Card(Modifier.fillMaxWidth()) {
                Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp).testTag("onboarding-error"))
            }
        }
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) { Text("يلا نبدأ") }
    }
}

@Composable
fun TodayContent(
    state: TodayState,
    onAddUsual: () -> Unit = {},
    onSaveUsual: (String) -> Unit = {},
    onDelete: (String) -> Unit,
    onRecipes: () -> Unit = {},
    onProgress: () -> Unit = {},
    onWater: () -> Unit = {},
    onFasting: () -> Unit = {}
) {
    // الحذف ما بيحصلش بضغطة: تأكيد الأول، وبعده السطر بيختفي وSnackbar
    // فيها تراجع. الحذف الفعلي بيتنفذ بس لما الرسالة تخلص من غير تراجع،
    // أو لو الشاشة اتقفلت والرسالة لسه شغالة — فالتراجع ما بيحتاجش استرجاع.
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var confirmDelete by remember { mutableStateOf<MealRowUi?>(null) }
    var hiddenDeleteId by remember { mutableStateOf<String?>(null) }
    val pendingDeleteId by rememberUpdatedState(hiddenDeleteId)
    DisposableEffect(Unit) {
        onDispose { pendingDeleteId?.let(onDelete) }
    }
    Box(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("اليوم", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(state.dateLabel, style = MaterialTheme.typography.bodySmall)
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("سعرات", style = MaterialTheme.typography.bodyMedium)
                    Text("اتستهلك " + state.consumedKcal, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "الهدف " + state.targetKcal + " سعرة · فاضل " +
                            ExerciseCalories.netRemainingKcal(state.targetKcal, state.consumedKcal, state.burnedKcal),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (state.burnedKcal > 0) {
                        Text(
                            "حرق التمرين +" + state.burnedKcal + " سعرة",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.testTag("today-burned")
                        )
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
                        OutlinedButton(onClick = onRecipes, modifier = Modifier.weight(1f).testTag("open-recipes")) {
                            Text("وصفاتي")
                        }
                    }
                    OutlinedButton(
                        onClick = onProgress,
                        modifier = Modifier.fillMaxWidth().testTag("open-progress")
                    ) { Text("النوم والتقدم") }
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
                            Text("${state.usualMealCount} أصناف · هتتسجل لوجبة الوقت الحالي", style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text("اختار وجبة سجلتها النهاردة عشان تضيفها تاني بضغطة.", style = MaterialTheme.typography.bodySmall)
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
                        state.usualMealNote?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }
        item { HorizontalDivider() }
        if (state.meals.none { it.id != hiddenDeleteId }) {
            item { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { Text("مفيش أكل مسجل النهاردة. اضغط تبويب أكل.", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium); Text("أول وجبة هتظهر هنا بسعراتها والماكروز بتاعتها.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } } }
        }
        items(state.meals.filter { it.id != hiddenDeleteId }, key = { it.id }) { row ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(row.name, fontWeight = FontWeight.Medium)
                        Text(row.grams.toString() + " جم · " + row.mealLabel, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(row.kcal.toString() + " سعرة", style = MaterialTheme.typography.bodyMedium)
                    IconButton(
                        onClick = { confirmDelete = row },
                        modifier = Modifier.testTag("meal-delete-" + row.id)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف")
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(8.dp))
            Text("الوزن الحالي: " + state.currentWeightKg + " كجم", style = MaterialTheme.typography.bodyMedium)
        }
    }
    SnackbarHost(
        snackbarHostState,
        modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp).testTag("delete-snackbar")
    )
    confirmDelete?.let { row ->
        // كارت تأكيد جوّه الشاشة مش AlertDialog: الحوارات بتكسر Robolectric
        // (ملاحظة DiaryScreen/ScreenRendersTest)، والتأكيد لازم يفضل قابل للاختبار.
        Card(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .padding(16.dp).testTag("delete-confirm-dialog")
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تحذف " + row.name + "؟", style = MaterialTheme.typography.titleMedium)
                Text("هيتشال من يومك، وتقدر تتراجع من الرسالة اللي هتظهر بعد الحذف.")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            confirmDelete = null
                            // حذف سابق لسه معلّق: يتنفذ دلوقتي قبل ما الجديد ياخد مكانه.
                            hiddenDeleteId?.let(onDelete)
                            hiddenDeleteId = row.id
                            scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = "اتحذف " + row.name,
                                    actionLabel = "تراجع",
                                    duration = SnackbarDuration.Long
                                )
                                if (hiddenDeleteId == row.id) {
                                    hiddenDeleteId = null
                                    if (result != SnackbarResult.ActionPerformed) onDelete(row.id)
                                }
                            }
                        },
                        modifier = Modifier.testTag("delete-confirm")
                    ) { Text("حذف") }
                    TextButton(
                        onClick = { confirmDelete = null },
                        modifier = Modifier.testTag("delete-cancel")
                    ) { Text("إلغاء") }
                }
            }
        }
    }
    }
}

@Composable
fun MacroCard(label: String, value: Int, target: Int, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(value.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("من " + target, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun ProgressBar(fraction: Float) {
    SportProgressBar(fraction = fraction, color = MaterialTheme.colorScheme.primary)
}

internal fun foodNumber(value: Double): String = java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()

/**
 * الاسم اللي بيتعرض في البحث. الإعداد بيغيّر المعروض بس، مش البحث نفسه:
 * لو الأسماء العربية مقفولة والصنف مالوش اسم إنجليزي، بنرجع للعربي بدل ما نعرض فراغ.
 */
internal fun foodDisplayName(food: com.mohammad.sport.data.FoodEntity, showArabicNames: Boolean): String =
    if (showArabicNames) food.nameAr else food.nameEn?.takeIf { it.isNotBlank() } ?: food.nameAr

private fun foodValueLabel(kind: String): String = when (kind) {
    "direct" -> "قيمة مباشرة من المصدر"
    "branded_label" -> "بطاقة المنتج"
    "proxy" -> "مرجع بديل"
    "lab_basis_conversion" -> "تحويل تحليل معملي"
    "label_derived" -> "قيمة مشتقة من بيانات المصدر"
    "recipe_estimate" -> "تقدير لوصفة مرجعية"
    else -> "قيمة مرجعية"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddFoodContent(
    state: AddFoodState,
    onQuery: (String) -> Unit,
    onPick: (CandidateUi) -> Unit,
    onGrams: (String) -> Unit,
    onMeal: (String) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    onSaveValues: (FoodNutritionInput) -> Unit = {},
    onCreateManual: (ManualFoodInput) -> Unit = {},
    onOpenBulkEdit: () -> Unit = {}
) {
    val focusManager = LocalFocusManager.current
    var reviewExpanded by remember { mutableStateOf(false) }
    var creatingManual by remember { mutableStateOf(false) }
    var noteExpanded by remember(state.selected?.name, state.selected?.sourceLabel) { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().imePadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                "إضافة أكل",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onOpenBulkEdit, modifier = Modifier.testTag("bulk-edit-open")) {
                Text("تعديل جماعي")
            }
        }
        state.datasetError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        state.datasetVersion?.let { Text("إصدار قاعدة الأكل: \u2066$it\u2069", style = MaterialTheme.typography.labelSmall) }
        if (state.needsReview.isNotEmpty() && state.selected == null) {
            TextButton(onClick = { reviewExpanded = !reviewExpanded }) {
                Text(if (reviewExpanded) "إخفاء قائمة المراجعة" else "أصناف قديمة محتاجة تأكيد (${state.needsReview.size})")
            }
            if (reviewExpanded) {
                Column(Modifier.height(100.dp).verticalScroll(rememberScrollState())) {
                    Text("الأصناف دي ما اتبدلتش تلقائيًا في وجباتك.", style = MaterialTheme.typography.bodySmall)
                    state.needsReview.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
        OutlinedTextField(
            value = state.query,
            onValueChange = onQuery,
            label = { Text("اكتب الأكل، مثلا: 200 جرام فراخ") },
            modifier = Modifier.fillMaxWidth().testTag("food-query")
        )
        val selected = state.selected
        if (selected == null && !creatingManual) {
            OutlinedButton(
                onClick = { creatingManual = true },
                modifier = Modifier.fillMaxWidth().testTag("food-new-manual")
            ) { Text("صنف جديد") }
        }
        if (selected == null && creatingManual) {
            ManualFoodForm(
                initialName = state.query,
                onCancel = { creatingManual = false },
                onSave = { input ->
                    creatingManual = false
                    onCreateManual(input)
                }
            )
        }
        if (selected == null && state.query.isBlank() && state.recent.isNotEmpty() && !creatingManual) {
            Text("أكلته قريب", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().testTag("food-recent")
            ) {
                state.recent.forEach { r ->
                    AssistChip(
                        onClick = { focusManager.clearFocus(); onPick(r) },
                        label = { Text(r.name + " · " + foodNumber(r.exactGrams ?: 0.0) + " جم") },
                        modifier = Modifier.testTag("food-recent-${r.id}")
                    )
                }
            }
        }
        if (selected == null) {
            LazyColumn(
                modifier = Modifier.testTag("food-search-surface"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (state.candidates.isEmpty()) {
                    item {
                        Text(
                            text = if (state.query.isBlank()) "اكتب حاجة تبدأ بيها" else "مفيش نتايج للبحث ده",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.fillMaxWidth().padding(16.dp).testTag("food-search-empty")
                        )
                    }
                }
                items(state.candidates) { c ->
                    Card(Modifier.fillMaxWidth().testTag("food-candidate-${c.id}").clickable {
                        focusManager.clearFocus()
                        onPick(c)
                    }) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(c.name, fontWeight = FontWeight.Medium)
                                Text(foodNumber(c.exactKcal100) + " سعرة لكل 100 جم", style = MaterialTheme.typography.bodySmall)
                                c.sourceLabel?.let { label ->
                                    // الاستشهاد مش دايمًا لاتيني: FoodEntity.sourceLabel ممكن يكون
                                    // "قاعدة الأكل الأولى" أو "وصفة محفوظة". فالاتجاه بيتاخد من حروف
                                    // النص نفسه (عربي → RTL، غير كده → LTR)، والعزل بيتحط في الحالتين
                                    // عشان النص يفضل ران واحد، وكل واحد بيتحاذى على بداية سطره.
                                    val arabicLabel = label.any { it in '\u0600'..'\u06FF' }
                                    val direction = if (arabicLabel) LayoutDirection.Rtl else LayoutDirection.Ltr
                                    val isolated = if (arabicLabel) "\u2067$label\u2069" else "\u2066$label\u2069"
                                    CompositionLocalProvider(LocalLayoutDirection provides direction) {
                                        Text(
                                            text = isolated,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.fillMaxWidth()
                                                .testTag("food-candidate-source-${c.id}"),
                                            textAlign = TextAlign.Start
                                        )
                                    }
                                }
                            }
                            Text(c.exactGrams?.let { foodNumber(it) + " جم" } ?: "الوزن غير محدد", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        } else {
            Card(Modifier.fillMaxWidth().weight(1f, fill = false).testTag("food-confirm-surface")) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(selected.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(foodNumber(selected.exactKcal100) + " سعرة لكل 100 جم", style = MaterialTheme.typography.bodySmall)
                    selected.valueKind?.let { kind ->
                        AssistChip(
                            onClick = { noteExpanded = !noteExpanded },
                            label = { Text(foodValueLabel(kind)) },
                            modifier = Modifier.testTag("food-value-type")
                        )
                    }
                    selected.sourceLabel?.let { Text("المصدر: \u2066$it\u2069", style = MaterialTheme.typography.labelSmall) }
                    if (selected.sourceNote?.contains("FAO", ignoreCase = true) == true || selected.sourceLabel?.contains("FAO", ignoreCase = true) == true) {
                        Text("ترخيص \u2066FAO\u2069: استخدام غير تجاري", style = MaterialTheme.typography.labelSmall)
                    }
                    if (noteExpanded) selected.sourceNote?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, modifier = Modifier.height(100.dp).verticalScroll(rememberScrollState()).testTag("food-source-note"))
                    }
                    var editingValues by remember(selected.name) { mutableStateOf(false) }
                    TextButton(
                        onClick = { editingValues = !editingValues },
                        modifier = Modifier.testTag("food-edit-values")
                    ) {
                        Text(if (editingValues) "إلغاء التعديل" else "عدّل القيم")
                    }
                    if (editingValues) {
                        FoodValuesEditor(
                            selected = selected,
                            onCancel = { editingValues = false },
                            onSave = { values ->
                                onSaveValues(values)
                                editingValues = false
                            }
                        )
                    }
                    var copying by remember(selected.name) { mutableStateOf(false) }
                    TextButton(
                        onClick = { copying = !copying },
                        modifier = Modifier.testTag("food-copy")
                    ) {
                        Text(if (copying) "إلغاء النسخ" else "انسخ الصنف")
                    }
                    if (copying) {
                        ManualFoodForm(
                            title = "انسخ الصنف",
                            initialName = selected.name,
                            initialKcal = foodNumber(selected.exactKcal100),
                            initialProtein = foodNumber(selected.protein100),
                            initialCarbs = foodNumber(selected.carbs100),
                            initialFat = foodNumber(selected.fat100),
                            initialPortionGrams = selected.defaultPortionGrams?.let { foodNumber(it) } ?: "",
                            initialPortionLabel = selected.portionLabel ?: "",
                            // The confirm card already scrolls; a nested
                            // verticalScroll here gets infinite height and crashes.
                            scrollable = false,
                            onCancel = { copying = false },
                            onSave = { input ->
                                copying = false
                                onCreateManual(input)
                            }
                        )
                    }
                    OutlinedTextField(
                        value = selected.gramsText,
                        onValueChange = onGrams,
                        label = { Text("الوزن بالجرام") },
                        modifier = Modifier.fillMaxWidth().testTag("food-grams")
                    )
                    ChoiceRow("الوجبة", MEAL_OPTIONS, selected.meal, onMeal)
                    Text("هيتسجل " + selected.kcalForGrams + " سعرة", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onSave) { Text("سجل") }
                        TextButton(onClick = onBack) { Text("رجوع") }
                    }
                }
            }
        }
    }
}

/**
 * تصحيح قيم صنف: أربع خانات لكل 100 جم، بتفتح على القيم الحالية.
 * الحفظ مقفول طول ما فيه رقم مش مقروء، والسبب بيتكتب تحت الخانة.
 */
@Composable
private fun FoodValuesEditor(
    selected: SelectedFoodUi,
    onCancel: () -> Unit,
    onSave: (FoodNutritionInput) -> Unit
) {
    var kcal by remember(selected.name) { mutableStateOf(foodNumber(selected.exactKcal100)) }
    var protein by remember(selected.name) { mutableStateOf(foodNumber(selected.protein100)) }
    var carbs by remember(selected.name) { mutableStateOf(foodNumber(selected.carbs100)) }
    var fat by remember(selected.name) { mutableStateOf(foodNumber(selected.fat100)) }
    val validation = validateFoodNutrition(kcal, protein, carbs, fat)
    Column(
        modifier = Modifier.fillMaxWidth().testTag("food-values-editor"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("القيم لكل 100 جم", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
        OutlinedTextField(
            value = kcal,
            onValueChange = { kcal = it },
            label = { Text("سعرات") },
            modifier = Modifier.fillMaxWidth().testTag("food-values-kcal")
        )
        OutlinedTextField(
            value = protein,
            onValueChange = { protein = it },
            label = { Text("بروتين (جم)") },
            modifier = Modifier.fillMaxWidth().testTag("food-values-protein")
        )
        OutlinedTextField(
            value = carbs,
            onValueChange = { carbs = it },
            label = { Text("كارب (جم)") },
            modifier = Modifier.fillMaxWidth().testTag("food-values-carbs")
        )
        OutlinedTextField(
            value = fat,
            onValueChange = { fat = it },
            label = { Text("دهون (جم)") },
            modifier = Modifier.fillMaxWidth().testTag("food-values-fat")
        )
        if (validation is FoodNutritionValidation.Invalid) {
            Text(
                text = validation.message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("food-values-error")
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { (validation as? FoodNutritionValidation.Valid)?.let { onSave(it.values) } },
                enabled = validation is FoodNutritionValidation.Valid,
                modifier = Modifier.testTag("food-values-save")
            ) {
                Text("احفظ التصحيح")
            }
            TextButton(onClick = onCancel) { Text("إلغاء") }
        }
    }
}

/**
 * فورم الإدخال اليدوي (#204): اسم وقيم لكل 100 جم وحصة اختيارية، والحفظ مقفول
 * وسبب الرفض مكتوب. النسخ (#207) بيفتحه متعبّي من الصنف الأصلي والاسم قابل
 * للتعديل؛ الحفظ بينشئ صف MANUAL جديد ومش بيلمس الأصل.
 */
@Composable
private fun ManualFoodForm(
    title: String = "صنف جديد",
    initialName: String,
    initialKcal: String = "",
    initialProtein: String = "",
    initialCarbs: String = "",
    initialFat: String = "",
    initialPortionGrams: String = "",
    initialPortionLabel: String = "",
    scrollable: Boolean = true,
    onCancel: () -> Unit,
    onSave: (ManualFoodInput) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var kcal by remember { mutableStateOf(initialKcal) }
    var protein by remember { mutableStateOf(initialProtein) }
    var carbs by remember { mutableStateOf(initialCarbs) }
    var fat by remember { mutableStateOf(initialFat) }
    var portionGrams by remember { mutableStateOf(initialPortionGrams) }
    var portionLabel by remember { mutableStateOf(initialPortionLabel) }
    val validation = validateManualFood(name, kcal, protein, carbs, fat, portionGrams, portionLabel)
    Column(
        modifier = Modifier.fillMaxWidth()
            .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .testTag("manual-food-form"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(name, { name = it }, label = { Text("اسم الصنف") },
            modifier = Modifier.fillMaxWidth().testTag("manual-food-name"))
        Text("القيم لكل 100 جم", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
        OutlinedTextField(kcal, { kcal = it }, label = { Text("سعرات") },
            modifier = Modifier.fillMaxWidth().testTag("manual-food-kcal"))
        OutlinedTextField(protein, { protein = it }, label = { Text("بروتين (جم)") },
            modifier = Modifier.fillMaxWidth().testTag("manual-food-protein"))
        OutlinedTextField(carbs, { carbs = it }, label = { Text("كارب (جم)") },
            modifier = Modifier.fillMaxWidth().testTag("manual-food-carbs"))
        OutlinedTextField(fat, { fat = it }, label = { Text("دهون (جم)") },
            modifier = Modifier.fillMaxWidth().testTag("manual-food-fat"))
        OutlinedTextField(portionGrams, { portionGrams = it }, label = { Text("وزن الحصة بالجرام (اختياري)") },
            modifier = Modifier.fillMaxWidth().testTag("manual-food-portion-grams"))
        OutlinedTextField(portionLabel, { portionLabel = it }, label = { Text("اسم الحصة (اختياري)") },
            modifier = Modifier.fillMaxWidth().testTag("manual-food-portion-label"))
        if (validation is ManualFoodValidation.Invalid) {
            Text(validation.message, color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("manual-food-error"))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { (validation as? ManualFoodValidation.Valid)?.let { onSave(it.input) } },
                enabled = validation is ManualFoodValidation.Valid,
                modifier = Modifier.testTag("manual-food-save")
            ) { Text("احفظ الصنف") }
            TextButton(onClick = onCancel) { Text("إلغاء") }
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
    onSave: () -> Unit,
    onOpenDevices: () -> Unit = {},
    onTakePhoto: () -> Unit = {}
) {
    Column(
        Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("الجسم والوزن", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("الوزن من الميزان، وباقي الأرقام من تقرير \u2066Huawei Health\u2069. كل رقم بيتأكد قبل الحفظ.", style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(state.weight, onWeight, label = { Text("الوزن كجم") }, modifier = Modifier.fillMaxWidth().testTag("weight-kg"))
        OutlinedTextField(state.fat, onFat, label = { Text("نسبة الدهون (٪)") }, modifier = Modifier.fillMaxWidth().testTag("weight-fat"))
        OutlinedTextField(state.muscle, onMuscle, label = { Text("العضلات (٪)") }, modifier = Modifier.fillMaxWidth().testTag("weight-muscle"))
        OutlinedTextField(state.water, onWater, label = { Text("المياه (٪)") }, modifier = Modifier.fillMaxWidth().testTag("weight-water"))
        OutlinedTextField(state.bone, onBone, label = { Text("العظم كجم") }, modifier = Modifier.fillMaxWidth().testTag("weight-bone"))
        OutlinedTextField(state.bmr, onBmr, label = { Text("\u2066BMR\u2069 من التقرير") }, modifier = Modifier.fillMaxWidth().testTag("weight-bmr"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onPickImage, modifier = Modifier.testTag("weight-pick-report")) { Text("صورة تقرير هواوي") }
            OutlinedButton(onClick = onTakePhoto, modifier = Modifier.testTag("weight-take-report")) { Text("تصوير التقرير") }
            Button(onClick = onSave) { Text("تأكيد وحفظ") }
            Button(onClick = onOpenDevices, modifier = Modifier.testTag("open-ble-devices")) { Text("الميزان والساعة") }
        }
        state.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        HorizontalDivider()
        Text("آخر القياسات", fontWeight = FontWeight.Medium)
        state.history.forEach { line -> Text(line, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
fun BackupContent(
    state: BackupState,
    onExport: () -> Unit,
    onImport: () -> Unit,
    enabled: Boolean = true,
    onHuaweiImport: () -> Unit = {},
    lastAutoBackupAt: Long? = null,
    onPickWeeklyFolder: (() -> Unit)? = null,
    weeklyFolderPicked: Boolean = false
) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("النسخ الاحتياطي", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("كل بياناتك على الموبايل بس. صدّر نسخة كل أسبوع واحفظها على اللابتوب أو جوجل درايف.", style = MaterialTheme.typography.bodyMedium)
        Button(onClick = onExport, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text("تصدير نسخة") }
        Button(onClick = onImport, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text("استيراد نسخة") }
        OutlinedButton(onClick = onHuaweiImport, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
            Text("استيراد \u2066Huawei Health\u2069")
        }
        if (onPickWeeklyFolder != null) {
            OutlinedButton(onClick = onPickWeeklyFolder, enabled = enabled, modifier = Modifier.fillMaxWidth().testTag("backup-weekly-folder")) {
                Text(if (weeklyFolderPicked) "مجلد النسخة الأسبوعية مختار — غيّره" else "اختار مجلد للنسخة الأسبوعية بره التطبيق")
            }
        }
        Text(
            text = AutoBackup.describeLastRun(lastAutoBackupAt),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.testTag("backup-last-auto")
        )
        if (state.message.isNotBlank()) {
            val color = if (state.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            Text(state.message, style = MaterialTheme.typography.bodyMedium, color = color)
        }
    }
}
