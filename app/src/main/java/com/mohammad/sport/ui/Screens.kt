package com.mohammad.sport.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.MealEntryEntity
import com.mohammad.sport.data.MealTimes
import com.mohammad.sport.data.WeightEntryEntity
import com.mohammad.sport.data.AutoBackup
import com.mohammad.sport.data.ExternalBackup
import com.mohammad.sport.domain.CalorieEngine
import com.mohammad.sport.domain.FoodParser
import com.mohammad.sport.domain.Nutrition
import com.mohammad.sport.domain.parseLocalizedDecimal
import com.mohammad.sport.domain.parseLocalizedInteger
import com.mohammad.sport.domain.parseWeightReportText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID
import com.mohammad.sport.ui.screens.BleDevicePickerScreen
import com.mohammad.sport.ui.screens.LogWorkoutScreen
import com.mohammad.sport.ui.theme.NavLabelStyle
import com.mohammad.sport.ui.theme.SportEmptyState
import com.mohammad.sport.ui.theme.SportLoadingState
import com.mohammad.sport.ui.theme.SparkyColor
import com.mohammad.sport.ui.theme.SportPrimaryButton
import com.mohammad.sport.ui.theme.sparkyTabColors
import com.mohammad.sport.ui.screens.DashboardScreen
import com.mohammad.sport.ui.screens.DiaryScreen
import com.mohammad.sport.ui.screens.GoalsScreen
import com.mohammad.sport.ui.screens.SettingsScreen

/** مفاتيح التابات المعروفة؛ أي مفتاح محفوظ قديم/غلط يرجع لليوم، مش للنسخ الاحتياطي. */
internal val KNOWN_TABS = setOf(
    "today", "dashboard", "diary", "more", "goals", "food", "weight", "ble-devices",
    "exercises", "log-workout", "gym", "recipes", "progress", "water", "fasting",
    "assistant", "settings", "backup"
)

internal fun resolveTab(tab: String): String = if (tab in KNOWN_TABS) tab else "today"

/** وجهة زر الرجوع النظامي؛ null في «اليوم» بس، فالرجوع هناك يخرج من التطبيق. */
internal fun parentTab(tab: String): String? = when (resolveTab(tab)) {
    "today" -> null
    "dashboard", "diary", "goals", "assistant", "settings" -> "more"
    "backup" -> "settings"
    "ble-devices" -> "weight"
    "log-workout", "gym" -> "exercises"
    else -> "today"
}

/**
 * مجاميع اليوم من مصدر واحد ([CalorieEngine.dayTotals]، نفس حساب dayNutrition
 * والمساعد): وجبة الوصفة تتجمع من قيمها المخزنة وقت التسجيل حتى لو صف
 * اللقطة اتمسح أو اتعدلت الوصفة بعدها، بدل ما تختفي من الشاشات.
 */
internal fun dayTotalsFor(
    meals: List<MealEntryEntity>,
    foods: List<FoodEntity>
): CalorieEngine.DayTotals {
    val byId = foods.associateBy { it.id }
    return CalorieEngine.dayTotals(meals) { byId[it] }
}

/** سعرات سطر وجبة بنفس قاعدة المجاميع: المخزن للوصفة/المكتمل، وإلا اللقطة. */
internal fun mealRowKcal(entry: MealEntryEntity, food: FoodEntity?): Int = when {
    entry.sourceType == "RECIPE" -> (entry.kcal ?: 0.0).toInt()
    entry.kcal != null && entry.proteinG != null && entry.carbsG != null && entry.fatG != null ->
        entry.kcal!!.toInt()
    else -> ((food?.kcal100 ?: 0.0) * entry.grams / 100.0).toInt()
}

internal fun mealRowName(entry: MealEntryEntity, food: FoodEntity?): String =
    food?.nameAr ?: if (entry.sourceType == "RECIPE") "وصفة محفوظة" else "صنف محذوف"

@Composable
fun ProfileGate(
    state: ProfileLoadState,
    onboarding: @Composable () -> Unit,
    home: @Composable () -> Unit
) {
    when (state) {
        ProfileLoadState.Loading -> SportLoadingState(modifier = Modifier.testTag("profile-loading"))
        is ProfileLoadState.Loaded -> {
            if (state.profile == null) onboarding() else home()
        }
    }
}

