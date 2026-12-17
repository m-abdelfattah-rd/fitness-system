package com.mohammad.sport.ui

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.MealEntryEntity
import com.mohammad.sport.data.WeightEntryEntity
import com.mohammad.sport.domain.FoodCandidate
import com.mohammad.sport.domain.FoodParser
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

private val MEALS = listOf("BREAKFAST" to "فطار", "LUNCH" to "غدا", "DINNER" to "عشا", "SNACK" to "سناك")

@Composable
fun AppRoot(vm: AppViewModel) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf("today") }
    val p = profile
    if (p == null) {
        OnboardingScreen(vm)
        return
    }
    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == "today",
                    onClick = { tab = "today" },
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    label = { Text("اليوم") }
                )
                NavigationBarItem(
                    selected = tab == "food",
                    onClick = { tab = "food" },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    label = { Text("أكل") }
                )
                NavigationBarItem(
                    selected = tab == "weight",
                    onClick = { tab = "weight" },
                    icon = { Icon(Icons.Default.Favorite, contentDescription = null) },
                    label = { Text("الجسم") }
                )
                NavigationBarItem(
                    selected = tab == "backup",
                    onClick = { tab = "backup" },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text("نسخ") }
                )
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                "today" -> TodayScreen(vm)
                "food" -> AddFoodScreen(vm)
                "weight" -> WeightScreen(vm)
                else -> BackupScreen(vm)
            }
        }
    }
}

@Composable
fun OnboardingScreen(vm: AppViewModel) {
    var sex by remember { mutableStateOf("MALE") }
    var year by remember { mutableStateOf("2003") }
    var height by remember { mutableStateOf("175") }
    var activity by remember { mutableStateOf("LIGHT") }
    var goal by remember { mutableStateOf("CUT") }

    Column(
        Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("منظومتي", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("بياناتك الأساسية مرة واحدة، وبعدها كل حاجة أوتوماتيك.", fontSize = 14.sp)
        ChoiceRow("النوع", listOf("MALE" to "ذكر", "FEMALE" to "أنثى"), sex) { sex = it }
        OutlinedTextField(year, { year = it }, label = { Text("سنة الميلاد") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(height, { height = it }, label = { Text("الطول سم") }, modifier = Modifier.fillMaxWidth())
        ChoiceRow(
            "النشاط",
            listOf("SEDENTARY" to "قليل", "LIGHT" to "خفيف", "MODERATE" to "متوسط", "ACTIVE" to "عالي"),
            activity
        ) { activity = it }
        ChoiceRow("الهدف", listOf("CUT" to "تنشيف", "MAINTAIN" to "ثبات", "BULK" to "تضخيم"), goal) { goal = it }
        Button(
            onClick = {
                vm.saveProfile(
                    sex = sex,
                    birthYear = year.toIntOrNull() ?: 2003,
                    heightCm = height.toDoubleOrNull() ?: 175.0,
                    activity = activity,
                    goal = goal
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("يلا نبدأ") }
    }
}

@Composable
private fun ChoiceRow(label: String, options: List<Pair<String, String>>, selected: String, onPick: (String) -> Unit) {
    Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        options.forEach { (key, text) ->
            FilterChip(selected = selected == key, onClick = { onPick(key) }, label = { Text(text) })
        }
    }
}

@Composable
fun TodayScreen(vm: AppViewModel) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val meals by vm.meals.collectAsStateWithLifecycle()
    val foods by vm.foods.collectAsStateWithLifecycle()
    val weights by vm.weights.collectAsStateWithLifecycle()

    val p = profile ?: return
    val weight = weights.firstOrNull()?.weightKg ?: 80.0
    val (target, macros) = vm.computedTarget(p, weight)
    val byId = foods.associateBy { it.id }
    val consumed = meals.sumOf { e -> (byId[e.foodId]?.kcal100 ?: 0.0) * e.grams / 100.0 }
    val protein = meals.sumOf { e -> (byId[e.foodId]?.protein100 ?: 0.0) * e.grams / 100.0 }
    val carbs = meals.sumOf { e -> (byId[e.foodId]?.carbs100 ?: 0.0) * e.grams / 100.0 }
    val fat = meals.sumOf { e -> (byId[e.foodId]?.fat100 ?: 0.0) * e.grams / 100.0 }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("اليوم", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(LocalDate.now().toString(), fontSize = 12.sp)
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("سعرات", fontSize = 13.sp)
                    Text("${consumed.toInt()} / $target", fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text("فاضل ${(target - consumed).toInt()} سعرة", fontSize = 13.sp)
                    ProgressBar(if (target > 0) (consumed / target).toFloat() else 0f)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MacroCard("بروتين", protein.toInt(), macros.proteinG.toInt(), Modifier.weight(1f))
                MacroCard("كارب", carbs.toInt(), macros.carbsG.toInt(), Modifier.weight(1f))
                MacroCard("دهون", fat.toInt(), macros.fatG.toInt(), Modifier.weight(1f))
            }
        }
        item { HorizontalDivider() }
        if (meals.isEmpty()) {
            item { Text("مفيش أكل مسجل النهاردة. اضغط تبويب أكل.", fontSize = 14.sp) }
        }
        items(meals) { entry ->
            MealRow(entry, byId[entry.foodId], onDelete = { vm.deleteMeal(entry.id) })
        }
        item {
            Spacer(Modifier.height(8.dp))
            Text("الوزن الحالي: $weight كجم", fontSize = 13.sp)
        }
    }
}

@Composable
private fun MacroCard(label: String, value: Int, target: Int, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(10.dp)) {
            Text(label, fontSize = 12.sp)
            Text("$value", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("من $target", fontSize = 11.sp)
        }
    }
}

@Composable
private fun MealRow(entry: MealEntryEntity, food: FoodEntity?, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(food?.nameAr ?: "صنف محذوف", fontWeight = FontWeight.Medium)
                Text("${entry.grams.toInt()} جم · ${entry.meal}", fontSize = 12.sp)
            }
            val kcal = (food?.kcal100 ?: 0.0) * entry.grams / 100.0
            Text("${kcal.toInt()} سعرة", fontSize = 13.sp)
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "حذف")
            }
        }
    }
}

