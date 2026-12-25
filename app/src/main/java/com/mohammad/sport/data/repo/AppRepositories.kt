package com.mohammad.sport.data.repo

import android.content.Context
import androidx.room.withTransaction
import com.mohammad.sport.data.AppDb
import com.mohammad.sport.data.Backup
import com.mohammad.sport.data.BarcodePendingEntity
import com.mohammad.sport.data.FoodDatasetEntity
import com.mohammad.sport.data.FoodDatasetUpgrade
import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.FoodCatalog
import com.mohammad.sport.data.FastDayLogEntity
import com.mohammad.sport.data.FastSessionEntity
import com.mohammad.sport.data.HttpUrlTransport
import com.mohammad.sport.data.MealEntryEntity
import com.mohammad.sport.data.OffProductEntity
import com.mohammad.sport.data.OffSearchRefresh
import com.mohammad.sport.data.OffSearchRepository
import com.mohammad.sport.data.ProfileEntity
import com.mohammad.sport.data.RecipeEntity
import com.mohammad.sport.data.RecipeIngredientEntity
import com.mohammad.sport.data.RecipeStepEntity
import com.mohammad.sport.data.SearchCacheEntity
import com.mohammad.sport.data.SettingsDto
import com.mohammad.sport.data.SettingsStore
import com.mohammad.sport.data.UsualMealStore
import com.mohammad.sport.data.WaterEntryEntity
import com.mohammad.sport.data.WeightEntryEntity
import com.mohammad.sport.data.WaterGoalEntity
import com.mohammad.sport.data.entity.DailyWellnessEntity
import com.mohammad.sport.data.entity.WorkoutEntity
import com.mohammad.sport.domain.CalorieEngine
import com.mohammad.sport.domain.ExerciseCalories
import com.mohammad.sport.domain.FoodHit
import com.mohammad.sport.domain.MappedFood
import com.mohammad.sport.domain.Recipe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.Instant
import java.time.Year
import java.time.YearMonth
import java.time.ZoneId
import java.util.UUID

const val USER_COPY_SOURCE = "USER_COPY"

/** صف واحد في التعديل الجماعي (#208): صنف وقيمه الجديدة لكل 100 جم، والاسم عشان رسالة الغلط. */
data class BulkFoodNutritionEdit(
    val id: String,
    val name: String,
    val kcal100: Double,
    val protein100: Double,
    val carbs100: Double,
    val fat100: Double
)

/**
 * نتيجة حفظ جماعي: يا إما كل الصفوف اتكتبت ([savedIds] بمعرّف الصف المستخدم
 * لكل صف بنفس الترتيب) يا إما ولا صف اتكتب و[errors] فيها سبب كل صف غلط
 * بمعرّفه واسمه.
 */
data class BulkFoodNutritionResult(
    val savedIds: List<String>,
    val errors: Map<String, String>
)

class AppRepository(context: Context, private val db: AppDb = AppDb.get(context)) {
    private val usualMeals = UsualMealStore(context.applicationContext, db)
    private val settings = SettingsStore.get(context.applicationContext)
    private val barcodeRepository = BarcodeRepository(db)
    private val foodSearchRepository = FoodSearchRepository(db)
    private val offSearchRepository = OffSearchRepository(db, HttpUrlTransport())
    private val recipeRepository = RecipeRepository(db)
    private val waterRepository = WaterRepository(db)
    private val fastingRepository = FastingRepository(db)
    private val workoutRepository = WorkoutRepository(db)
    private val dailyWellnessRepository = DailyWellnessRepository(db)
    private val gymRepository = GymRepository(db)

    val profile: Flow<ProfileEntity?> = db.profileDao().flow()
    val foods: Flow<List<FoodEntity>> = db.foodDao().flowAll()
    val weights: Flow<List<WeightEntryEntity>> = db.weightDao().flowAll()
    val foodDataset: Flow<FoodDatasetEntity?> = db.foodDatasetDao().flow()

    fun mealsForDay(day: Long): Flow<List<MealEntryEntity>> = db.mealDao().flowForDay(day)