@Composable
fun AppRoot(vm: AppViewModel) {
    val appCtx = LocalContext.current
    LaunchedEffect(Unit) {
        runCatching {
            withContext(Dispatchers.IO) { ExternalBackup.writeWeeklyIfDue(appCtx) { vm.exportJson() } }
        }
    }
    val profileLoad by vm.profileLoad.collectAsStateWithLifecycle()
    ProfileGate(
        state = profileLoad,
        onboarding = { OnboardingScreen(vm) },
        home = { AppHome(vm) }
    )
}

/**
 * يبني TodayState من فلوهات الـViewModel.
 * نفس الحساب اللي جوه TodayScreen بالحرف (هدف من computedTarget، وسعرات كل صنف
 * من foods بالـid). مستخدم في التابات الجديدة (لوحة/يوميات/أهداف) عشان
 * TodayScreen تفضل زي ما هي وما تتكسرش تيستاتها.
 */
@Composable
private fun rememberTodayState(vm: AppViewModel): TodayState? {
    val profileLoad by vm.profileLoad.collectAsStateWithLifecycle()
    val meals by vm.meals.collectAsStateWithLifecycle()
    val foods by vm.foods.collectAsStateWithLifecycle()
    val weights by vm.weights.collectAsStateWithLifecycle()
    val day by vm.todayEpochDay.collectAsStateWithLifecycle()
    val burned by vm.burnedTodayKcal.collectAsStateWithLifecycle()
    val loggedDays by vm.loggedDays.collectAsStateWithLifecycle()

    val p = (profileLoad as? ProfileLoadState.Loaded)?.profile ?: return null
    val weight = weights.firstOrNull()?.weightKg ?: return null
    val targetAndMacros = vm.computedTarget(p, weight)
    val target = targetAndMacros.first
    val macros = targetAndMacros.second
    val byId = foods.associateBy { it.id }

    val totals = dayTotalsFor(meals, foods)
    val consumed = totals.kcal
    val protein = totals.proteinG
    val carbs = totals.carbsG
    val fat = totals.fatG

    // اقتراح محرك التغذية الأسبوعي: ميل الوزن من القياسات + عدد الأيام المسجلة.
    val trend = Nutrition.weightTrendKgPerWeek(weights.map { it.dateEpochDay to it.weightKg })
    val adjustment = Nutrition.weeklyAdjustmentKcal(trend, loggedDays)

    return TodayState(
        dateLabel = LocalDate.ofEpochDay(day).toString(),
        consumedKcal = consumed.toInt(),
        burnedKcal = burned,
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
                name = mealRowName(e, f),
                grams = e.grams.toInt(),
                mealLabel = MEAL_OPTIONS.firstOrNull { it.first == e.meal }?.second ?: e.meal,
                kcal = mealRowKcal(e, f),
                mealKey = e.meal
            )
        },
        currentWeightKg = weight,
        weeklyAdjustmentKcal = adjustment,
        weightTrendKgPerWeek = trend,
        loggedDays = loggedDays
    )
}

/** تسمية تاب في الشريط السفلي: سطر واحد دايمًا، من غير أي كسر (5 تابات). */
@Composable
private fun NavLabel(text: String) {
    Text(
        text = text,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        style = NavLabelStyle
    )
}

/**
 * شريط التابات الخمسة (P0-6): اليوم / أكل / تمارين / الجسم / المزيد.
 * اللوحة واليوميات والأهداف والمساعد والخيارات بقوا جوه «المزيد» (MoreHub)
 * بدل تسع تابات مضغوطة، وأيقونة القلب المكررة اتشالت.
 */
