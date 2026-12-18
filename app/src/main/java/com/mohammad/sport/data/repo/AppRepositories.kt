package com.mohammad.sport.data.repo

import android.content.Context
import androidx.room.withTransaction
import com.mohammad.sport.data.AppDb
import com.mohammad.sport.data.Backup
import com.mohammad.sport.data.BarcodePendingEntity
import com.mohammad.sport.data.DailyWellnessEntity
import com.mohammad.sport.data.FoodDatasetEntity
import com.mohammad.sport.data.FoodDatasetUpgrade
import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.FoodCatalog
import com.mohammad.sport.data.FastDayLogEntity
import com.mohammad.sport.data.FastSessionEntity
import com.mohammad.sport.data.MealEntryEntity
import com.mohammad.sport.data.OffProductEntity
import com.mohammad.sport.data.ProfileEntity
import com.mohammad.sport.data.RecipeEntity
import com.mohammad.sport.data.RecipeIngredientEntity
import com.mohammad.sport.data.RecipeStepEntity
import com.mohammad.sport.data.SearchCacheEntity
import com.mohammad.sport.data.UsualMealStore
import com.mohammad.sport.data.WaterEntryEntity
import com.mohammad.sport.data.WeightEntryEntity
import com.mohammad.sport.data.WaterGoalEntity
import com.mohammad.sport.data.WorkoutSessionEntity
import com.mohammad.sport.data.WorkoutSetEntity
import com.mohammad.sport.domain.MappedFood
import com.mohammad.sport.domain.Recipe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId
import java.time.YearMonth

class AppRepository(context: Context, private val db: AppDb = AppDb.get(context)) {
    private val usualMeals = UsualMealStore(context.applicationContext, db)
    private val barcodeRepository = BarcodeRepository(db)
    private val foodSearchRepository = FoodSearchRepository(db)
    private val recipeRepository = RecipeRepository(db)
    private val waterRepository = WaterRepository(db)
    private val fastingRepository = FastingRepository(db)
    private val workoutRepository = WorkoutRepository(db)
    private val dailyWellnessRepository = DailyWellnessRepository(db)

    val profile: Flow<ProfileEntity?> = db.profileDao().flow()
    val foods: Flow<List<FoodEntity>> = db.foodDao().flowAll()
    val weights: Flow<List<WeightEntryEntity>> = db.weightDao().flowAll()
    val foodDataset: Flow<FoodDatasetEntity?> = db.foodDatasetDao().flow()

    fun mealsForDay(day: Long): Flow<List<MealEntryEntity>> = db.mealDao().flowForDay(day)

    internal suspend fun installFoodDataset(legacy: List<FoodEntity>, catalog: FoodCatalog) {
        FoodDatasetUpgrade.install(db, legacy, catalog)
    }

    suspend fun saveProfile(profile: ProfileEntity) = db.profileDao().upsert(profile)

    suspend fun addMeal(day: Long, meal: String, food: FoodEntity, grams: Double, loggedAt: Long, id: String) {
        require(grams.isFinite() && grams > 0.0)
        db.withTransaction {
            val snapshotId = FoodDatasetUpgrade.snapshot(db.foodDao(), food)
            db.mealDao().insert(
                MealEntryEntity(
                    id = id,
                    dateEpochDay = day,
                    meal = meal,
                    foodId = food.id,
                    grams = grams,
                    loggedAt = loggedAt,
                    nutritionFoodId = snapshotId
                )
            )
        }
    }

    suspend fun deleteMeal(id: String) = db.mealDao().delete(id)
    suspend fun saveWeight(entry: WeightEntryEntity) = db.weightDao().insert(entry)
    suspend fun usualMealCount(): Int = usualMeals.count()
    suspend fun rememberUsualMeal(day: Long, meal: String): Int = usualMeals.saveFrom(day, meal)

    suspend fun addUsualMeal(): Pair<Long, String> = usualMeals.logNow()

    suspend fun exportJson(): String = db.withTransaction {
        Backup.encode(
            Backup.build(
                now = System.currentTimeMillis(),
                profile = db.profileDao().get(),
                foods = db.foodDao().all(),
                meals = db.mealDao().all(),
                weights = db.weightDao().all(),
                datasetVersion = db.foodDatasetDao().get()?.version,
                usualMeal = usualMeals.backupItems(),
                dailyWellness = db.dailyWellnessDao().all()
            )
        )
    }