    /** عدد الأيام اللي فيها أكل مسجل، بيتحرك لوحده لما يتسجل أو يتمسح أكل. */
    fun loggedDays(): Flow<Int> = db.mealDao().flowLoggedDays()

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

    /**
     * تعديل سطر مسجل: الوزن والوجبة. بيرجع false لو السطر مش موجود.
     * القيم الغذائية المثبتة (nutritionFoodId) بتفضل زي ما هي، فالتاريخ ما بيتغيّرش.
     */
    suspend fun updateMeal(id: String, grams: Double, meal: String): Boolean {
        require(grams.isFinite() && grams > 0.0) { "grams must be a finite positive number" }
        return db.mealDao().updateGramsAndMeal(id, grams, meal) == 1
    }

    /**
     * "عدّل القيم، ونسختي تفضل" (#202): تعديل صنف كتالوج/OFF/باركود ما بيكتبش
     * على الصف الأصلي أبدًا — بيكتب نسخة USER_COPY واحدة بمعرّف جديد مربوطة
     * بالأصل (copyOfId)، والأصل يفضل زي ما هو بالحرف. تعديل النسخة نفسها أو
     * صنف يدوي بيحدّث الصف نفسه. الوجبات المسجلة بتحتفظ بلقطة قيمها
     * (nutritionFoodId)، فالماضي ما بيتغيّرش.
     * بيرجع معرّف الصف اللي المفروض يُستخدم بعد التصحيح (النسخة أو نفس
     * المعرّف لليدوي/النسخة)، أو null لو الصنف مش موجود — عشان الفورم
     * يسجّل الوجبة بالقيم المصححة مش بالأصل القديم.
     */
    suspend fun updateFoodNutrition(
        id: String,
        kcal100: Double,
        protein100: Double,
        carbs100: Double,
        fat100: Double
    ): String? {
        require(kcal100.isFinite() && kcal100 > 0.0 && kcal100 <= 900.0) {
            "kcal per 100 g must be between 0 and 900"
        }
        for (macro in listOf(protein100, carbs100, fat100)) {
            require(macro.isFinite() && macro >= 0.0 && macro <= 100.0) {
                "each macro must be between 0 and 100 g per 100 g"
            }
        }
        val dao = db.foodDao()
        val row = dao.getById(id)
        if (row == null) {
            // صنف باركود/OFF لسه مش صف في food: النسخة تتربط بمعرّفه off:<barcode>
            // وصف OFF الأصلي في off_product ما بيتلمسش.
            dao.userCopyOf(id)?.let { existing ->
                dao.insertAll(listOf(existing.copy(
                    kcal100 = kcal100, protein100 = protein100,
                    carbs100 = carbs100, fat100 = fat100
                )))
                return existing.id
            }
            val mapped = barcodeRepository.find(id.removePrefix("off:")) ?: return null
            if (mapped.id != id) return null
            val copy = FoodEntity(
                id = "user-copy:$id",
                nameAr = mapped.nameAr,
                nameEn = mapped.nameEn,
                kcal100 = kcal100,
                protein100 = protein100,
                carbs100 = carbs100,
                fat100 = fat100,
                defaultPortionGrams = mapped.defaultPortionGrams,
                source = USER_COPY_SOURCE,
                barcode = mapped.barcode,
                kind = mapped.kind,
                sourceLabel = "نسختي",
                copyOfId = id
            )
            dao.insertAll(listOf(copy))
            return copy.id
        }
        if (row.source == USER_COPY_SOURCE || row.source == "MANUAL") {
            return if (dao.updateNutrition(id, kcal100, protein100, carbs100, fat100) == 1) id else null
        }
        // كتالوج/مصدر خارجي: ممنوع تعديل الأصل؛ نسخة واحدة ثابتة المعرّف لكل أصل.
        val existing = dao.userCopyOf(id)
        val copy = (existing ?: row.copy(
            id = "user-copy:$id",
            source = USER_COPY_SOURCE,
            sourceLabel = "نسختي",
            copyOfId = id
        )).copy(
            kcal100 = kcal100,
            protein100 = protein100,
            carbs100 = carbs100,
            fat100 = fat100
        )
        dao.insertAll(listOf(copy))
        return copy.id
    }