@Composable
fun AppNavBar(
    selectedTab: String,
    onSelect: (String) -> Unit,
    onAssistantSelected: () -> Unit = {}
) {
    val moreSelected = selectedTab in setOf("more", "dashboard", "diary", "goals", "assistant", "settings", "backup")
    NavigationBar(
        containerColor = SparkyColor.Chrome,
        tonalElevation = 0.dp
    ) {
        NavigationBarItem(
            colors = sparkyTabColors(),
            selected = selectedTab == "today",
            onClick = { onSelect("today") },
            icon = { Icon(Icons.Default.Home, contentDescription = "اليوم") },
            label = { NavLabel("اليوم") }
        )
        NavigationBarItem(
            colors = sparkyTabColors(),
            selected = selectedTab == "food",
            onClick = { onSelect("food") },
            icon = { Icon(Icons.Default.Add, contentDescription = "أكل") },
            label = { NavLabel("أكل") }
        )
        NavigationBarItem(
            colors = sparkyTabColors(),
            selected = selectedTab == "exercises",
            onClick = { onSelect("exercises") },
            modifier = Modifier.testTag("exercise-tab"),
            icon = { Icon(Icons.Default.PlayArrow, contentDescription = "تمارين") },
            label = { NavLabel("تمارين") }
        )
        NavigationBarItem(
            colors = sparkyTabColors(),
            selected = selectedTab == "weight",
            onClick = { onSelect("weight") },
            icon = { Icon(Icons.Default.Person, contentDescription = "الجسم") },
            label = { NavLabel("الجسم") }
        )
        NavigationBarItem(
            colors = sparkyTabColors(),
            selected = moreSelected,
            onClick = { onSelect("more") },
            modifier = Modifier.testTag("more-tab"),
            icon = { Icon(Icons.Default.List, contentDescription = "المزيد") },
            label = { NavLabel("المزيد") }
        )
    }
}

/** «المزيد»: مدخل الشاشات اللي خرجت من الشريط السفلي، بنفس مفاتيحها وتاجاتها. */
@Composable
private fun MoreHub(onOpen: (String) -> Unit, onAssistantSelected: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        SportPrimaryButton(
            text = "لوحة",
            onClick = { onOpen("dashboard") },
            modifier = Modifier.fillMaxWidth().testTag("dashboard-tab")
        )
        SportPrimaryButton(
            text = "يوميات",
            onClick = { onOpen("diary") },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).testTag("diary-tab")
        )
        SportPrimaryButton(
            text = "أهداف",
            onClick = { onOpen("goals") },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).testTag("goals-tab")
        )
        SportPrimaryButton(
            text = "مساعد",
            onClick = {
                onOpen("assistant")
                onAssistantSelected()
            },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).testTag("assistant-tab")
        )
        SportPrimaryButton(
            text = "خيارات",
            onClick = { onOpen("settings") },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).testTag("settings-tab")
        )
    }
}

/**
 * تاب اليوميات موصّل بالحفظ الحقيقي: تعديل السطر بيروح لـupdateMeal في
 * الـViewModel ومنه للقاعدة. من غير onEdit كان الحفظ بيقع في الفراغ (P0-3).
 */
@Composable
internal fun DiaryTab(vm: AppViewModel) {
    val todayState = rememberTodayState(vm)
    if (todayState == null) {
        SportEmptyState(title = "سجّل وزنك الأول عشان نحسب هدفك بدقة", body = "أول قياس وزن هيفتح اللوحة واليوميات والأهداف بحساب مظبوط.", modifier = Modifier.testTag("weight-required-empty"))
    } else {
        DiaryScreen(state = todayState, onEdit = vm::updateMeal)
    }
}

