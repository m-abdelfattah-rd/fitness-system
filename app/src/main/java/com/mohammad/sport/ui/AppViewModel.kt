package com.mohammad.sport.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.FoodCatalog
import com.mohammad.sport.data.FoodDatasetEntity
import com.mohammad.sport.data.FastDayLogEntity
import com.mohammad.sport.data.MealEntryEntity
import com.mohammad.sport.data.ProfileEntity
import com.mohammad.sport.data.Seed
import com.mohammad.sport.data.AppSettings
import com.mohammad.sport.data.SettingsStore
import com.mohammad.sport.data.WeightEntryEntity
import com.mohammad.sport.data.repo.ActivityDayUi
import com.mohammad.sport.data.repo.AppRepository
import com.mohammad.sport.data.repo.BulkFoodNutritionEdit
import com.mohammad.sport.data.repo.BulkFoodNutritionResult
import com.mohammad.sport.data.entity.DailyWellnessEntity
import com.mohammad.sport.data.repo.FastSessionUi
import com.mohammad.sport.data.repo.FastProtocolUi
import com.mohammad.sport.data.repo.FoodSearchUi
import com.mohammad.sport.data.repo.RecipeDetailsUi
import com.mohammad.sport.data.repo.LogServingReason
import com.mohammad.sport.data.repo.LogServingResult
import com.mohammad.sport.data.repo.ProgramDayUi
import com.mohammad.sport.domain.GymSetPoint
import com.mohammad.sport.domain.OneRmSummary
import com.mohammad.sport.domain.StrengthTrends
import com.mohammad.sport.data.repo.WorkoutSessionDetailsUi
import com.mohammad.sport.data.repo.WaterEntryUi
import com.mohammad.sport.data.repo.WaterGoalUi
import com.mohammad.sport.domain.AssistantSnapshot
import com.mohammad.sport.domain.ExerciseCalories
import androidx.glance.appwidget.updateAll
import com.mohammad.sport.widget.TodayWidget
import com.mohammad.sport.domain.Macros
import com.mohammad.sport.domain.WaterGoal
import com.mohammad.sport.domain.MappedFood
import com.mohammad.sport.domain.Nutrition
import com.mohammad.sport.domain.Recipe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.Year
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val ctx = app.applicationContext
    private val repository = AppRepository(ctx)
    private val settingsStore = SettingsStore.get(ctx)

    val appSettings: StateFlow<AppSettings> = settingsStore.data
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val profileLoad: StateFlow<ProfileLoadState> = repository.profile
        .map<ProfileEntity?, ProfileLoadState> { ProfileLoadState.Loaded(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ProfileLoadState.Loading)

    private val usualCount = MutableStateFlow(0)
    val usualMealCount = usualCount.asStateFlow()
    private val usualBusy = MutableStateFlow(false)
    val usualMealBusy = usualBusy.asStateFlow()
    private val usualNote = MutableStateFlow<String?>(null)
    val usualMealNote = usualNote.asStateFlow()

    private val today = MutableStateFlow(LocalDate.now().toEpochDay())

    /** اليوم المختار في شاشة التقدم، وقرايته، وتقويم الشهر. */
    private val activityDate = MutableStateFlow(LocalDate.now())
    val selectedActivityDate: StateFlow<LocalDate> = activityDate.asStateFlow()
    val selectedDailyWellness: StateFlow<DailyWellnessEntity?> = activityDate
        .flatMapLatest { repository.dailyWellness(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val activityDaysState = MutableStateFlow<List<ActivityDayUi>>(emptyList())
    val activityDays: StateFlow<List<ActivityDayUi>> = activityDaysState.asStateFlow()
    private val activityNoteState = MutableStateFlow<String?>(null)
    val activityNote: StateFlow<String?> = activityNoteState.asStateFlow()
    val todayEpochDay: StateFlow<Long> = today.asStateFlow()

    val meals: StateFlow<List<MealEntryEntity>> = today
        .flatMapLatest { repository.mealsForDay(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val foods: StateFlow<List<FoodEntity>> =
        repository.foods.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val weights: StateFlow<List<WeightEntryEntity>> =
        repository.weights.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** عدد الأيام اللي فيها أكل مسجل؛ بيغذي اقتراح محرك التغذية الأسبوعي. */
    val loggedDays: StateFlow<Int> =
        repository.loggedDays().stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    /** حرق التمرين للنهارده من الـrepository؛ صفر لو مفيش تمرين أو الوزن مش متسجل. */
    val burnedTodayKcal: StateFlow<Int> = today
        .flatMapLatest { repository.burnedToday(LocalDate.ofEpochDay(it)) }
        .map { it.totalKcal.toInt() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val foodDataset: StateFlow<FoodDatasetEntity?> = repository.foodDataset
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val foodError = MutableStateFlow<String?>(null)
    val foodDatasetError: StateFlow<String?> = foodError.asStateFlow()

    // Assistant reads only the user's recorded data; null means not recorded.
    private val assistantState = MutableStateFlow(AssistantSnapshot())
    val assistantSnapshot: StateFlow<AssistantSnapshot> = assistantState.asStateFlow()
    private var assistantJob: Job? = null

    init {
        viewModelScope.launch {
            combine(profileLoad, meals, foods, weights) { _, _, _, _ -> Unit }
                .collect { refreshAssistantSnapshot() }
        }
        viewModelScope.launch {
            try {
                usualCount.value = repository.usualMealCount()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                usualNote.value = "تعذّر تحميل أكلك المعتاد."
            }
        }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val legacy = ctx.assets.open("foods_ar.json").bufferedReader().use { Seed.parse(it.readText()) }
                    val catalog = ctx.assets.open("egypt-food-offline.json").bufferedReader().use { FoodCatalog.read(it.readText()) }
                    repository.installFoodDataset(legacy, catalog)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                foodError.value = "تعذّر تحديث قاعدة الأكل. الأكل والوجبات اللي عندك محفوظين."
            }
        }
    }

    fun saveProfile(sex: String, birthYear: Int, heightCm: Double, activity: String, goal: String) {
        viewModelScope.launch {
            repository.saveProfile(ProfileEntity(1, sex, birthYear, heightCm, activity, goal, null))
        }
    }

    fun addMeal(food: FoodEntity, grams: Double, meal: String) {
        viewModelScope.launch {
            val currentDay = LocalDate.now().toEpochDay()
            today.value = currentDay
            repository.addMeal(currentDay, meal, food, grams, System.currentTimeMillis(), UUID.randomUUID().toString())
            refreshTodayWidget()
        }
    }

    fun rememberUsualMeal(day: Long, meal: String) = runUsual {
        usualCount.value = repository.rememberUsualMeal(day, meal)
        "الوجبة اتحفظت في أكلي المعتاد."
    }

    fun addUsualMeal() = runUsual {
        val (day, meal) = repository.addUsualMeal()
        today.value = day
        refreshTodayWidget()
        val label = MEAL_OPTIONS.first { it.first == meal }.second
        "أكلك المعتاد اتسجّل في $label."
    }

    private fun runUsual(operation: suspend () -> String) {
        if (!usualBusy.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                usualNote.value = operation()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                usualNote.value = "الوجبة ما اتسجّلتش. راجع الأصناف وحاول تاني."
            } finally {
                usualBusy.value = false
            }
        }
    }

    fun deleteMeal(id: String) {
        viewModelScope.launch {
            repository.deleteMeal(id)
            refreshTodayWidget()
        }
    }

    /** تعديل سطر مسجل من اليوميات: وزن جديد و/أو وجبة تانية. */
    fun updateMeal(id: String, grams: Double, meal: String) {
        viewModelScope.launch {
            repository.updateMeal(id, grams, meal)
            refreshTodayWidget()
        }
    }

    /**
     * تصحيح قيم صنف: الكتالوج ما بيتلمسش وبتتكتب نسخة USER_COPY (#202).
     * onDone بيستلم معرّف الصف اللي المفروض يُستخدم (النسخة) عشان الفورم
     * يحدّث اختياره ويسجّل الوجبة بالقيم المصححة.
     */
    fun updateFoodNutrition(
        id: String,
        values: FoodNutritionInput,
        onDone: (String?) -> Unit = {}
    ) {
        viewModelScope.launch {
            onDone(
                repository.updateFoodNutrition(
                    id = id,
                    kcal100 = values.kcal100,
                    protein100 = values.protein100,
                    carbs100 = values.carbs100,
                    fat100 = values.fat100
                )
            )
        }
    }

    /**
     * حفظ التعديل الجماعي (#208): صف غلط واحد يمنع الكل، والأسباب راجعة
     * بالاسم في النتيجة عشان تتعرض تحت الصف الغلط.
     */
    fun bulkUpdateFoodNutrition(
        edits: List<BulkFoodNutritionEdit>,
        onDone: (BulkFoodNutritionResult) -> Unit = {}
    ) {
        viewModelScope.launch { onDone(repository.bulkUpdateFoodNutrition(edits)) }
    }

    /** حفظ صنف يدوي جديد، والمعرّف الراجع بيحدده في نفس الشاشة لتسجيل الوجبة. */
    fun createManualFood(input: ManualFoodInput, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val food = repository.createManualFood(
                nameAr = input.nameAr,
                kcal100 = input.values.kcal100,
                protein100 = input.values.protein100,
                carbs100 = input.values.carbs100,
                fat100 = input.values.fat100,
                defaultPortionGrams = input.defaultPortionGrams,
                portionLabel = input.portionLabel
            )
            onCreated(food.id)
        }
    }

    suspend fun saveWeight(entry: WeightEntryEntity) {
        repository.saveWeight(entry)
    }

    fun latestWeightKg(): Double? = weights.value.firstOrNull()?.weightKg

    /**
     * تحديث ويدجت الشاشة الرئيسية بعد أي تغيير في وجبات النهاردة (#242).
     * من غير ويدجت مضاف على الشاشة الرئيسية النداء ده no-op، وفشله ما بيوقفش أي كتابة في الداتابيز.
     */
    private fun refreshTodayWidget() {
        viewModelScope.launch {
            runCatching { TodayWidget().updateAll(ctx) }
        }
    }

    fun computedTarget(p: ProfileEntity, weightKg: Double): Pair<Int, Macros> {
        val age = (Year.now().value - p.birthYear).coerceIn(12, 90)
        val bmr = Nutrition.bmrMifflin(p.sex, weightKg, p.heightCm, age)
        val tdee = Nutrition.tdee(bmr, p.activity)
        val target = p.targetKcalOverride?.toDouble() ?: Nutrition.baseTargetKcal(tdee, p.goal)
        return target.toInt() to Nutrition.macros(target, weightKg, p.goal)
    }

    fun consumedToday(): Double {
        val byId = foods.value.associateBy { it.id }
        return meals.value.sumOf { entry ->
            val food = byId[entry.nutritionFoodId ?: entry.foodId]
            if (food == null) 0.0 else food.kcal100 * entry.grams / 100.0
        }
    }

    /** Call when the Assistant route opens so water reads are current. */
    fun refreshAssistantSnapshot() {
        assistantJob?.cancel()
        assistantJob = viewModelScope.launch {
            try {
                assistantState.value = buildAssistantSnapshot()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Keep the last snapshot; never invent values.
            }
        }
    }

    private suspend fun buildAssistantSnapshot(): AssistantSnapshot {
        val todayDate = LocalDate.now()
        today.value = todayDate.toEpochDay()
        val byId = foods.value.associateBy { it.id }
        var consumed = 0.0; var protein = 0.0; var carbs = 0.0; var fat = 0.0
        var incomplete = false
        for (entry in meals.value) {
            if (entry.sourceType == "RECIPE") {
                if (entry.kcal == null) incomplete = true else consumed += entry.kcal
                protein += entry.proteinG ?: 0.0; carbs += entry.carbsG ?: 0.0
                fat += entry.fatG ?: 0.0; continue
            }
            val food = byId[entry.nutritionFoodId ?: entry.foodId]
            if (food == null) { incomplete = true; continue }
            val f = entry.grams / 100.0
            consumed += food.kcal100 * f; protein += food.protein100 * f
            carbs += food.carbs100 * f; fat += food.fat100 * f
        }
        val hasMeals = meals.value.isNotEmpty()
        val profile = (profileLoad.value as? ProfileLoadState.Loaded)?.profile
        val latestWeight = latestWeightKg()
        val target = if (profile != null && latestWeight != null)
            runCatching { computedTarget(profile, latestWeight) }.getOrNull() else null
        val water = repository.waterEntries(todayDate).first()
        val savedGoal = repository.waterGoal(todayDate)?.goalMl
        // No workout-history accessor exists on main's AppRepository yet, so
        // lastWorkout stays null (not recorded) instead of being invented.
        val burned = runCatching { repository.burnedToday(todayDate).first().totalKcal.toInt() }
            .getOrNull()
        return AssistantSnapshot(
            consumedKcal = if (hasMeals) consumed.toInt() else null,
            burnedKcal = burned,
            targetKcal = target?.first,
            proteinG = if (hasMeals) protein.toInt() else null,
            carbsG = if (hasMeals) carbs.toInt() else null,
            fatG = if (hasMeals) fat.toInt() else null,
            targetProteinG = target?.second?.proteinG?.toInt(),
            waterMl = if (water.isEmpty()) null else water.sumOf { it.amountMl },
            waterGoalMl = WaterGoal.resolveGoalMl(savedGoal, latestWeight),
            weightHistoryKg = weights.value.sortedBy { it.dateEpochDay }.map { it.weightKg },
            totalIncomplete = incomplete
        )
    }

    fun weightTrendKgPerWeek(): Double? =
        Nutrition.weightTrendKgPerWeek(weights.value.map { it.dateEpochDay to it.weightKg })

    suspend fun exportJson(): String = repository.exportJson()

    suspend fun importJson(text: String) {
        repository.importJson(text)
        usualCount.value = repository.usualMealCount()
    }

    suspend fun findBarcode(barcode: String): MappedFood? = repository.findBarcode(barcode)
    suspend fun saveBarcode(food: MappedFood) = repository.saveBarcode(food)
    suspend fun recordBarcodeMiss(barcode: String) = repository.recordBarcodeMiss(barcode)
    suspend fun searchOfflineFoods(query: String, limit: Int = 20): List<FoodSearchUi> =
        repository.searchOfflineFoods(query, limit)
    suspend fun saveRecipe(
        recipe: Recipe,
        steps: List<String> = emptyList(),
        now: Long = System.currentTimeMillis()
    ): Long =
        repository.saveRecipe(recipe, steps, now)
    suspend fun recipe(id: Long): RecipeDetailsUi? = repository.recipe(id)
    suspend fun recipes(): List<RecipeDetailsUi> = repository.recipes()

    /** يسجل وجبة من وصفة محفوظة؛ اليوم بيتحدث زي أي وجبة تانية. */
    suspend fun logRecipeMeal(id: Long, servings: Double, meal: String): LogServingResult {
        val currentDay = LocalDate.now().toEpochDay()
        val result = repository.logRecipeMeal(
            id = id,
            servings = servings,
            day = currentDay,
            meal = meal,
            loggedAt = System.currentTimeMillis(),
            mealId = UUID.randomUUID().toString()
        )
        if (result is LogServingResult.Logged) {
            today.value = currentDay
            refreshTodayWidget()
        }
        return result
    }

    suspend fun deleteRecipe(id: Long) = repository.deleteRecipe(id)
    fun waterEntries(date: LocalDate): Flow<List<WaterEntryUi>> = repository.waterEntries(date)
    /** تسجيل تمرين من الشاشة: الشدة والمدة، والتاريخ من اليوم المختار. */
    suspend fun logWorkout(
        exerciseId: String,
        category: String,
        level: ExerciseCalories.Level,
        minutes: Double
    ): String = repository.logWorkout(
        exerciseId, category, level, minutes, LocalDate.ofEpochDay(today.value), System.currentTimeMillis()
    )

    /** الجلسة الشغالة دلوقتي، أو null لو مفيش تمرين مفتوح. */
    suspend fun activeWorkout(): WorkoutSessionDetailsUi? = repository.activeWorkout()

    /** كل الجلسات اللي خلصت، الأحدث الأول. */
    suspend fun workoutHistory(): List<WorkoutSessionDetailsUi> = repository.workoutHistory()

    suspend fun startWorkout(name: String, startedAt: Long): String =
        repository.startWorkout(name, startedAt)

    suspend fun addWorkoutSet(
        sessionId: String,
        exerciseName: String,
        reps: Int,
        weightKg: Double,
        loggedAt: Long
    ): String = repository.addWorkoutSet(sessionId, exerciseName, reps, weightKg, loggedAt)

    suspend fun finishWorkout(sessionId: String, endedAt: Long) =
        repository.finishWorkout(sessionId, endedAt)

    suspend fun workoutProgramDay(weekday: Int): ProgramDayUi = repository.workoutProgramDay(weekday)

    suspend fun saveWorkoutProgramDay(weekday: Int, exercises: List<String>): ProgramDayUi =
        repository.saveWorkoutProgramDay(weekday, exercises)

    suspend fun startWorkoutFromProgram(weekday: Int, startedAt: Long): String =
        repository.startWorkoutFromProgram(weekday, startedAt)

    /** تقدير 1RM لكل تمرين من المجموعات المحفوظة، الأعلى تقدير الأول. */
    suspend fun oneRmSummaries(): List<OneRmSummary> {
        val points = repository.workoutHistory().flatMap { session ->
            session.sets.map { set ->
                GymSetPoint(set.exerciseName, set.reps, set.weightKg, set.loggedAt)
            }
        }
        return StrengthTrends.oneRmSummaries(StrengthTrends.analyze(points))
    }

    suspend fun logWater(amountMl: Int, timestamp: Long, source: String = "quick"): Long =
        repository.logWater(amountMl, timestamp, source)
    suspend fun deleteWaterEntry(id: Long) = repository.deleteWaterEntry(id)
    suspend fun waterGoal(date: LocalDate): WaterGoalUi? = repository.waterGoal(date)
    suspend fun setWaterGoal(date: LocalDate, amountMl: Int): Long = repository.setWaterGoal(date, amountMl)
    suspend fun fastProtocols(): List<FastProtocolUi> = repository.fastProtocols()
    suspend fun activeFast(): FastSessionUi? = repository.activeFast()
    suspend fun fastDayLog(hijriDate: String): FastDayLogEntity? = repository.fastDayLog(hijriDate)
    suspend fun saveFastDayLog(
        hijriDate: String,
        gregorianDate: LocalDate,
        offsetUsed: Int,
        status: String,
        isRamadan: Boolean,
        note: String?,
        updatedAt: Long
    ) = repository.saveFastDayLog(
        hijriDate, gregorianDate, offsetUsed, status, isRamadan, note, updatedAt
    )
    suspend fun setHijriOffset(year: Int, offsetDays: Int) = settingsStore.setHijriOffset(year, offsetDays)
    /** مفتاح شاشة الإعدادات: بيتحفظ في SettingsStore فورًا، مش في حالة الشاشة. */
    fun setShowArabicNames(value: Boolean) {
        viewModelScope.launch { settingsStore.setShowArabicNames(value) }
    }
    suspend fun startFast(protocolId: Long?, startedAt: Long, expectedEnd: Long, date: LocalDate): Long =
        repository.startFast(protocolId, startedAt, expectedEnd, date)
    suspend fun finishFast(id: Long, endedAt: Long, reason: String? = null) =
        repository.finishFast(id, endedAt, reason)

    /** اختيار يوم من تقويم الشهر الحالي بس، ومش في المستقبل. */
    fun selectActivityDate(date: LocalDate) {
        if (date <= LocalDate.now() && YearMonth.from(date) == YearMonth.from(LocalDate.now())) {
            activityDate.value = date
            activityNoteState.value = null
        }
    }

    /** استيراد Huawei: الخطوات/النبض/النوم بيتحفظوا في يومهم زي الوزن. */
    suspend fun saveImportedWellness(
        dateIso: String,
        steps: Int?,
        restingHeartRate: Int?,
        sleepMinutes: Int?
    ): Boolean = repository.saveImportedWellness(dateIso, steps, restingHeartRate, sleepMinutes)

    suspend fun recordSleep(date: LocalDate, minutes: Int) {
        repository.recordSleep(date, minutes)
        activityNoteState.value = "اتسجل وقت النوم لليوم المختار."
        refreshActivityCalendar()
    }

    private fun refreshActivityCalendar() {
        val today = LocalDate.now()
        viewModelScope.launch {
            try {
                activityDaysState.value = repository.activityCalendar(YearMonth.from(today), today)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                activityNoteState.value = "تعذّر تحميل تقويم النشاط."
            }
        }
    }
}