    /**
     * تعديل جماعي لقيم كذا صنف في حفظ واحد (#208)، عبر نفس مسار التصحيح
     * [updateFoodNutrition]: كتالوج/OFF/باركود ← نسخة USER_COPY مربوطة والأصل
     * ثابت، وMANUAL/نسخة ← تحديث في مكانه. كل الصفوف بتتفحص الأول (القيم
     * ووجود الصنف)؛ أي صف غلط يمنع الحفظ كله ومفيش أي كتابة، والسبب راجع
     * باسم الصنف عشان يتعرض تحت صفه. الكتابة نفسها في معاملة واحدة.
     */
    suspend fun bulkUpdateFoodNutrition(
        edits: List<BulkFoodNutritionEdit>
    ): BulkFoodNutritionResult {
        val dao = db.foodDao()
        val errors = linkedMapOf<String, String>()
        for (edit in edits) {
            val reason = when {
                !edit.kcal100.isFinite() || edit.kcal100 <= 0.0 || edit.kcal100 > 900.0 ->
                    "اكتب سعرات لكل 100 جم بين 1 و900."
                listOf(edit.protein100, edit.carbs100, edit.fat100)
                    .any { !it.isFinite() || it < 0.0 || it > 100.0 } ->
                    "اكتب بروتين وكارب ودهون لكل 100 جم بين 0 و100."
                dao.getById(edit.id) == null && dao.userCopyOf(edit.id) == null &&
                    barcodeRepository.find(edit.id.removePrefix("off:"))?.id != edit.id ->
                    "الصنف ده مش موجود."
                else -> null
            }
            if (reason != null) errors[edit.id] = "«${edit.name}»: $reason"
        }
        if (errors.isNotEmpty()) return BulkFoodNutritionResult(emptyList(), errors)
        val savedIds = db.withTransaction {
            edits.map { edit ->
                // الفحص اللي فوق ضمن وجود كل صنف، فالمعرّف الراجع مش null.
                updateFoodNutrition(
                    id = edit.id,
                    kcal100 = edit.kcal100,
                    protein100 = edit.protein100,
                    carbs100 = edit.carbs100,
                    fat100 = edit.fat100
                )!!
            }
        }
        return BulkFoodNutritionResult(savedIds, emptyMap())
    }