    suspend fun importJson(text: String) {
        Backup.restore(db, text, usualMeals)
    }

    suspend fun findBarcode(barcode: String): MappedFood? = barcodeRepository.find(barcode)
    suspend fun saveBarcode(food: MappedFood) = barcodeRepository.save(food)
    suspend fun recordBarcodeMiss(barcode: String) = barcodeRepository.recordMiss(barcode)
    suspend fun searchOfflineFoods(query: String, limit: Int = 20): List<FoodSearchUi> =
        foodSearchRepository.search(query, limit)
    suspend fun saveSearchCache(query: String, source: String, json: String, fetchedAt: Long) =
        foodSearchRepository.cache(query, source, json, fetchedAt)
    suspend fun saveRecipe(
        recipe: Recipe,
        steps: List<String> = emptyList(),
        now: Long = System.currentTimeMillis()
    ): Long =
        recipeRepository.save(recipe, steps, now)
    suspend fun recipes(): List<RecipeDetailsUi> = recipeRepository.all()
    suspend fun recipe(id: Long): RecipeDetailsUi? = recipeRepository.get(id)
    suspend fun logRecipeMeal(
        id: Long,
        servings: Double,
        day: Long,
        meal: String,
        loggedAt: Long,
        mealId: String
    ) = recipeRepository.logServing(id, servings, day, meal, loggedAt, mealId)
    suspend fun deleteRecipe(id: Long) = recipeRepository.delete(id)
    fun waterEntries(date: LocalDate): Flow<List<WaterEntryUi>> = waterRepository.entriesForDate(date)
    suspend fun logWater(amountMl: Int, timestamp: Long, source: String = "quick"): Long =
        waterRepository.log(amountMl, timestamp, source)
    suspend fun deleteWaterEntry(id: Long) = waterRepository.remove(id)
    suspend fun waterGoal(date: LocalDate): WaterGoalUi? = waterRepository.goal(date)
    suspend fun setWaterGoal(date: LocalDate, amountMl: Int): Long = waterRepository.setGoal(date, amountMl)
    suspend fun fastProtocols(): List<FastProtocolUi> = fastingRepository.protocols()
    suspend fun activeFast(): FastSessionUi? = fastingRepository.activeSession()
    suspend fun fastDayLog(hijriDate: String): FastDayLogEntity? = fastingRepository.dayLog(hijriDate)
    suspend fun saveFastDayLog(
        hijriDate: String,
        gregorianDate: LocalDate,
        offsetUsed: Int,
        status: String,
        isRamadan: Boolean,
        note: String?,
        updatedAt: Long
    ) = fastingRepository.recordDay(
        hijriDate, gregorianDate, offsetUsed, status, isRamadan, note, updatedAt
    )
    suspend fun startFast(protocolId: Long?, startedAt: Long, expectedEnd: Long, date: LocalDate): Long =
        fastingRepository.start(protocolId, startedAt, expectedEnd, date)
    suspend fun finishFast(id: Long, endedAt: Long, reason: String? = null) =
        fastingRepository.finish(id, endedAt, reason)
    suspend fun activeWorkout(): WorkoutSessionDetailsUi? = workoutRepository.active()
    suspend fun workoutHistory(): List<WorkoutSessionDetailsUi> = workoutRepository.history()
    suspend fun startWorkout(name: String, startedAt: Long): Long = workoutRepository.start(name, startedAt)
    suspend fun addWorkoutSet(
        sessionId: Long,
        exerciseName: String,
        reps: Int,
        weightKg: Double,
        loggedAt: Long
    ): Long = workoutRepository.addSet(sessionId, exerciseName, reps, weightKg, loggedAt)
    suspend fun finishWorkout(sessionId: Long, endedAt: Long) =
        workoutRepository.finish(sessionId, endedAt)
    fun dailyWellness(date: LocalDate): Flow<DailyWellnessEntity?> =
        dailyWellnessRepository.forDate(date)
    suspend fun recordSleep(date: LocalDate, minutes: Int, updatedAt: Long = System.currentTimeMillis()) =
        dailyWellnessRepository.recordSleep(date, minutes, updatedAt)
    suspend fun recordWalking(date: LocalDate, minutes: Int, updatedAt: Long = System.currentTimeMillis()) =
        dailyWellnessRepository.recordWalking(date, minutes, updatedAt)
    suspend fun recordDailySteps(date: LocalDate, totalSteps: Long, updatedAt: Long = System.currentTimeMillis()) =
        dailyWellnessRepository.recordDailySteps(date, totalSteps, updatedAt)
    suspend fun activityCalendar(month: YearMonth, through: LocalDate = LocalDate.now()): List<ActivityDayUi> =
        dailyWellnessRepository.activityCalendar(month, through)
}