@Composable
private fun ProgressBar(fraction: Float) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(6.dp))
            .background(Color(0xFFE0E0E0))
    ) {
        Box(
            Modifier.fillMaxWidth(clamped).height(10.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF1B6B4A))
        )
    }
}

@Composable
fun AddFoodScreen(vm: AppViewModel) {
    val foods by vm.foods.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<FoodEntity?>(null) }
    var grams by remember { mutableStateOf("") }
    var meal by remember { mutableStateOf("LUNCH") }

    val candidates: List<FoodCandidate> = remember(query, foods) {
        if (query.isBlank()) emptyList() else FoodParser.parse(query, foods, 8)
    }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("إضافة أكل", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it; selected = null },
            label = { Text("اكتب الأكل، مثلا: 200 جرام فراخ") },
            modifier = Modifier.fillMaxWidth()
        )
        if (selected == null) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(candidates) { c ->
                    Card(
                        Modifier.fillMaxWidth().clickable {
                            selected = c.food
                            grams = c.grams.toInt().toString()
                        }
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(c.food.nameAr, fontWeight = FontWeight.Medium)
                                Text("${c.food.kcal100.toInt()} سعرة / 100 جم", fontSize = 12.sp)
                            }
                            Text("${c.grams.toInt()} جم", fontSize = 12.sp)
                        }
                    }
                }
            }
        } else {
            val food = selected!!
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(food.nameAr, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("${food.kcal100.toInt()} سعرة / 100 جم", fontSize = 12.sp)
                    OutlinedTextField(
                        value = grams,
                        onValueChange = { grams = it },
                        label = { Text("الوزن بالجرام") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    ChoiceRow("الوجبة", MEALS, meal) { meal = it }
                    val g = grams.toDoubleOrNull() ?: 0.0
                    Text("هيتسجل ${(food.kcal100 * g / 100.0).toInt()} سعرة", fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            if (g > 0) {
                                vm.addMeal(food, g, meal)
                                selected = null
                                query = ""
                                grams = ""
                            }
                        }) { Text("سجل") }
                        TextButton(onClick = { selected = null }) { Text("رجوع") }
                    }
                }
            }
        }
    }
}