    /** صنف جديد من إدخال المستخدم: صف MANUAL بمعرّف جديد، من غير تغيير schema. */
    suspend fun createManualFood(
        nameAr: String,
        kcal100: Double,
        protein100: Double,
        carbs100: Double,
        fat100: Double,
        defaultPortionGrams: Double? = null,
        portionLabel: String? = null
    ): FoodEntity {
        val cleanName = nameAr.trim()
        require(cleanName.isNotEmpty()) { "food name must not be blank" }
        require(kcal100.isFinite() && kcal100 > 0.0 && kcal100 <= 900.0) {
            "kcal per 100 g must be between 0 and 900"
        }
        for (macro in listOf(protein100, carbs100, fat100)) {
            require(macro.isFinite() && macro >= 0.0 && macro <= 100.0) {
                "each macro must be between 0 and 100 g per 100 g"
            }
        }
        require(defaultPortionGrams == null ||
            (defaultPortionGrams.isFinite() && defaultPortionGrams > 0.0 && defaultPortionGrams <= 5000.0)) {
            "portion grams must be positive"
        }
        val food = FoodEntity(
            id = "manual:" + UUID.randomUUID().toString(),
            nameAr = cleanName,
            kcal100 = kcal100,
            protein100 = protein100,
            carbs100 = carbs100,
            fat100 = fat100,
            defaultPortionGrams = defaultPortionGrams,
            portionLabel = portionLabel?.trim()?.takeIf { it.isNotEmpty() },
            source = "MANUAL",
            sourceLabel = "إدخال يدوي"
        )
        db.foodDao().insertAll(listOf(food))
        return food
    }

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
                tables = Backup.exportTables(db.openHelper.readableDatabase),
                settings = settings.snapshot().let {
                    SettingsDto(it.showArabicNames, it.hijriYearOffsets)
                }
            )
        )
    }

    suspend fun importJson(text: String) {
        Backup.restore(db, text, usualMeals, settings)
    }

    suspend fun findBarcode(barcode: String): MappedFood? = barcodeRepository.find(barcode)
    suspend fun saveBarcode(food: MappedFood) = barcodeRepository.save(food)
    suspend fun recordBarcodeMiss(barcode: String) = barcodeRepository.recordMiss(barcode)
    suspend fun searchOfflineFoods(query: String, limit: Int = 20): List<FoodSearchUi> =
        foodSearchRepository.search(query, limit)

    /** بحث أونلاين (Open Food Facts) بالكاش المحلي أولاً، وبيشتغل من غير نت بالكاش. */
    suspend fun searchOnlineFoods(query: String, limit: Int = 20, allowNetwork: Boolean = true): List<FoodHit> =
        offSearchRepository.search(query, limit, allowNetwork)

    /** بحث صريح من المستخدم: بيحدّث الكاش ويرجّع الحالة (نتايج جديدة / محدود / أوفلاين). */
    suspend fun refreshOnlineFoods(query: String, limit: Int = 20): OffSearchRefresh =
        offSearchRepository.refresh(query, limit)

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

    fun burnedToday(date: LocalDate): Flow<BurnedToday> = workoutRepository.burnedToday(date)

    /**
     * The day's eaten totals, computed by [CalorieEngine.dayTotals]: a meal entry's own stored
     * columns first, then its nutrition snapshot, and the live food row only when no snapshot was
     * recorded. An entry that resolves to nothing is counted in
     * [CalorieEngine.DayTotals.entriesWithMissingValues], never silently added as zero. A day with
     * no entries returns all-zero totals with `entriesCounted = 0`.
     */
    fun dayNutrition(day: Long): Flow<CalorieEngine.DayTotals> =
        mealsForDay(day).map { entries ->
            val foods = db.foodDao().all().associateBy { it.id }
            CalorieEngine.dayTotals(entries) { foodId -> foods[foodId] }
        }

    suspend fun logWorkout(
        exerciseId: String,
        catalogCategory: String,
        level: ExerciseCalories.Level,
        durationMinutes: Double,
        date: LocalDate,
        now: Long
    ): String = workoutRepository.log(exerciseId, catalogCategory, level, durationMinutes, date, now)

    // جلسة جيم: واحدة شغالة في نفس الوقت، ومجموعاتها مربوطة بيها.
    suspend fun activeWorkout(): WorkoutSessionDetailsUi? = gymRepository.active()

    suspend fun workoutHistory(): List<WorkoutSessionDetailsUi> = gymRepository.history()

    suspend fun startWorkout(name: String, startedAt: Long): String =
        gymRepository.start(name, startedAt)

    suspend fun addWorkoutSet(
        sessionId: String,
        exerciseName: String,
        reps: Int,
        weightKg: Double,
        loggedAt: Long
    ): String = gymRepository.addSet(sessionId, exerciseName, reps, weightKg, loggedAt)

    suspend fun finishWorkout(sessionId: String, endedAt: Long) =
        gymRepository.finish(sessionId, endedAt)

    // برنامج الأسبوع: تمارين كل يوم بترتيبها، والتمرينة بتتولّد منه.
    suspend fun workoutProgramDay(weekday: Int): ProgramDayUi = gymRepository.programDay(weekday)

    suspend fun saveWorkoutProgramDay(weekday: Int, exercises: List<String>): ProgramDayUi =
        gymRepository.saveProgramDay(weekday, exercises)

    suspend fun startWorkoutFromProgram(weekday: Int, startedAt: Long): String =
        gymRepository.startFromProgram(weekday, startedAt)

    /** قراية اليوم من جدول القرايات (خطوات، نبض راحة، نوم). */
    fun dailyWellness(date: LocalDate): Flow<DailyWellnessEntity?> =
        dailyWellnessRepository.forDate(date)

    /** قراية مستوردة من Huawei: خطوات/نبض/نوم على يومها، بنفس صف daily_wellness. */
    suspend fun saveImportedWellness(
        dateIso: String,
        steps: Int?,
        restingHeartRate: Int?,
        sleepMinutes: Int?,
        updatedAt: Long = System.currentTimeMillis()
    ): Boolean = dailyWellnessRepository.saveImportedReading(dateIso, steps, restingHeartRate, sleepMinutes, updatedAt)

    suspend fun recordSleep(
        date: LocalDate,
        minutes: Int,
        updatedAt: Long = System.currentTimeMillis()
    ) = dailyWellnessRepository.recordSleep(date, minutes, updatedAt)

    suspend fun activityCalendar(
        month: YearMonth,
        through: LocalDate = LocalDate.now()
    ): List<ActivityDayUi> = dailyWellnessRepository.activityCalendar(month, through)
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
        // Reserve half the limit for each source so neither can starve the
        // other, then backfill any unused slots from the remaining rows.
        val offQuota = (safeLimit + 1) / 2
        val usdaQuota = safeLimit - offQuota
        val selected = off.take(offQuota) + usda.take(usdaQuota)
        val backfill = (off.drop(offQuota) + usda.drop(usdaQuota))
            .take(safeLimit - selected.size)
        return selected + backfill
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
        // نسخة المستخدم تكسب: بحث الباركود يرجّع صفًا واحدًا هو النسخة، مش الأصل وجنبه نسخة.
        db.foodDao().userCopyByBarcode(barcode, "off:$barcode")?.let { copy ->
            return MappedFood(
                id = copy.id,
                nameAr = copy.nameAr,
                nameEn = copy.nameEn,
                kcal100 = copy.kcal100,
                protein100 = copy.protein100,
                carbs100 = copy.carbs100,
                fat100 = copy.fat100,
                defaultPortionGrams = copy.defaultPortionGrams,
                source = USER_COPY_SOURCE,
                barcode = copy.barcode ?: barcode,
                sourceLabel = "نسختي",
                kind = copy.kind
            )
        }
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
            kind = "PRODUCT_LABEL",
            brand = row.brand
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
                brand = food.brand?.trim()?.takeIf(String::isNotEmpty),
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