data class FoodSearchUi(
    val name: String,
    val brand: String?,
    val source: String
)

class FoodSearchRepository(private val db: AppDb) {
    suspend fun search(query: String, limit: Int = 20): List<FoodSearchUi> {
        val match = query.trim()
            .split(Regex("\\s+"))
            .map { token -> token.replace(Regex("[^\\p{L}\\p{N}_]"), "") }
            .filter(String::isNotEmpty)
            .joinToString(" ") { "\"$it\"" }
        if (match.isEmpty()) return emptyList()
        val safeLimit = limit.coerceIn(1, 50)
        val off = db.foodSearchDao().searchOff(match, safeLimit).map {
            FoodSearchUi(it.name.orEmpty(), it.brand, "OPEN_FOOD_FACTS")
        }
        val usda = db.foodSearchDao().searchUsda(match, safeLimit).map {
            FoodSearchUi(it.description.orEmpty(), null, "USDA")
        }
        return (off + usda).take(safeLimit)
    }

    suspend fun cached(query: String, source: String): SearchCacheEntity? =
        db.searchCacheDao().get(normalizeQuery(query), source)

    suspend fun cache(query: String, source: String, resultJson: String, fetchedAt: Long) {
        require(query.isNotBlank() && source.isNotBlank() && fetchedAt >= 0L)
        db.searchCacheDao().upsert(
            SearchCacheEntity(
                queryNorm = normalizeQuery(query),
                source = source,
                resultJson = resultJson,
                fetchedAt = fetchedAt
            )
        )
    }

    private fun normalizeQuery(query: String): String =
        query.trim().lowercase().replace(Regex("\\s+"), " ")
}

class BarcodeRepository(private val db: AppDb, private val now: () -> Long = System::currentTimeMillis) {
    suspend fun find(barcode: String): MappedFood? {
        val row = db.offProductDao().get(barcode) ?: return null
        val kcal = row.kcal100g ?: return null
        val name = row.name?.takeIf(String::isNotBlank) ?: return null
        if (!kcal.isFinite() || kcal !in 0.0..900.0) return null
        return MappedFood(
            id = "off:${row.barcode}",
            nameAr = name,
            nameEn = name,
            kcal100 = kcal,
            protein100 = row.protein100g ?: 0.0,
            carbs100 = row.carbs100g ?: 0.0,
            fat100 = row.fat100g ?: 0.0,
            defaultPortionGrams = row.servingWeightG,
            source = row.source,
            barcode = row.barcode,
            sourceLabel = "Open Food Facts (ODbL)",
            kind = "PRODUCT_LABEL"
        )
    }

    suspend fun save(food: MappedFood, fetchedAt: Long = now()) {
        require(
            fetchedAt >= 0L && food.barcode.isNotBlank() && food.nameAr.isNotBlank() &&
                food.kcal100.isFinite() && food.kcal100 in 0.0..900.0
        )
        db.offProductDao().upsert(
            OffProductEntity(
                barcode = food.barcode,
                name = food.nameAr,
                brand = null,
                servingQuantityG = food.defaultPortionGrams,
                kcal100g = food.kcal100,
                protein100g = food.protein100,
                carbs100g = food.carbs100,
                fat100g = food.fat100,
                servingWeightG = food.defaultPortionGrams,
                servingWeightSource = food.defaultPortionGrams?.let { "OPEN_FOOD_FACTS" },
                source = food.source,
                fetchedAt = fetchedAt
            )
        )
        db.barcodePendingDao().delete(food.barcode)
    }

