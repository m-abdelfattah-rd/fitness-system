package com.mohammad.sport.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.mohammad.sport.data.AppDb
import com.mohammad.sport.data.Backup
import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.FoodCatalog
import com.mohammad.sport.data.FoodDatasetEntity
import com.mohammad.sport.data.FoodDatasetUpgrade
import com.mohammad.sport.data.MealEntryEntity
import com.mohammad.sport.data.UsualMealStore
import com.mohammad.sport.data.ProfileEntity
import com.mohammad.sport.data.Seed
import com.mohammad.sport.data.WeightEntryEntity
import com.mohammad.sport.domain.Macros
import com.mohammad.sport.domain.Nutrition
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.Year
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDb.get(app)
    private val ctx = app.applicationContext

    val profileLoad: StateFlow<ProfileLoadState> = db.profileDao().flow()
        .map<ProfileEntity?, ProfileLoadState> { ProfileLoadState.Loaded(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ProfileLoadState.Loading)

    private val usualMealStore = UsualMealStore(ctx, db)
    private val usualCount = MutableStateFlow(runCatching { usualMealStore.count() }.getOrDefault(0))
    val usualMealCount = usualCount.asStateFlow()
    private val usualBusy = MutableStateFlow(false)
    val usualMealBusy = usualBusy.asStateFlow()
    private val usualNote = MutableStateFlow<String?>(null)
    val usualMealNote = usualNote.asStateFlow()

    private val today = MutableStateFlow(LocalDate.now().toEpochDay())
    val todayEpochDay: StateFlow<Long> = today.asStateFlow()

    val meals: StateFlow<List<MealEntryEntity>> = today
        .flatMapLatest { db.mealDao().flowForDay(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val foods: StateFlow<List<FoodEntity>> =
        db.foodDao().flowAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val weights: StateFlow<List<WeightEntryEntity>> =
        db.weightDao().flowAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val foodDataset: StateFlow<FoodDatasetEntity?> = db.foodDatasetDao().flow()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val foodError = MutableStateFlow<String?>(null)
    val foodDatasetError: StateFlow<String?> = foodError.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val legacy = ctx.assets.open("foods_ar.json").bufferedReader().use { Seed.parse(it.readText()) }
                    val catalog = ctx.assets.open("egypt-food-offline.json").bufferedReader().use { FoodCatalog.read(it.readText()) }
                    FoodDatasetUpgrade.install(db, legacy, catalog)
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
            db.profileDao().upsert(ProfileEntity(1, sex, birthYear, heightCm, activity, goal, null))
        }
    }

    fun addMeal(food: FoodEntity, grams: Double, meal: String) {
        viewModelScope.launch {
            val currentDay = LocalDate.now().toEpochDay()
            today.value = currentDay
            db.withTransaction {
                val snapshotId = FoodDatasetUpgrade.snapshot(db.foodDao(), food)
                db.mealDao().insert(
                    MealEntryEntity(
                        id = UUID.randomUUID().toString(),
                        dateEpochDay = currentDay,
                        meal = meal,
                        foodId = food.id,
                        grams = grams,
                        loggedAt = System.currentTimeMillis(),
                        nutritionFoodId = snapshotId
                    )
                )
            }
        }
    }

    fun rememberUsualMeal(day: Long, meal: String) = runUsual {
        usualCount.value = usualMealStore.saveFrom(day, meal)
        "الوجبة اتحفظت في أكلي المعتاد."
    }

    fun addUsualMeal() = runUsual {
        val (day, meal) = usualMealStore.logNow()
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
        viewModelScope.launch { db.mealDao().delete(id) }
    }

    suspend fun saveWeight(entry: WeightEntryEntity) {
        db.weightDao().insert(entry)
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
            val food = byId[entry.nutritionFoodId ?: entry.foodId]
            if (food == null) 0.0 else food.kcal100 * entry.grams / 100.0
        }
    }

    fun weightTrendKgPerWeek(): Double? =
        Nutrition.weightTrendKgPerWeek(weights.value.map { it.dateEpochDay to it.weightKg })

    suspend fun exportJson(): String = db.withTransaction {
        Backup.encode(Backup.build(
            now = System.currentTimeMillis(),
            profile = db.profileDao().get(),
            foods = db.foodDao().all(),
            meals = db.mealDao().all(),
            weights = db.weightDao().all(),
            datasetVersion = db.foodDatasetDao().get()?.version,
            usualMeal = usualMealStore.backupItems()
        ))
    }

    suspend fun importJson(text: String) {
        Backup.restore(db, text, usualMealStore)
        usualCount.value = usualMealStore.count()
    }
}