@Composable
private fun AppHome(vm: AppViewModel) {
    var tab by rememberSaveable { mutableStateOf("today") }
    val resolvedTab = resolveTab(tab)
    // الرجوع النظامي يرجع لتاب الأب قبل الخروج؛ BackHandler داخلي أعمق
    // (تمارين/جيم) اتسجل بعده فبياخد الأولوية في شاشته.
    val backTarget = parentTab(resolvedTab)
    BackHandler(enabled = backTarget != null) {
        if (backTarget != null) tab = backTarget
    }
    Scaffold(
        bottomBar = {
            AppNavBar(
                selectedTab = resolvedTab,
                onSelect = { tab = it },
                onAssistantSelected = vm::refreshAssistantSnapshot
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (resolvedTab) {
                "today" -> TodayScreen(
                    vm,
                    onRecipes = { tab = "recipes" },
                    onProgress = { tab = "progress" },
                    onWater = { tab = "water" },
                    onFasting = { tab = "fasting" }
                )
                "dashboard" -> {
                    val todayState = rememberTodayState(vm)
                    if (todayState == null) {
                        SportEmptyState(title = "سجّل وزنك الأول عشان نحسب هدفك بدقة", body = "أول قياس وزن هيفتح اللوحة واليوميات والأهداف بحساب مظبوط.", actionText = "سجّل الوزن", onAction = { tab = "weight" }, modifier = Modifier.testTag("weight-required-empty"))
                    } else {
                        DashboardScreen(
                            state = todayState,
                            onAddFood = { tab = "food" },
                            onOpenDiary = { tab = "diary" }
                        )
                    }
                }
                "diary" -> DiaryTab(vm)
                "more" -> MoreHub(onOpen = { tab = it }, onAssistantSelected = vm::refreshAssistantSnapshot)
                "goals" -> {
                    val todayState = rememberTodayState(vm)
                    if (todayState == null) {
                        SportEmptyState(title = "سجّل وزنك الأول عشان نحسب هدفك بدقة", body = "أول قياس وزن هيفتح اللوحة واليوميات والأهداف بحساب مظبوط.", actionText = "سجّل الوزن", onAction = { tab = "weight" }, modifier = Modifier.testTag("weight-required-empty"))
                    } else {
                        GoalsScreen(state = todayState)
                    }
                }
                "food" -> AddFoodScreen(vm)
                "weight" -> WeightScreen(vm, onOpenDevices = { tab = "ble-devices" })
                "ble-devices" -> BleDevicePickerScreen(onDone = { tab = "weight" })
                "exercises" -> ExerciseLibraryScreen(
                    onLogWorkout = { tab = "log-workout" },
                    onOpenGym = { tab = "gym" }
                )
                "log-workout" -> LogWorkoutScreen(vm) { tab = "exercises" }
                "gym" -> GymWorkoutScreen(vm) { tab = "exercises" }
                "recipes" -> RecipesScreen(vm) { tab = "today" }
                "progress" -> ProgressScreen(vm)
                "water" -> WaterTrackerScreen(vm) { tab = "today" }
                "fasting" -> FastingScreen(vm) { tab = "today" }
                "assistant" -> {
                    val assistantSnapshot by vm.assistantSnapshot.collectAsStateWithLifecycle()
                    AssistantScreen(snapshot = assistantSnapshot)
                }
                "settings" -> {
                    val settings by vm.appSettings.collectAsStateWithLifecycle()
                    val ctx = LocalContext.current
                    val appVersion = remember(ctx) {
                        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }
                            .getOrNull()
                            ?: "—"
                    }
                    SettingsScreen(
                        showArabicNames = settings.showArabicNames,
                        onShowArabicNamesChange = vm::setShowArabicNames,
                        onExportBackup = { tab = "backup" },
                        onImportBackup = { tab = "backup" },
                        appVersion = appVersion
                    )
                }
                "backup" -> BackupScreen(vm)
                else -> TodayScreen(
                    vm,
                    onRecipes = { tab = "recipes" },
                    onProgress = { tab = "progress" },
                    onWater = { tab = "water" },
                    onFasting = { tab = "fasting" }
                )
            }
        }
    }
}


/**
 * المدخل الوحيد لقراءة رقم كتبه المستخدم في التطبيق كله. المنطق في domain/LocalizedNumber.kt:
 * بيحوّل الأرقام العربية/الفارسية والفاصلة العربية، بيفهم الفاصلة العشرية (1,5 = 1.5)
 * والفاصلة الألفية (1,234 = 1234)، وبيرجع null لو النص مش رقم. مفيش toDoubleOrNull خام في ui/.
 */
internal fun String.toDoubleOrNullAr(): Double? = parseLocalizedDecimal(this)
internal fun String.toIntOrNullAr(): Int? = parseLocalizedInteger(this)

private val OnboardingDraftSaver = listSaver<OnboardingState, String>(
    save = { listOf(it.sex, it.birthYear, it.heightCm, it.activity, it.goal) },
    restore = { OnboardingState(it[0], it[1], it[2], it[3], it[4]) }
)

/** بيانات الأونبوردينج بعد ما اتقريت — مفيش رقم هنا جه من `?:` . */
data class OnboardingInput(
    val sex: String,
    val birthYear: Int,
    val heightCm: Double,
    val activity: String,
    val goal: String
)

internal sealed interface OnboardingRead {
    data class Ready(val input: OnboardingInput) : OnboardingRead
    data class Invalid(val message: String) : OnboardingRead
}

/**
 * عقد الفورم: القيمة اللي مش بتتقري بتمنع الحفظ وبتقول السبب. مفيش سنة ميلاد ولا طول
 * افتراضي بيتكتب مكان اللي المستخدم سابه فاضي.
 */
