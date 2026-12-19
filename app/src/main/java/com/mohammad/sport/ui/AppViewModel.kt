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
import com.mohammad.sport.data.repo.ActivityDayUi
import com.mohammad.sport.data.DailyWellnessEntity
import com.mohammad.sport.data.WeightEntryEntity
import com.mohammad.sport.data.repo.AppRepository
import com.mohammad.sport.data.repo.FastSessionUi
import com.mohammad.sport.data.repo.FastProtocolUi
import com.mohammad.sport.data.repo.FoodSearchUi
import com.mohammad.sport.data.repo.RecipeDetailsUi
import com.mohammad.sport.data.repo.WaterEntryUi
import com.mohammad.sport.data.repo.WaterGoalUi
import com.mohammad.sport.data.repo.WorkoutSessionDetailsUi
import com.mohammad.sport.domain.AssistantSnapshot
import com.mohammad.sport.domain.Macros
import com.mohammad.sport.domain.MappedFood
import com.mohammad.sport.domain.Nutrition
import com.mohammad.sport.domain.Recipe
import com.mohammad.sport.domain.WaterGoal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.Year
import java.time.ZoneId
import java.time.temporal.ChronoUnit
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
    val todayEpochDay: StateFlow<Long> = today.asStateFlow()

    private val activityDate = MutableStateFlow(LocalDate.now())
    val selectedActivityDate: StateFlow<LocalDate> = activityDate.asStateFlow()
    val selectedDailyWellness: StateFlow<DailyWellnessEntity?> = activityDate
        .flatMapLatest { repository.dailyWellness(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val activityDaysState = MutableStateFlow<List<ActivityDayUi>>(emptyList())
    val activityDays: StateFlow<List<ActivityDayUi>> = activityDaysState.asStateFlow()
    private val activityNoteState = MutableStateFlow<String?>(null)
    val activityNote: StateFlow<String?> = activityNoteState.asStateFlow()

    val meals: StateFlow<List<MealEntryEntity>> = today
        .flatMapLatest { repository.mealsForDay(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val foods: StateFlow<List<FoodEntity>> =
        repository.foods.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val weights: StateFlow<List<WeightEntryEntity>> =
        repository.weights.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val foodDataset: StateFlow<FoodDatasetEntity?> = repository.foodDataset
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val foodError = MutableStateFlow<String?>(null)
    val foodDatasetError: StateFlow<String?> = foodError.asStateFlow()

    // Assistant reads only the user's recorded data; null fields mean not recorded.
    private val assistantState = MutableStateFlow(AssistantSnapshot())
    val assistantSnapshot: StateFlow<AssistantSnapshot> = assistantState.asStateFlow()
    private var assistantJob: Job? = null

    init {
        // Rebuild when food/profile/weight data changes. Water and workouts are
        // one-shot repository reads, refreshed here and via refreshAssistantSnapshot().
        viewModelScope.launch {
            combine(profileLoad, meals, foods, weights) { _, _, _, _ -> Unit }
                .collect { refreshAssistantSnapshot() }
        }
        refreshActivityCalendar()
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
        }
    }

    fun rememberUsualMeal(day: Long, meal: String) = runUsual {
        usualCount.value = repository.rememberUsualMeal(day, meal)
        "الوجبة اتحفظت في أكلي المعتاد."
    }

    fun addUsualMeal() = runUsual {
        val (day, meal) = repository.addUsualMeal()
        today.value = day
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
        viewModelScope.launch { repository.deleteMeal(id) }
    }

    suspend fun saveWeight(entry: WeightEntryEntity) {
        repository.saveWeight(entry)
    }

    fun latestWeightKg(): Double? = weights.value.firstOrNull()?.weightKg

    fun computedTarget(p: ProfileEntity, weightKg: Double): Pair<Int, Macros> {
        val age = Year.now().value - p.birthYear
        require(age in 12..90) { "Profile age is outside the supported range" }
        require(p.heightCm.isFinite() && p.heightCm > 0.0) { "Profile height must be positive" }
        require(weightKg.isFinite() && weightKg > 0.0) { "Weight must be positive" }
        val bmr = Nutrition.bmrMifflin(p.sex, weightKg, p.heightCm, age)
        val tdee = Nutrition.tdee(bmr, p.activity)
        val target = p.targetKcalOverride?.toDouble() ?: Nutrition.baseTargetKcal(tdee, p.goal)
        require(target.isFinite() && target > 0.0) { "Calorie target must be positive" }
        return target.toInt() to Nutrition.macros(target, weightKg, p.goal)
    }

    fun consumedToday(): Double {
        val byId = foods.value.associateBy { it.id }
        return meals.value.sumOf { entry ->
            // Unknown recipe kcal contributes nothing and is flagged via hasUnknownKcalToday().
            if (entry.sourceType == "RECIPE") return@sumOf if (entry.kcal == null) 0.0 else entry.kcal
            val food = byId[entry.nutritionFoodId ?: entry.foodId]
            if (food == null) 0.0 else food.kcal100 * entry.grams / 100.0
        }
    }

    fun hasUnknownKcalToday(): Boolean =
        meals.value.any { it.sourceType == "RECIPE" && it.kcal == null }

    /** Call when the Assistant route opens so water/workout reads are current. */
    fun refreshAssistantSnapshot() {
        assistantJob?.cancel()
        assistantJob = viewModelScope.launch {
            try {
                assistantState.value = buildAssistantSnapshot()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Keep the last snapshot; never replace recorded data with invented values.
            }
        }
    }

    private suspend fun buildAssistantSnapshot(): AssistantSnapshot {
        val todayDate = LocalDate.now()
        today.value = todayDate.toEpochDay()
        val byId = foods.value.associateBy { it.id }
        var consumed = 0.0
        var protein = 0.0
        var carbs = 0.0
        var fat = 0.0
        var incomplete = false
        for (entry in meals.value) {
            if (entry.sourceType == "RECIPE") {
                if (entry.kcal == null) incomplete = true else consumed += entry.kcal
                protein += entry.proteinG ?: 0.0
                carbs += entry.carbsG ?: 0.0
                fat += entry.fatG ?: 0.0
                continue
            }
            val food = byId[entry.nutritionFoodId ?: entry.foodId]
            if (food == null) {
                incomplete = true
                continue
            }
            val factor = entry.grams / 100.0
            consumed += food.kcal100 * factor
            protein += food.protein100 * factor
            carbs += food.carbs100 * factor
            fat += food.fat100 * factor
        }
        val hasMeals = meals.value.isNotEmpty()
        val profile = (profileLoad.value as? ProfileLoadState.Loaded)?.profile
        val latestWeight = latestWeightKg()
        val target = if (profile != null && latestWeight != null) {
            runCatching { computedTarget(profile, latestWeight) }.getOrNull()
        } else null
        val waterEntries = repository.waterEntries(todayDate).first()
        val savedWaterGoal = repository.waterGoal(todayDate)?.goalMl
        val lastWorkout = repository.workoutHistory().maxByOrNull { it.startedAt }
        val workoutDate = lastWorkout?.let {
            Instant.ofEpochMilli(it.startedAt).atZone(ZoneId.systemDefault()).toLocalDate()
        }
        return AssistantSnapshot(
            consumedKcal = if (hasMeals) consumed.toInt() else null,
            targetKcal = target?.first,
            proteinG = if (hasMeals) protein.toInt() else null,
            carbsG = if (hasMeals) carbs.toInt() else null,
            fatG = if (hasMeals) fat.toInt() else null,
            targetProteinG = target?.second?.proteinG?.toInt(),
            waterMl = if (waterEntries.isEmpty()) null else waterEntries.sumOf { it.amountMl },
            waterGoalMl = WaterGoal.resolveGoalMl(savedWaterGoal, latestWeight),
            weightHistoryKg = weights.value.sortedBy { it.dateEpochDay }.map { it.weightKg },
            lastWorkoutLabel = lastWorkout?.name?.takeIf { it.isNotBlank() },
            lastWorkoutDaysAgo = workoutDate?.let {
                ChronoUnit.DAYS.between(it, todayDate).toInt().coerceAtLeast(0)
            },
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
    suspend fun recipes(): List<RecipeDetailsUi> = repository.recipes()
    suspend fun recipe(id: Long): RecipeDetailsUi? = repository.recipe(id)
    suspend fun logRecipeMeal(id: Long, servings: Double, meal: String) {
        val currentDay = LocalDate.now().toEpochDay()
        repository.logRecipeMeal(
            id = id,
            servings = servings,
            day = currentDay,
            meal = meal,
            loggedAt = System.currentTimeMillis(),
            mealId = UUID.randomUUID().toString()
        )
        today.value = currentDay
    }
    suspend fun deleteRecipe(id: Long) = repository.deleteRecipe(id)
    fun waterEntries(date: LocalDate): Flow<List<WaterEntryUi>> = repository.waterEntries(date)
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
    suspend fun startFast(protocolId: Long?, startedAt: Long, expectedEnd: Long, date: LocalDate): Long =
        repository.startFast(protocolId, startedAt, expectedEnd, date)
    suspend fun finishFast(id: Long, endedAt: Long, reason: String? = null) =
        repository.finishFast(id, endedAt, reason)
    suspend fun activeWorkout(): WorkoutSessionDetailsUi? = repository.activeWorkout()
    suspend fun workoutHistory(): List<WorkoutSessionDetailsUi> = repository.workoutHistory()
    suspend fun startWorkout(name: String, startedAt: Long): Long =
        repository.startWorkout(name, startedAt)
    suspend fun addWorkoutSet(
        sessionId: Long,
        exerciseName: String,
        reps: Int,
        weightKg: Double,
        loggedAt: Long
    ): Long = repository.addWorkoutSet(sessionId, exerciseName, reps, weightKg, loggedAt)
    suspend fun finishWorkout(sessionId: Long, endedAt: Long) =
        repository.finishWorkout(sessionId, endedAt)

    fun selectActivityDate(date: LocalDate) {
        if (date <= LocalDate.now() && YearMonth.from(date) == YearMonth.from(LocalDate.now())) {
            activityDate.value = date
            activityNoteState.value = null
        }
    }

    suspend fun recordSleep(date: LocalDate, minutes: Int) {
        repository.recordSleep(date, minutes)
        activityNoteState.value = "اتسجل وقت النوم لليوم المختار."
        refreshActivityCalendar()
    }

    suspend fun recordWalking(date: LocalDate, minutes: Int) {
        repository.recordWalking(date, minutes)
        activityNoteState.value = "اتسجل وقت المشي لليوم المختار."
        refreshActivityCalendar()
    }

    private fun refreshActivityCalendar() {
        val today = LocalDate.now()
        viewModelScope.launch {
            try {
                activityDaysState.value = repository.activityCalendar(YearMonth.from(today), today)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                activityNoteState.value = "تعذّر تحميل تقويم النشاط."
            }
        }
    }
}