@Composable
fun WeightScreen(vm: AppViewModel) {
    val weights by vm.weights.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    var weight by remember { mutableStateOf("") }
    var fat by remember { mutableStateOf("") }
    var muscle by remember { mutableStateOf("") }
    var water by remember { mutableStateOf("") }
    var bone by remember { mutableStateOf("") }
    var bmr by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            imageUri = uri.toString()
            note = "الصورة اتسجلت. استخراج الأرقام منها تلقائيًا في النسخة القادمة، فاكتب الأرقام هنا وأكّدها."
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("الجسم والوزن", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("الوزن من الميزان، وباقي الأرقام من تقرير Huawei Health. كل رقم بيتأكد قبل الحفظ.", fontSize = 12.sp)
        OutlinedTextField(weight, { weight = it }, label = { Text("الوزن كجم") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(fat, { fat = it }, label = { Text("نسبة الدهون %") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(muscle, { muscle = it }, label = { Text("العضلات %") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(water, { water = it }, label = { Text("المياه %") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(bone, { bone = it }, label = { Text("العظم كجم") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(bmr, { bmr = it }, label = { Text("BMR من التقرير") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { picker.launch("image/*") }) { Text("صورة تقرير هواوي") }
            Button(onClick = {
                val w = weight.toDoubleOrNull()
                if (w != null && w > 20) {
                    vm.saveWeight(
                        WeightEntryEntity(
                            id = UUID.randomUUID().toString(),
                            dateEpochDay = LocalDate.now().toEpochDay(),
                            weightKg = w,
                            bodyFatPct = fat.toDoubleOrNull(),
                            musclePct = muscle.toDoubleOrNull(),
                            waterPct = water.toDoubleOrNull(),
                            boneKg = bone.toDoubleOrNull(),
                            bmrKcal = bmr.toIntOrNull(),
                            source = if (imageUri != null) "HUAWEI_IMAGE" else "MANUAL",
                            reportImageUri = imageUri
                        )
                    )
                    weight = ""; fat = ""; muscle = ""; water = ""; bone = ""; bmr = ""
                    note = "اتسجل بعد التأكيد."
                }
            }) { Text("تأكيد وحفظ") }
        }
        note?.let { Text(it, fontSize = 12.sp) }
        HorizontalDivider()
        Text("آخر القياسات", fontWeight = FontWeight.Medium)
        weights.take(10).forEach { w ->
            Text("${LocalDate.ofEpochDay(w.dateEpochDay)} · ${w.weightKg} كجم · دهون ${w.bodyFatPct ?: "-"}% · ${w.source}", fontSize = 12.sp)
        }
    }
}

@Composable
fun BackupScreen(vm: AppViewModel) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var msg by remember { mutableStateOf("") }

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val json = vm.exportJson()
                runCatching {
                    ctx.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    msg = "اتعمل نسخة احتياطية (${json.length} حرف)."
                }.onFailure { msg = "فشل التصدير: ${it.message}" }
            }
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                    vm.importJson(text)
                    msg = "تم الاستيراد."
                }.onFailure { msg = "فشل الاستيراد: ${it.message}" }
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("النسخ الاحتياطي", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("كل بياناتك على الموبايل بس. صدّر نسخة كل أسبوع واحفظها على اللابتوب أو Drive.", fontSize = 13.sp)
        Button(onClick = { exporter.launch("sport-backup.json") }, modifier = Modifier.fillMaxWidth()) {
            Text("تصدير نسخة")
        }
        Button(onClick = { importer.launch(arrayOf("application/json", "*/*")) }, modifier = Modifier.fillMaxWidth()) {
            Text("استيراد نسخة")
        }
        if (msg.isNotBlank()) Text(msg, fontSize = 13.sp)
    }
}