internal fun readOnboarding(state: OnboardingState): OnboardingRead {
    val birthYear = state.birthYear.trim().toIntOrNullAr()
        ?: return OnboardingRead.Invalid("اكتب سنة الميلاد بأرقام، مثال: 2003")
    val heightCm = state.heightCm.trim().toDoubleOrNullAr()
        ?: return OnboardingRead.Invalid("اكتب الطول بالسنتيمتر بأرقام، مثال: 175")
    return OnboardingRead.Ready(OnboardingInput(state.sex, birthYear, heightCm, state.activity, state.goal))
}

@Composable
fun OnboardingScreen(vm: AppViewModel) {
    OnboardingForm { input ->
        vm.saveProfile(
            sex = input.sex,
            birthYear = input.birthYear,
            heightCm = input.heightCm,
            activity = input.activity,
            goal = input.goal
        )
    }
}

@Composable
fun OnboardingForm(onStart: (OnboardingInput) -> Unit) {
    var state by rememberSaveable(stateSaver = OnboardingDraftSaver) { mutableStateOf(OnboardingState()) }
    var error by remember { mutableStateOf<String?>(null) }
    OnboardingContent(
        state = state,
        onSex = { state = state.copy(sex = it) },
        onYear = { state = state.copy(birthYear = it) },
        onHeight = { state = state.copy(heightCm = it) },
        onActivity = { state = state.copy(activity = it) },
        onGoal = { state = state.copy(goal = it) },
        error = error,
        onStart = {
            when (val read = readOnboarding(state)) {
                is OnboardingRead.Ready -> {
                    error = null
                    onStart(read.input)
                }
                is OnboardingRead.Invalid -> error = read.message
            }
        }
    )
}

@Composable
fun TodayScreen(
    vm: AppViewModel,
    onRecipes: () -> Unit = {},
    onProgress: () -> Unit = {},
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
    val targetAndMacros = vm.computedTarget(p, weight)
    val target = targetAndMacros.first
    val macros = targetAndMacros.second
    val byId = foods.associateBy { it.id }

    val totals = dayTotalsFor(meals, foods)
    val consumed = totals.kcal
    val protein = totals.proteinG
    val carbs = totals.carbsG
    val fat = totals.fatG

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
                name = mealRowName(e, f),
                grams = e.grams.toInt(),
                mealLabel = MEAL_OPTIONS.firstOrNull { it.first == e.meal }?.second ?: e.meal,
                kcal = mealRowKcal(e, f),
                mealKey = e.meal
            )
        },
        currentWeightKg = weight,
        showUsualMeal = true,
        usualMealCount = usualCount,
        usualMealBusy = usualBusy,
        usualMealNote = usualNote,
        usualMealOptions = MEAL_OPTIONS.filter { (key, _) -> meals.any { it.meal == key && it.dateEpochDay == day } }
    )
    TodayContent(
        state,
        onAddUsual = vm::addUsualMeal,
        onSaveUsual = { vm.rememberUsualMeal(day, it) },
        onDelete = vm::deleteMeal,
        onRecipes = onRecipes,
        onProgress = onProgress,
        onWater = onWater,
        onFasting = onFasting
    )
}

@Composable
fun AddFoodScreen(vm: AppViewModel) {
    val foods by vm.foods.collectAsStateWithLifecycle()
    val dataset by vm.foodDataset.collectAsStateWithLifecycle()
    val error by vm.foodDatasetError.collectAsStateWithLifecycle()
    val settings by vm.appSettings.collectAsStateWithLifecycle()
    val foodNames = remember(foods) { foods.associate { it.id to it.nameAr } }
    AddFoodForm(
        foods = foods,
        onSaveFood = vm::addMeal,
        datasetVersion = dataset?.version,
        needsReview = dataset?.needsReviewIds.orEmpty().map { foodNames[it] ?: it },
        datasetError = error,
        showArabicNames = settings.showArabicNames,
        onSaveNutrition = vm::updateFoodNutrition,
        onCreateManual = vm::createManualFood,
        onBulkSave = vm::bulkUpdateFoodNutrition
    )
}

