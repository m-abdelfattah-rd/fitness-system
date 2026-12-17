package com.mohammad.sport.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mohammad.sport.data.AppDb
import com.mohammad.sport.data.Backup
import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.MealEntryEntity
import com.mohammad.sport.data.ProfileEntity
import com.mohammad.sport.data.Seed
import com.mohammad.sport.data.WeightEntryEntity
import com.mohammad.sport.domain.Macros
import com.mohammad.sport.domain.Nutrition
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

    private val today = MutableStateFlow(LocalDate.now().toEpochDay())
    val todayEpochDay: StateFlow<Long> = today.asStateFlow()

    val meals: StateFlow<List<MealEntryEntity>> = today
        .flatMapLatest { db.mealDao().flowForDay(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val foods: StateFlow<List<FoodEntity>> =
        db.foodDao().flowAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val weights: StateFlow<List<WeightEntryEntity>> =
        db.weightDao().flowAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            if (db.foodDao().count() == 0) {
                runCatching {
                    val text = ctx.assets.open("foods_ar.json").bufferedReader().use { it.readText() }
                    db.foodDao().insertAll(Seed.parse(text))
                }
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
            db.mealDao().insert(
                MealEntryEntity(
                    id = UUID.randomUUID().toString(),
                    dateEpochDay = today.value,
                    meal = meal,
                    foodId = food.id,
                    grams = grams,
                    loggedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteMeal(id: String) {
        viewModelScope.launch { db.mealDao().delete(id) }
    }

    fun saveWeight(entry: WeightEntryEntity) {
        viewModelScope.launch { db.weightDao().insert(entry) }
    }

    fun latestWeightKg(): Double? = weights.value.firstOrNull()?.weightKg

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
            val food = byId[entry.foodId]
            if (food == null) 0.0 else food.kcal100 * entry.grams / 100.0
        }
    }

    fun weightTrendKgPerWeek(): Double? =
        Nutrition.weightTrendKgPerWeek(weights.value.map { it.dateEpochDay to it.weightKg })

    suspend fun exportJson(): String = Backup.encode(
        Backup.build(
            now = System.currentTimeMillis(),
            profile = db.profileDao().get(),
            foods = db.foodDao().all(),
            meals = db.mealDao().all(),
            weights = db.weightDao().all()
        )
    )

    suspend fun importJson(text: String) {
        val file = Backup.decode(text)
        file.profile?.let { db.profileDao().upsert(Backup.toProfile(it)) }
        if (file.foods.isNotEmpty()) {
            db.foodDao().insertAll(file.foods.map { Backup.toFood(it) })
        }
        file.meals.forEach { db.mealDao().insert(Backup.toMeal(it)) }
        file.weights.forEach { db.weightDao().insert(Backup.toWeight(it)) }
    }
}
