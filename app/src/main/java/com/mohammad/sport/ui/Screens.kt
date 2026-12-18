package com.mohammad.sport.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.MealTimes
import com.mohammad.sport.data.WeightEntryEntity
import com.mohammad.sport.domain.FoodParser
import com.mohammad.sport.domain.parseLocalizedDecimal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

@Composable
fun ProfileGate(
    state: ProfileLoadState,
    onboarding: @Composable () -> Unit,
    home: @Composable () -> Unit
) {
    when (state) {
        ProfileLoadState.Loading -> Box(Modifier.fillMaxSize())
        is ProfileLoadState.Loaded -> {
            if (state.profile == null) onboarding() else home()
        }
    }
}

@Composable
fun AppRoot(vm: AppViewModel) {
    val profileLoad by vm.profileLoad.collectAsStateWithLifecycle()
    ProfileGate(
        state = profileLoad,
        onboarding = { OnboardingScreen(vm) },
        home = { AppHome(vm) }
    )
}

@Composable
private fun AppHome(vm: AppViewModel) {
    var tab by rememberSaveable { mutableStateOf("today") }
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
                    selected = tab == "exercises",
                    onClick = { tab = "exercises" },
                    modifier = Modifier.testTag("exercise-tab"),
                    icon = { Icon(Icons.Default.PlayArrow, contentDescription = null) },
                    label = { Text("تمارين") }
                )
                NavigationBarItem(
                    selected = tab == "progress",
                    onClick = { tab = "progress" },
                    icon = { Icon(Icons.Default.DateRange, contentDescription = null) },
                    label = { Text("متابعة") }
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
                "today" -> TodayScreen(
                    vm,
                    onRecipes = { tab = "recipes" },
                    onWater = { tab = "water" },
                    onFasting = { tab = "fasting" }
                )
                "food" -> AddFoodScreen(vm)
                "weight" -> WeightScreen(vm)
                "exercises" -> ExerciseLibraryScreen { tab = "gym" }
                "gym" -> GymWorkoutScreen(vm) { tab = "exercises" }
                "recipes" -> RecipesScreen(vm) { tab = "today" }
                "water" -> WaterTrackerScreen(vm) { tab = "today" }
                "fasting" -> FastingScreen(vm) { tab = "today" }
                "progress" -> ProgressScreen(vm)
                else -> BackupScreen(vm)
            }
        }
    }
}


private val OnboardingDraftSaver = listSaver<OnboardingState, String>(
    save = { listOf(it.sex, it.birthYear, it.heightCm, it.activity, it.goal) },
    restore = { OnboardingState(it[0], it[1], it[2], it[3], it[4]) }
)

@Composable
fun OnboardingScreen(vm: AppViewModel) {
    OnboardingForm { profile ->
        vm.saveProfile(
            sex = profile.sex,
            birthYear = profile.birthYear,
            heightCm = profile.heightCm,
            activity = profile.activity,
            goal = profile.goal
        )
    }
}

@Composable
fun OnboardingForm(onStart: (OnboardingProfile) -> Unit) {
    var state by rememberSaveable(stateSaver = OnboardingDraftSaver) { mutableStateOf(OnboardingState()) }
    var errors by remember { mutableStateOf(OnboardingErrors()) }
    OnboardingContent(
        state = state,
        onSex = { state = state.copy(sex = it); errors = errors.copy(selections = null) },
        onYear = { state = state.copy(birthYear = it); errors = errors.copy(birthYear = null) },
        onHeight = { state = state.copy(heightCm = it); errors = errors.copy(heightCm = null) },
        onActivity = { state = state.copy(activity = it); errors = errors.copy(selections = null) },
        onGoal = { state = state.copy(goal = it); errors = errors.copy(selections = null) },
        onStart = {
            val result = validateOnboardingInput(state)
            errors = result.errors
            result.profile?.let(onStart)
        },
        errors = errors
    )
}