@Composable
fun AddFoodForm(
    foods: List<FoodEntity>,
    datasetVersion: String? = null,
    needsReview: List<String> = emptyList(),
    datasetError: String? = null,
    showArabicNames: Boolean = true,
    suggestedMeal: () -> String = { MealTimes.suggest() },
    onSaveNutrition: (String, FoodNutritionInput, (String?) -> Unit) -> Unit = { _, _, _ -> },
    onCreateManual: (ManualFoodInput, (String) -> Unit) -> Unit = { _, _ -> },
    onBulkSave: (List<com.mohammad.sport.data.repo.BulkFoodNutritionEdit>,
        (com.mohammad.sport.data.repo.BulkFoodNutritionResult) -> Unit) -> Unit = { _, _ -> },
    onSaveFood: (FoodEntity, Double, String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedFoodId by rememberSaveable { mutableStateOf<String?>(null) }
    var grams by rememberSaveable { mutableStateOf("") }
    var meal by rememberSaveable { mutableStateOf(suggestedMeal()) }
    var mealPickedManually by rememberSaveable { mutableStateOf(false) }
    var bulkEditOpen by rememberSaveable { mutableStateOf(false) }

    val candidates = remember(query, foods) {
        if (query.isBlank()) emptyList() else FoodParser.parse(query, foods, 8)
    }

    val sel = foods.firstOrNull { it.id == selectedFoodId }
    val state = AddFoodState(
        query = query,
        candidates = candidates.map {
            CandidateUi(it.food.id, foodDisplayName(it.food, showArabicNames), it.food.kcal100.toInt(),
                it.grams?.toInt(), it.food.sourceLabel, it.food.kcal100, it.grams)
        },
        selected = if (sel == null) null else SelectedFoodUi(
            name = foodDisplayName(sel, showArabicNames),
            kcal100 = sel.kcal100.toInt(),
            gramsText = grams,
            meal = meal,
            kcalForGrams = (sel.kcal100 * (grams.toDoubleOrNullAr() ?: 0.0) / 100.0).toInt(),
            valueKind = sel.kind,
            sourceLabel = sel.sourceLabel,
            sourceNote = sel.sourceNote,
            exactKcal100 = sel.kcal100,
            protein100 = sel.protein100,
            carbs100 = sel.carbs100,
            fat100 = sel.fat100,
            defaultPortionGrams = sel.defaultPortionGrams,
            portionLabel = sel.portionLabel
        ),
        datasetVersion = datasetVersion,
        needsReview = needsReview,
        datasetError = datasetError
    )

    if (bulkEditOpen) {
        BulkFoodEditContent(
            foods = foods,
            showArabicNames = showArabicNames,
            onSave = onBulkSave,
            onClose = { bulkEditOpen = false }
        )
        return
    }
    AddFoodContent(
        state = state,
        onQuery = { query = it; selectedFoodId = null },
        onPick = { c ->
            selectedFoodId = c.id
            grams = c.exactGrams?.let { foodNumber(it) } ?: ""
            if (!mealPickedManually) meal = suggestedMeal()
        },
        onGrams = { grams = it },
        onMeal = { meal = it; mealPickedManually = true },
        onSave = {
            val f = sel
            val g = grams.toDoubleOrNullAr() ?: 0.0
            if (f != null && g.isFinite() && g > 0) {
                onSaveFood(f, g, meal)
                selectedFoodId = null
                query = ""
                grams = ""
                mealPickedManually = false
                meal = suggestedMeal()
            }
        },
        onBack = { selectedFoodId = null },
        onOpenBulkEdit = { bulkEditOpen = true },
        onSaveValues = { values ->
            selectedFoodId?.let { id ->
                // التصحيح ممكن يعمل نسخة USER_COPY بمعرّف جديد (#202):
                // حدّث الاختيار عليها عشان الوجبة تتسجل بالقيم المصححة.
                onSaveNutrition(id, values) { newId ->
                    if (newId != null) selectedFoodId = newId
                }
            }
        },
        onCreateManual = { input ->
            onCreateManual(input) { id ->
                selectedFoodId = id
                grams = input.defaultPortionGrams?.let { foodNumber(it) } ?: ""
                if (!mealPickedManually) meal = suggestedMeal()
            }
        }
    )
}

@Composable
fun WeightScreen(vm: AppViewModel, onOpenDevices: () -> Unit = {}) {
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

    val ctx = LocalContext.current
    fun applyOcrText(text: String) {
        val values = parseWeightReportText(text)
        if (values.isEmpty) {
            note = "ما قدرتش أقرأ أرقام من الصورة. اكتبها بنفسك وأكّدها."
            return
        }
        values.weightKg?.let { weight = it.toString() }
        values.bodyFatPct?.let { fat = it.toString() }
        values.musclePct?.let { muscle = it.toString() }
        values.waterPct?.let { water = it.toString() }
        values.boneKg?.let { bone = it.toString() }
        values.bmrKcal?.let { bmr = it.toString() }
        note = "الأرقام اتقرت من الصورة واتملت تحت. راجعها وعدّل أي رقم قبل التأكيد والحفظ."
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            imageUri = uri.toString()
            note = "بقرأ الأرقام من الصورة…"
            scope.launch {
                runCatching { recognizeReportText(ctx, uri) }
                    .onSuccess { applyOcrText(it) }
                    .onFailure { note = "قراءة الصورة فشلت. اكتب الأرقام بنفسك وأكّدها." }
            }
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) {
            note = "بقرأ الأرقام من الصورة…"
            scope.launch {
                runCatching { recognizeReportText(bitmap) }
                    .onSuccess { applyOcrText(it) }
                    .onFailure { note = "قراءة الصورة فشلت. اكتب الأرقام بنفسك وأكّدها." }
            }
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
        history = weights.take(10).map { w ->
            weightHistoryLine(w.dateEpochDay, w.weightKg, w.bodyFatPct, w.source)
        }
    )

    WeightContent(
        state = state,
        onWeight = { weight = it },
        onFat = { fat = it },
        onMuscle = { muscle = it },
        onWater = { water = it },
        onBone = { bone = it },
        onBmr = { bmr = it },
        onPickImage = { picker.launch("image/*") },
        onTakePhoto = { camera.launch(null) },
        onOpenDevices = onOpenDevices,
        onSave = {
            val parsed = validateWeightInput(weight, fat, muscle, water, bone, bmr)
            if (parsed is WeightInputValidation.Invalid) note = parsed.message
            if (!saving && parsed is WeightInputValidation.Valid) {
                val values = parsed.values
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
    var showHuawei by remember { mutableStateOf(false) }

    if (showHuawei) {
        HuaweiImportScreen(
            onSaveConfirmed = { drafts ->
                scope.launch {
                    var weightsSaved = 0
                    var daysSaved = 0
                    var unmappable = 0
                    for (draft in drafts) {
                        val day = runCatching { LocalDate.parse(draft.dateIso).toEpochDay() }.getOrNull()
                        if (day == null) {
                            // من غير تاريخ صالح مفيش حاجة تتحط على يوم، فالقراية دي بس هي اللي بتتساب.
                            unmappable++
                            continue
                        }
                        val weight = draft.weightKg
                        if (weight != null) {
                            vm.saveWeight(
                                WeightEntryEntity(
                                    id = UUID.randomUUID().toString(),
                                    dateEpochDay = day,
                                    weightKg = weight,
                                    source = "HUAWEI_IMPORT"
                                )
                            )
                            weightsSaved++
                        }
                        val savedDay = vm.saveImportedWellness(
                            dateIso = draft.dateIso,
                            steps = draft.steps,
                            restingHeartRate = draft.restingHeartRate,
                            sleepMinutes = draft.sleepMinutes
                        )
                        if (savedDay) daysSaved++
                    }
                    val parts = buildList {
                        if (weightsSaved > 0) add("وزن $weightsSaved قراءة")
                        if (daysSaved > 0) add("خطوات/نوم/نبض لـ $daysSaved يوم")
                    }
                    val saved = parts.joinToString(" و ")
                    state = BackupState(
                        when {
                            parts.isEmpty() ->
                                "مفيش حاجة اتحفظت من الملف: كل القرايات من غير تاريخ صالح."
                            unmappable == 0 -> "اتحفظ من ملف \u2066Huawei\u2069: $saved."
                            else -> "اتحفظ من ملف \u2066Huawei\u2069: $saved. $unmappable قراءة من غير تاريخ صالح اتسابت."
                        }
                    )
                    showHuawei = false
                }
            },
            onBack = { showHuawei = false }
        )
        return
    }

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

    var weeklyFolderPicked by remember { mutableStateOf(ExternalBackup.folderUri(ctx) != null) }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            ExternalBackup.rememberFolder(ctx, uri)
            weeklyFolderPicked = true
            state = BackupState("اتختار مجلد النسخة الأسبوعية بره التطبيق.")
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
        enabled = !pending,
        onHuaweiImport = { showHuawei = true },
        lastAutoBackupAt = AutoBackup.lastRun(LocalContext.current),
        onPickWeeklyFolder = { folderPicker.launch(null) },
        weeklyFolderPicked = weeklyFolderPicked
    )
}
// theme shell build against main db5287a