    suspend fun recordMiss(barcode: String) {
        require(barcode.isNotBlank())
        val previous = db.barcodePendingDao().get(barcode)
        val timestamp = now()
        db.barcodePendingDao().upsert(
            BarcodePendingEntity(
                barcode = barcode,
                firstSeenAt = previous?.firstSeenAt ?: timestamp,
                attempts = (previous?.attempts ?: 0) + 1,
                lastTryAt = timestamp
            )
        )
    }
}

data class RecipeIngredientUi(
    val name: String,
    val sourceType: String,
    val sourceId: String?,
    val quantityG: Double,
    val kcal100g: Double?,
    val protein100g: Double?,
    val carbs100g: Double?,
    val fat100g: Double?
)

data class RecipeDetailsUi(
    val id: Long,
    val name: String,
    val servings: Double,
    val totalWeightG: Double?,
    val kcalPerServing: Double?,
    val proteinPerServing: Double?,
    val carbsPerServing: Double?,
    val fatPerServing: Double?,
    val ingredients: List<RecipeIngredientUi>,
    val steps: List<String>
)

class RecipeRepository(private val db: AppDb) {
    suspend fun save(
        recipe: Recipe,
        steps: List<String> = emptyList(),
        now: Long = System.currentTimeMillis()
    ): Long {
        require(now >= 0L && steps.all(String::isNotBlank))
        return db.withTransaction {
            val perServing = recipe.nutritionPerServing
            val recipeId = db.recipeDao().insert(
                RecipeEntity(
                    name = recipe.name,
                    servings = recipe.servings,
                    totalWeightG = recipe.yieldGrams,
                    kcalPerServing = perServing.kcal,
                    proteinPerServing = perServing.proteinG,
                    carbsPerServing = perServing.carbsG,
                    fatPerServing = perServing.fatG,
                    createdAt = now,
                    updatedAt = now
                )
            )
            db.recipeDao().insertIngredients(
                recipe.ingredients.mapIndexed { index, ingredient ->
                    RecipeIngredientEntity(
                        recipeId = recipeId,
                        position = index,
                        name = ingredient.nameSnapshot,
                        sourceType = "FOOD",
                        sourceId = ingredient.foodId,
                        quantityG = ingredient.grams,
                        kcal100g = ingredient.nutritionPer100g.kcal,
                        protein100g = ingredient.nutritionPer100g.proteinG,
                        carbs100g = ingredient.nutritionPer100g.carbsG,
                        fat100g = ingredient.nutritionPer100g.fatG
                    )
                }
            )
            if (steps.isNotEmpty()) {
                db.recipeDao().insertSteps(
                    steps.mapIndexed { index, text ->
                        RecipeStepEntity(recipeId = recipeId, position = index, text = text)
                    }
                )
            }
            recipeId
        }
    }

    suspend fun get(id: Long): RecipeDetailsUi? = db.withTransaction {
        val recipe = db.recipeDao().get(id) ?: return@withTransaction null
        RecipeDetailsUi(
            id = recipe.id,
            name = recipe.name,
            servings = recipe.servings,
            totalWeightG = recipe.totalWeightG,
            kcalPerServing = recipe.kcalPerServing,
            proteinPerServing = recipe.proteinPerServing,
            carbsPerServing = recipe.carbsPerServing,
            fatPerServing = recipe.fatPerServing,
            ingredients = db.recipeDao().ingredients(id).map {
                RecipeIngredientUi(
                    name = it.name,
                    sourceType = it.sourceType,
                    sourceId = it.sourceId,
                    quantityG = it.quantityG,
                    kcal100g = it.kcal100g,
                    protein100g = it.protein100g,
                    carbs100g = it.carbs100g,
                    fat100g = it.fat100g
                )
            },
            steps = db.recipeDao().steps(id).map { it.text }
        )
    }

    suspend fun all(): List<RecipeDetailsUi> =
        db.recipeDao().all().mapNotNull { get(it.id) }