/** نتيجة تسجيل حصة من وصفة. الشاشة بتعرض السبب، ومفيش استثناء بيطلع لها من هنا. */
sealed interface LogServingResult {
    data class Logged(val mealId: String) : LogServingResult
    data class Rejected(val reason: LogServingReason) : LogServingResult
}

/** أسباب رفض تسجيل الحصة — كل واحد له رسالة في الشاشة. */
enum class LogServingReason {
    INVALID_INPUT,
    RECIPE_NOT_FOUND,
    WEIGHT_UNKNOWN,
    NUTRITION_UNKNOWN
}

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

    /**
     * يسجل حصة من وصفة كوجبة: بياخد لقطة من قيم الوصفة وقت التسجيل، وبيحسب الجرامات
     * من وزن الحصة. الحصة لازم تكون أكبر من صفر، ووزن الوصفة لازم يكون معروف.
     */
    suspend fun logServing(
        id: Long,
        servings: Double,
        day: Long,
        meal: String,
        loggedAt: Long,
        mealId: String
    ): LogServingResult = db.withTransaction {
        if (!servings.isFinite() || servings <= 0.0 || loggedAt < 0L ||
            mealId.isBlank() || meal.isBlank()
        ) {
            return@withTransaction LogServingResult.Rejected(LogServingReason.INVALID_INPUT)
        }
        val recipe = db.recipeDao().get(id)
            ?: return@withTransaction LogServingResult.Rejected(LogServingReason.RECIPE_NOT_FOUND)
        val totalWeight = recipe.totalWeightG
        if (totalWeight == null || !totalWeight.isFinite() || totalWeight <= 0.0 ||
            !recipe.servings.isFinite() || recipe.servings <= 0.0
        ) {
            return@withTransaction LogServingResult.Rejected(LogServingReason.WEIGHT_UNKNOWN)
        }
        val gramsPerServing = totalWeight / recipe.servings
        if (!gramsPerServing.isFinite() || gramsPerServing <= 0.0) {
            return@withTransaction LogServingResult.Rejected(LogServingReason.WEIGHT_UNKNOWN)
        }
        val kcalPerServing = recipe.kcalPerServing
        val proteinPerServing = recipe.proteinPerServing
        val carbsPerServing = recipe.carbsPerServing
        val fatPerServing = recipe.fatPerServing
        if (kcalPerServing == null || proteinPerServing == null ||
            carbsPerServing == null || fatPerServing == null
        ) {
            return@withTransaction LogServingResult.Rejected(LogServingReason.NUTRITION_UNKNOWN)
        }
        val snapshotId = "recipe-snapshot:$id"
        db.foodDao().insertIfAbsent(
            listOf(
                FoodEntity(
                    id = snapshotId,
                    nameAr = recipe.name,
                    kcal100 = kcalPerServing / gramsPerServing * 100.0,
                    protein100 = proteinPerServing / gramsPerServing * 100.0,
                    carbs100 = carbsPerServing / gramsPerServing * 100.0,
                    fat100 = fatPerServing / gramsPerServing * 100.0,
                    source = "RECIPE_SNAPSHOT",
                    kind = "recipe_snapshot",
                    sourceLabel = "وصفة محفوظة"
                )
            )
        )
        val grams = gramsPerServing * servings
        db.mealDao().insert(
            MealEntryEntity(
                id = mealId,
                dateEpochDay = day,
                meal = meal,
                foodId = snapshotId,
                grams = grams,
                loggedAt = loggedAt,
                nutritionFoodId = snapshotId,
                sourceType = "RECIPE",
                sourceId = id.toString(),
                quantityG = grams,
                kcal = kcalPerServing * servings,
                proteinG = proteinPerServing * servings,
                carbsG = carbsPerServing * servings,
                fatG = fatPerServing * servings
            )
        )
        LogServingResult.Logged(mealId)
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

/** A day's burned calories: the sum of known values, plus how many entries are unknown. */
data class BurnedToday(val totalKcal: Double = 0.0, val unknownEntries: Int = 0)

/**
 * Exercise logging and the day's burned total. The burn is computed once from the MET table in
 * [ExerciseCalories] and stored with the entry; a null burn means the profile or the weight was
 * missing, and it is counted as unknown instead of being treated as zero.
 */
class WorkoutRepository(private val db: AppDb) {
    fun burnedToday(date: LocalDate): Flow<BurnedToday> =
        db.workoutDao().flowForDate(date.toString()).map { entries ->
            BurnedToday(entries.sumOf { it.kcalBurned ?: 0.0 }, entries.count { it.kcalBurned == null })
        }

    /** Logs one workout; the burn is stored once at logging time, or null when the profile/weight is missing. */
    suspend fun log(
        exerciseId: String,
        catalogCategory: String,
        level: ExerciseCalories.Level,
        durationMinutes: Double,
        date: LocalDate,
        now: Long
    ): String {
        require(durationMinutes.isFinite() && durationMinutes > 0.0)
        val profile = db.profileDao().get()
        val weight = db.weightDao().all().firstOrNull()?.weightKg
        val kcal = profile?.let { p ->
            val result = ExerciseCalories.estimateKcal(
                ExerciseCalories.categoryFor(catalogCategory),
                level,
                weight,
                durationMinutes,
                p.sex,
                Year.now().value - p.birthYear
            )
            (result as? ExerciseCalories.BurnResult.Computed)?.kcal
        }
        val id = UUID.randomUUID().toString()
        db.workoutDao().insert(
            WorkoutEntity(
                id = id,
                profileId = "1",
                exerciseId = exerciseId,
                localDate = date.toString(),
                startedAt = now - (durationMinutes * 60_000).toLong(),
                endedAt = now,
                kcalBurned = kcal
            )
        )
        return id
    }
}