@Composable
fun TodayScreen(
    vm: AppViewModel,
    onRecipes: () -> Unit = {},
    onWater: () -> Unit = {},
    onFasting: () -> Unit = {}
) {
    val profileLoad by vm.profileLoad.collectAsStateWithLifecycle()
    val meals by vm.meals.collectAsStateWithLifecycle()
    val foods by vm.foods.collectAsStateWithLifecycle()
    val weights by vm.weights.collectAsStateWithLifecycle()
    val day by vm.todayEpochDay.collectAsStateWithLifecycle()
    val usualCount by vm.usualMealCount.collectAsStateWithLifecycle()
    val usualBusy by vm.usualMealBusy.collectAsStateWithLifecycle()
    val usualNote by vm.usualMealNote.collectAsStateWithLifecycle()

    val p = (profileLoad as? ProfileLoadState.Loaded)?.profile ?: return
    val weight = weights.firstOrNull()?.weightKg ?: run { Text("سجّل وزنك الأول عشان نحسب هدفك بدقة"); return }
    val targetAndMacros = try {
        vm.computedTarget(p, weight)
    } catch (e: IllegalArgumentException) {
        Text("بيانات الملف أو الوزن غير صالحة. راجع الإدخال أو استعد نسخة صحيحة.")
        return
    }
    val target = targetAndMacros.first
    val macros = targetAndMacros.second
    val byId = foods.associateBy { it.id }

    var consumed = 0.0
    var protein = 0.0
    var carbs = 0.0
    var fat = 0.0
    var totalIncomplete = false
    for (e in meals) {
        if (e.sourceType == "RECIPE") {
            // Unknown kcal is excluded from totals and flagged, never counted as 0.
            if (e.kcal == null) totalIncomplete = true else consumed += e.kcal
            e.proteinG?.let { protein += it }
            e.carbsG?.let { carbs += it }
            e.fatG?.let { fat += it }
            continue
        }
        val f = byId[e.nutritionFoodId ?: e.foodId] ?: continue
        val factor = e.grams / 100.0
        consumed += f.kcal100 * factor
        protein += f.protein100 * factor
        carbs += f.carbs100 * factor
        fat += f.fat100 * factor
    }

    val state = TodayState(
        dateLabel = LocalDate.ofEpochDay(day).toString(),
        consumedKcal = consumed.toInt(),
        targetKcal = target,
        proteinG = protein.toInt(),
        carbsG = carbs.toInt(),
        fatG = fat.toInt(),
        targetProteinG = macros.proteinG.toInt(),
        targetCarbsG = macros.carbsG.toInt(),
        targetFatG = macros.fatG.toInt(),
        meals = meals.map { e ->
            val f = byId[e.nutritionFoodId ?: e.foodId]
            MealRowUi(
                id = e.id,
                name = if (e.sourceType == "RECIPE") {
                    f?.nameAr ?: "وصفة"
                } else {
                    f?.nameAr ?: "صنف محذوف"
                },
                grams = e.grams.toInt(),
                mealLabel = MEAL_OPTIONS.firstOrNull { it.first == e.meal }?.second ?: e.meal,
                kcal = if (e.sourceType == "RECIPE") {
                    e.kcal?.toInt()
                } else {
                    ((f?.kcal100 ?: 0.0) * e.grams / 100.0).toInt()
                }
            )
        },
        currentWeightKg = weight,
        showUsualMeal = true,
        usualMealCount = usualCount,
        usualMealBusy = usualBusy,
        usualMealNote = usualNote,
        usualMealOptions = MEAL_OPTIONS.filter { (key, _) -> meals.any { it.meal == key && it.dateEpochDay == day } },
        totalIncomplete = totalIncomplete
    )
    TodayContent(
        state,
        onAddUsual = vm::addUsualMeal,
        onSaveUsual = { vm.rememberUsualMeal(day, it) },
        onDelete = vm::deleteMeal,
        onRecipes = onRecipes,
        onWater = onWater,
        onFasting = onFasting
    )
}