    suspend fun logServing(
        id: Long,
        servings: Double,
        day: Long,
        meal: String,
        loggedAt: Long,
        mealId: String
    ) = db.withTransaction {
        require(servings.isFinite() && servings > 0.0 && loggedAt >= 0L && mealId.isNotBlank())
        val recipe = requireNotNull(db.recipeDao().get(id)) { "Recipe not found" }
        val gramsPerServing = requireNotNull(recipe.totalWeightG) / recipe.servings
        require(gramsPerServing.isFinite() && gramsPerServing > 0.0) { "Recipe weight is missing" }
        val snapshotId = "recipe-snapshot:$id"
        db.foodDao().insertIfAbsent(
            listOf(
                FoodEntity(
                    id = snapshotId,
                    nameAr = recipe.name,
                    kcal100 = requireNotNull(recipe.kcalPerServing) / gramsPerServing * 100.0,
                    protein100 = requireNotNull(recipe.proteinPerServing) / gramsPerServing * 100.0,
                    carbs100 = requireNotNull(recipe.carbsPerServing) / gramsPerServing * 100.0,
                    fat100 = requireNotNull(recipe.fatPerServing) / gramsPerServing * 100.0,
                    source = "RECIPE_SNAPSHOT",
                    kind = "recipe_snapshot",
                    sourceLabel = "وصفة محفوظة"
                )
            )
        )
        db.mealDao().insert(
            MealEntryEntity(
                id = mealId,
                dateEpochDay = day,
                meal = meal,
                foodId = snapshotId,
                grams = gramsPerServing * servings,
                loggedAt = loggedAt,
                nutritionFoodId = snapshotId,
                sourceType = "RECIPE",
                sourceId = id.toString(),
                quantityG = gramsPerServing * servings,
                kcal = recipe.kcalPerServing?.times(servings),
                proteinG = recipe.proteinPerServing?.times(servings),
                carbsG = recipe.carbsPerServing?.times(servings),
                fatG = recipe.fatPerServing?.times(servings)
            )
        )
    }

    suspend fun delete(id: Long) = db.recipeDao().delete(id)
}

class WaterRepository(private val db: AppDb) {
    fun entriesForDate(date: LocalDate): Flow<List<WaterEntryUi>> =
        db.waterDao().flowForDate(date.toString()).map { rows ->
            rows.map { WaterEntryUi(it.id, it.localDate, it.ts, it.amountMl, it.source) }
        }

    suspend fun log(amountMl: Int, timestamp: Long, source: String = "quick"): Long {
        require(amountMl in 10..2000 && timestamp >= 0L && source.isNotBlank())
        val localDate = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
        return db.waterDao().insert(
            WaterEntryEntity(ts = timestamp, localDate = localDate.toString(), amountMl = amountMl, source = source)
        )
    }

    suspend fun remove(id: Long) = db.waterDao().delete(id)

    suspend fun goal(date: LocalDate): WaterGoalUi? = db.waterDao().goalForDate(date.toString())?.let {
        WaterGoalUi(it.id, it.goalMl, it.effectiveFrom)
    }

    suspend fun setGoal(date: LocalDate, goalMl: Int): Long {
        require(goalMl in 500..6_000 && goalMl % 250 == 0)
        return db.waterDao().insertGoal(WaterGoalEntity(goalMl = goalMl, effectiveFrom = date.toString()))
    }
}

class FastingRepository(private val db: AppDb) {
    suspend fun protocols(): List<FastProtocolUi> = db.fastProtocolDao().all().map {
        FastProtocolUi(it.id, it.name, it.fastHours, it.eatHours, it.startLocal, it.isActive != 0)
    }

    suspend fun activeSession(): FastSessionUi? = db.fastSessionDao().active()?.toUi()

    suspend fun start(
        protocolId: Long?,
        startedAt: Long,
        expectedEnd: Long,
        localDate: LocalDate
    ): Long {
        require(startedAt >= 0L && expectedEnd > startedAt)
        return db.withTransaction {
            check(db.fastSessionDao().active() == null) { "A fasting session is already active" }
            if (protocolId != null) {
                require(db.fastProtocolDao().get(protocolId) != null) { "Unknown fasting protocol" }
            }
            db.fastSessionDao().insert(
                FastSessionEntity(
                    protocolId = protocolId,
                    startedAt = startedAt,
                    expectedEnd = expectedEnd,
                    status = "active",
                    localDate = localDate.toString()
                )
            )
        }
    }

    suspend fun finish(id: Long, endedAt: Long, reason: String? = null) {
        db.withTransaction {
            val active = requireNotNull(db.fastSessionDao().active()) { "No active fasting session" }
            require(active.id == id) { "Session is not active" }
            require(endedAt >= active.startedAt) { "End precedes session start" }
            val status = if (endedAt >= active.expectedEnd) "completed" else "ended_early"
            check(db.fastSessionDao().finish(id, endedAt, status, reason) == 1) {
                "Fasting session was not updated"
            }
        }
    }

    suspend fun recordDay(
        hijriDate: String,
        gregorianDate: LocalDate,
        offsetUsed: Int,
        status: String,
        isRamadan: Boolean,
        note: String?,
        updatedAt: Long
    ) {
        require(offsetUsed in -2..2 && status in setOf("fasted", "not_fasted", "makeup", "planned"))
        db.fastDayLogDao().upsert(
            FastDayLogEntity(
                hijriDate = hijriDate,
                gregorianDate = gregorianDate.toString(),
                offsetUsed = offsetUsed,
                status = status,
                isRamadan = if (isRamadan) 1 else 0,
                note = note?.takeIf(String::isNotBlank),
                updatedAt = updatedAt
            )
        )
    }
    suspend fun dayLog(hijriDate: String): FastDayLogEntity? = db.fastDayLogDao().get(hijriDate)

    private fun FastSessionEntity.toUi() = FastSessionUi(
        id = id,
        protocolId = protocolId,
        startedAt = startedAt,
        expectedEnd = expectedEnd,
        endedAt = endedAt,
        status = status,
        endReason = endReason,
        localDate = localDate
    )
}

data class WorkoutSessionDetailsUi(
    val id: Long,
    val name: String,
    val startedAt: Long,
    val endedAt: Long?,
    val status: String,
    val sets: List<WorkoutSetEntity>
)

class WorkoutRepository(private val db: AppDb) {
    suspend fun active(): WorkoutSessionDetailsUi? {
        val session = db.workoutSessionDao().active() ?: return null
        return details(session)
    }

    suspend fun history(): List<WorkoutSessionDetailsUi> {
        val sessions = db.workoutSessionDao().all()
        val result = mutableListOf<WorkoutSessionDetailsUi>()
        for (session in sessions) result += details(session)
        return result
    }

    suspend fun start(name: String, startedAt: Long): Long {
        require(name.isNotBlank() && startedAt >= 0L)
        return db.withTransaction {
            check(db.workoutSessionDao().active() == null) { "A gym session is already active" }
            db.workoutSessionDao().insert(
                WorkoutSessionEntity(name = name.trim(), startedAt = startedAt, status = "active")
            )
        }
    }

    suspend fun addSet(
        sessionId: Long,
        exerciseName: String,
        reps: Int,
        weightKg: Double,
        loggedAt: Long
    ): Long {
        require(exerciseName.isNotBlank() && reps in 1..1000 && weightKg.isFinite() && weightKg >= 0.0 && loggedAt >= 0L)
        return db.withTransaction {
            val active = requireNotNull(db.workoutSessionDao().active()) { "No active gym session" }
            require(active.id == sessionId) { "Gym session is no longer active" }
            val name = exerciseName.trim()
            val setNumber = db.workoutSetDao().countForExercise(sessionId, name) + 1
            db.workoutSetDao().insert(
                WorkoutSetEntity(
                    sessionId = sessionId,
                    exerciseName = name,
                    setNumber = setNumber,
                    reps = reps,
                    weightKg = weightKg,
                    loggedAt = loggedAt
                )
            )
        }
    }

    suspend fun finish(sessionId: Long, endedAt: Long) {
        require(endedAt >= 0L)
        db.withTransaction {
            val active = requireNotNull(db.workoutSessionDao().active()) { "No active gym session" }
            require(active.id == sessionId && endedAt >= active.startedAt) { "Invalid gym session end" }
            check(db.workoutSessionDao().finish(sessionId, endedAt) == 1) { "Gym session could not be finished" }
        }
    }