@Composable
fun AddFoodScreen(vm: AppViewModel) {
    val foods by vm.foods.collectAsStateWithLifecycle()
    val dataset by vm.foodDataset.collectAsStateWithLifecycle()
    val error by vm.foodDatasetError.collectAsStateWithLifecycle()
    val foodNames = remember(foods) { foods.associate { it.id to it.nameAr } }
    AddFoodForm(
        foods = foods,
        onSaveFood = vm::addMeal,
        datasetVersion = dataset?.version,
        needsReview = dataset?.needsReviewIds.orEmpty().map { foodNames[it] ?: it },
        datasetError = error
    )
}

@Composable
fun AddFoodForm(
    foods: List<FoodEntity>,
    datasetVersion: String? = null,
    needsReview: List<String> = emptyList(),
    datasetError: String? = null,
    suggestedMeal: () -> String = { MealTimes.suggest() },
    onSaveFood: (FoodEntity, Double, String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedFoodId by rememberSaveable { mutableStateOf<String?>(null) }
    var grams by rememberSaveable { mutableStateOf("") }
    var meal by rememberSaveable { mutableStateOf(suggestedMeal()) }
    var mealPickedManually by rememberSaveable { mutableStateOf(false) }
    var gramsError by rememberSaveable { mutableStateOf<String?>(null) }

    val candidates = remember(query, foods) {
        if (query.isBlank()) emptyList() else FoodParser.parse(query, foods, 8)
    }
    val queryError = if (FoodParser.hasInvalidQuantity(query)) {
        "الكمية غير واضحة. استخدم الفاصلة للألوف والنقطة أو ٫ للعشري، أو احذف الرقم وأدخله بعد اختيار الطعام."
    } else {
        null
    }

    val sel = foods.firstOrNull { it.id == selectedFoodId }
    val parsedGrams = parseLocalizedDecimal(grams)?.takeIf { it > 0.0 }
    val state = AddFoodState(
        query = query,
        candidates = candidates.map {
            CandidateUi(it.food.id, it.food.nameAr, it.food.kcal100.toInt(), it.grams?.toInt(),
                it.food.sourceLabel, it.food.kcal100, it.grams)
        },
        selected = if (sel == null) null else SelectedFoodUi(
            name = sel.nameAr,
            kcal100 = sel.kcal100.toInt(),
            gramsText = grams,
            meal = meal,
            kcalForGrams = parsedGrams?.let { (sel.kcal100 * it / 100.0).toInt() },
            valueKind = sel.kind,
            sourceLabel = sel.sourceLabel,
            sourceNote = sel.sourceNote,
            exactKcal100 = sel.kcal100
        ),
        datasetVersion = datasetVersion,
        needsReview = needsReview,
        datasetError = datasetError,
        gramsError = gramsError,
        queryError = queryError
    )

    AddFoodContent(
        state = state,
        onQuery = { query = it; selectedFoodId = null },
        onPick = { c ->
            selectedFoodId = c.id
            grams = c.exactGrams?.let(::foodNumber).orEmpty()
            gramsError = null
            if (!mealPickedManually) meal = suggestedMeal()
        },
        onGrams = { grams = it; gramsError = null },
        onMeal = { meal = it; mealPickedManually = true },
        onSave = {
            val f = sel
            val g = parseLocalizedDecimal(grams)
            if (f != null && (g == null || g <= 0.0)) {
                gramsError = "اكتب وزنًا صحيحًا أكبر من صفر."
            } else if (f != null && g != null) {
                onSaveFood(f, g, meal)
                selectedFoodId = null
                query = ""
                grams = ""
                gramsError = null
                mealPickedManually = false
                meal = suggestedMeal()
            }
        },
        onBack = { selectedFoodId = null }
    )
}

@Composable
fun WeightScreen(vm: AppViewModel) {
    val weights by vm.weights.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var weight by rememberSaveable { mutableStateOf("") }
    var fat by rememberSaveable { mutableStateOf("") }
    var muscle by rememberSaveable { mutableStateOf("") }
    var water by rememberSaveable { mutableStateOf("") }
    var bone by rememberSaveable { mutableStateOf("") }
    var bmr by rememberSaveable { mutableStateOf("") }
    var imageUri by rememberSaveable { mutableStateOf<String?>(null) }
    var note by rememberSaveable { mutableStateOf<String?>(null) }
    var inputError by rememberSaveable { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            imageUri = uri.toString()
            note = "الصورة اتسجلت. استخراج الأرقام تلقائيًا في النسخة القادمة، اكتب الأرقام وأكّدها."
        }
    }

    val state = WeightState(
        weight = weight,
        fat = fat,
        muscle = muscle,
        water = water,
        bone = bone,
        bmr = bmr,
        note = note,
        inputError = inputError,
        history = weights.take(10).map { w ->
            LocalDate.ofEpochDay(w.dateEpochDay).toString() + " · " + w.weightKg + " كجم · دهون " +
                (w.bodyFatPct ?: "-") + "% · " + w.source
        }
    )

    WeightContent(
        state = state,
        onWeight = { weight = it; inputError = null },
        onFat = { fat = it; inputError = null },
        onMuscle = { muscle = it; inputError = null },
        onWater = { water = it; inputError = null },
        onBone = { bone = it; inputError = null },
        onBmr = { bmr = it; inputError = null },
        onPickImage = { picker.launch("image/*") },
        onSave = {
            val validation = validateWeightInput(weight, fat, muscle, water, bone, bmr)
            if (!saving && validation is WeightInputValidation.Invalid) {
                inputError = validation.message
            } else if (!saving && validation is WeightInputValidation.Valid) {
                inputError = null
                val values = validation.values
                val attachedImage = imageUri
                val entry = WeightEntryEntity(
                    id = UUID.randomUUID().toString(),
                    dateEpochDay = LocalDate.now().toEpochDay(),
                    weightKg = values.weightKg,
                    bodyFatPct = values.bodyFatPct,
                    musclePct = values.musclePct,
                    waterPct = values.waterPct,
                    boneKg = values.boneKg,
                    bmrKcal = values.bmrKcal,
                    source = if (attachedImage != null) "HUAWEI_IMAGE" else "MANUAL",
                    reportImageUri = attachedImage
                )
                saving = true
                scope.launch {
                    try {
                        vm.saveWeight(entry)
                        weight = ""
                        fat = ""
                        muscle = ""
                        water = ""
                        bone = ""
                        bmr = ""
                        imageUri = null
                        inputError = null
                        note = "اتسجل بعد التأكيد."
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        note = "الوزن ما اتحفظش. جرّب تاني."
                    } finally {
                        saving = false
                    }
                }
            }
        }
    )
}

@Composable
fun BackupScreen(vm: AppViewModel) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(BackupState()) }
    var pending by remember { mutableStateOf(false) }

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) {
            pending = false
        } else {
            scope.launch {
                try {
                    state = withContext(Dispatchers.IO) {
                        BackupIo.exportJson(vm::exportJson) { ctx.contentResolver.openOutputStream(uri) }
                    }
                } finally {
                    pending = false
                }
            }
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) {
            pending = false
        } else {
            scope.launch {
                try {
                    state = withContext(Dispatchers.IO) {
                        BackupIo.importJson({ ctx.contentResolver.openInputStream(uri) }, vm::importJson)
                    }
                } finally {
                    pending = false
                }
            }
        }
    }

    BackupContent(
        state = state,
        onExport = {
            state = BackupState()
            pending = true
            exporter.launch("sport-backup.json")
        },
        onImport = {
            state = BackupState()
            pending = true
            importer.launch(arrayOf("application/json", "*/*"))
        },
        enabled = !pending
    )
}