    private suspend fun details(session: WorkoutSessionEntity) = WorkoutSessionDetailsUi(
        id = session.id,
        name = session.name,
        startedAt = session.startedAt,
        endedAt = session.endedAt,
        status = session.status,
        sets = db.workoutSetDao().forSession(session.id)
    )
}

data class ActivityDayUi(
    val date: LocalDate,
    val activities: List<String>
)

class DailyWellnessRepository(private val db: AppDb) {
    fun forDate(date: LocalDate): Flow<DailyWellnessEntity?> =
        db.dailyWellnessDao().flowForDate(date.toString())

    suspend fun recordSleep(date: LocalDate, minutes: Int, updatedAt: Long) {
        require(minutes in 1..(24 * 60))
        update(date, updatedAt) { it.copy(sleepMinutes = minutes) }
    }

    suspend fun recordWalking(date: LocalDate, minutes: Int, updatedAt: Long) {
        require(minutes in 1..(24 * 60))
        update(date, updatedAt) { it.copy(walkMinutes = minutes) }
    }

    suspend fun recordDailySteps(date: LocalDate, totalSteps: Long, updatedAt: Long) {
        require(totalSteps in 0..200_000L)
        update(date, updatedAt) { it.copy(steps = maxOf(it.steps ?: 0L, totalSteps)) }
    }

    suspend fun activityCalendar(month: YearMonth, through: LocalDate): List<ActivityDayUi> {
        require(YearMonth.from(through) == month)
        val firstDay = month.atDay(1)
        val start = firstDay.toEpochDay()
        val end = through.toEpochDay()
        val startDate = firstDay.toString()
        val endDate = through.toString()
        val mealDays = db.mealDao().daysWithMeals(start, end).map { LocalDate.ofEpochDay(it) }.toSet()
        val waterDays = db.waterDao().datesWithEntries(startDate, endDate).toSet()
        val fastingDays = (
            db.fastSessionDao().datesWithSessions(startDate, endDate) +
                db.fastDayLogDao().datesWithLogs(startDate, endDate)
            ).toSet()
        val zone = ZoneId.systemDefault()
        val workoutStart = firstDay.atStartOfDay(zone).toInstant().toEpochMilli()
        val workoutEnd = through.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val workoutDays = db.workoutSessionDao().startTimesBetween(workoutStart, workoutEnd)
            .map { java.time.Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
            .toSet()
        val wellnessByDate = db.dailyWellnessDao().forRange(startDate, endDate).associateBy { it.localDate }

        return (1..through.dayOfMonth).map { dayOfMonth ->
            val date = month.atDay(dayOfMonth)
            val wellness = wellnessByDate[date.toString()]
            val activities = buildList {
                if (date in mealDays) add("أكل")
                if (date.toString() in waterDays) add("مياه")
                if (date.toString() in fastingDays) add("صيام")
                if (date in workoutDays) add("جيم")
                if (wellness?.sleepMinutes != null) add("نوم")
                if (wellness?.walkMinutes != null || wellness?.steps != null) add("مشي")
            }
            ActivityDayUi(date, activities)
        }
    }

    private suspend fun update(
        date: LocalDate,
        updatedAt: Long,
        change: (DailyWellnessEntity) -> DailyWellnessEntity
    ) {
        require(updatedAt >= 0L)
        db.withTransaction {
            val current = db.dailyWellnessDao().getForDate(date.toString())
                ?: DailyWellnessEntity(localDate = date.toString(), updatedAt = updatedAt)
            db.dailyWellnessDao().upsert(change(current).copy(updatedAt = updatedAt))
        }
    }
}

data class WaterEntryUi(
    val id: Long,
    val localDate: String,
    val timestamp: Long,
    val amountMl: Int,
    val source: String
)

data class WaterGoalUi(
    val id: Long,
    val goalMl: Int,
    val effectiveFrom: String
)

data class FastProtocolUi(
    val id: Long,
    val name: String,
    val fastHours: Double,
    val eatHours: Double,
    val startLocal: String,
    val active: Boolean
)

data class FastSessionUi(
    val id: Long,
    val protocolId: Long?,
    val startedAt: Long,
    val expectedEnd: Long,
    val endedAt: Long?,
    val status: String,
    val endReason: String?,
    val localDate: String
)
