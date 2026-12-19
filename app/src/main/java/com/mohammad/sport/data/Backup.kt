package com.mohammad.sport.data

import androidx.room.withTransaction
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

@Serializable
data class ProfileDto(
    val sex: String,
    val birthYear: Int,
    val heightCm: Double,
    val activity: String,
    val goal: String,
    val targetKcalOverride: Int? = null
)

@Serializable
data class FoodDto(
    val id: String,
    val nameAr: String,
    val nameEn: String? = null,
    val kcal100: Double,
    val protein100: Double,
    val carbs100: Double,
    val fat100: Double,
    val defaultPortionGrams: Double? = null,
    val portionLabel: String? = null,
    val source: String = "MANUAL",
    val barcode: String? = null,
    val aliasesAr: List<String> = emptyList(),
    val kind: String = "legacy",
    val sourceNote: String? = null,
    val sourceLabel: String = "إدخال يدوي"
)

@Serializable
data class MealDto(
    val id: String,
    val dateEpochDay: Long,
    val meal: String,
    val foodId: String,
    val grams: Double,
    val loggedAt: Long,
    val nutritionFoodId: String? = null
)

@Serializable
data class WeightDto(
    val id: String,
    val dateEpochDay: Long,
    val weightKg: Double,
    val bodyFatPct: Double? = null,
    val musclePct: Double? = null,
    val waterPct: Double? = null,
    val boneKg: Double? = null,
    val bmrKcal: Int? = null,
    val source: String = "MANUAL",
    val reportImageUri: String? = null
)

@Serializable
data class DailyWellnessDto(
    val localDate: String,
    val sleepMinutes: Int? = null,
    val walkMinutes: Int? = null,
    val updatedAt: Long,
    val steps: Long? = null
)

@Serializable
data class BackupFile(
    val schema: Int = 1,
    val app: String = "sport-system",
    val exportedAt: Long = 0L,
    val datasetVersion: String? = null,
    val profile: ProfileDto? = null,
    val foods: List<FoodDto> = emptyList(),
    val meals: List<MealDto> = emptyList(),
    val weights: List<WeightDto> = emptyList(),
    val usualMeal: List<UsualMealItemDto>? = null,
    val dailyWellness: List<DailyWellnessDto> = emptyList()
)

object Backup {
    const val backupFormatVersion = 4
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(file: BackupFile): String = json.encodeToString(file)

    fun decode(text: String): BackupFile = json.decodeFromString<BackupFile>(text).also {
        require(it.schema in 1..backupFormatVersion) { "Unsupported backup format" }
    }

    internal suspend fun restore(db: AppDb, text: String, usualMeals: UsualMealStore? = null) {
        val file = decode(text)
        val replacement = file.usualMeal.takeIf { file.schema >= 3 }
        val previous = if (replacement != null) usualMeals?.backupItems() else null
        var mayHaveWritten = false
        try {
            db.withTransaction {
                file.profile?.let { db.profileDao().upsert(toProfile(it)) }
                val foodDao = db.foodDao()
                val stored = foodDao.all().associateBy { it.id }
                val incoming = file.foods.map(::toFood).associateBy { it.id }
                require(incoming.size == file.foods.size) { "Duplicate foods in backup" }
                for (food in incoming.values) {
                    val old = stored[food.id]
                    if (old != null && old != food) {
                        require(!food.id.startsWith("snapshot:")) { "Conflicting backup nutrition snapshot" }
                        val pinned = FoodDatasetUpgrade.snapshot(foodDao, old)
                        db.mealDao().pinNutrition(old.id, pinned)
                    }
                }
                foodDao.insertAll(incoming.values.toList())
                file.meals.forEach {
                    val entry = toMeal(it)
                    val nutritionId = entry.nutritionFoodId ?: entry.foodId
                    val nutrition = requireNotNull(incoming[nutritionId] ?: stored[nutritionId]) { "Missing meal nutrition" }
                    val pinned = entry.nutritionFoodId ?: FoodDatasetUpgrade.snapshot(foodDao, nutrition)
                    db.mealDao().insert(entry.copy(nutritionFoodId = pinned))
                }
                file.weights.forEach { db.weightDao().insert(toWeight(it)) }
                if (file.schema >= 4) {
                    file.dailyWellness.forEach { db.dailyWellnessDao().upsert(toDailyWellness(it)) }
                }
                if (replacement != null && usualMeals != null) {
                    mayHaveWritten = true
                    usualMeals.replaceFromBackup(replacement)
                }
            }
        } catch (e: Exception) {
            if (mayHaveWritten && previous != null && usualMeals != null) {
                withContext(NonCancellable) {
                    try { usualMeals.write(previous) } catch (rollback: Exception) { e.addSuppressed(rollback) }
                }
            }
            throw e
        }
    }

    fun build(
        now: Long,
        profile: ProfileEntity?,
        foods: List<FoodEntity>,
        meals: List<MealEntryEntity>,
        weights: List<WeightEntryEntity>,
        datasetVersion: String? = null,
        usualMeal: List<UsualMealItemDto>? = null,
        dailyWellness: List<DailyWellnessEntity> = emptyList()
    ): BackupFile = BackupFile(
        schema = backupFormatVersion,
        exportedAt = now,
        datasetVersion = datasetVersion,
        usualMeal = usualMeal,
        dailyWellness = dailyWellness.map {
            DailyWellnessDto(it.localDate, it.sleepMinutes, it.walkMinutes, it.updatedAt, it.steps)
        },
        profile = profile?.let {
            ProfileDto(it.sex, it.birthYear, it.heightCm, it.activity, it.goal, it.targetKcalOverride)
        },
        foods = foods.map {
            FoodDto(it.id, it.nameAr, it.nameEn, it.kcal100, it.protein100, it.carbs100, it.fat100,
                it.defaultPortionGrams, it.portionLabel, it.source, it.barcode,
                it.aliasesAr, it.kind, it.sourceNote, it.sourceLabel)
        },
        meals = meals.map {
            MealDto(it.id, it.dateEpochDay, it.meal, it.foodId, it.grams, it.loggedAt, it.nutritionFoodId)
        },
        weights = weights.map {
            WeightDto(it.id, it.dateEpochDay, it.weightKg, it.bodyFatPct, it.musclePct, it.waterPct,
                it.boneKg, it.bmrKcal, it.source, it.reportImageUri)
        }
    )

    fun toProfile(dto: ProfileDto): ProfileEntity = ProfileEntity(
        1, dto.sex, dto.birthYear, dto.heightCm, dto.activity, dto.goal, dto.targetKcalOverride
    )

    fun toFood(dto: FoodDto): FoodEntity = FoodEntity(
        dto.id, dto.nameAr, dto.nameEn, dto.kcal100, dto.protein100, dto.carbs100, dto.fat100,
        dto.defaultPortionGrams, dto.portionLabel, dto.source, dto.barcode, dto.aliasesAr,
        dto.kind, dto.sourceNote, dto.sourceLabel.ifBlank { "مصدر غير محدد" }
    )

    fun toMeal(dto: MealDto): MealEntryEntity = MealEntryEntity(
        dto.id, dto.dateEpochDay, dto.meal, dto.foodId, dto.grams, dto.loggedAt, dto.nutritionFoodId
    )

    fun toWeight(dto: WeightDto): WeightEntryEntity = WeightEntryEntity(
        dto.id, dto.dateEpochDay, dto.weightKg, dto.bodyFatPct, dto.musclePct, dto.waterPct,
        dto.boneKg, dto.bmrKcal, dto.source, dto.reportImageUri
    )

    private fun toDailyWellness(dto: DailyWellnessDto): DailyWellnessEntity {
        LocalDate.parse(dto.localDate)
        require(dto.sleepMinutes == null || dto.sleepMinutes in 1..(24 * 60))
        require(dto.walkMinutes == null || dto.walkMinutes in 1..(24 * 60))
        require(dto.steps == null || dto.steps in 0..200_000L)
        require(dto.sleepMinutes != null || dto.walkMinutes != null || dto.steps != null)
        require(dto.updatedAt >= 0L)
        return DailyWellnessEntity(dto.localDate, dto.sleepMinutes, dto.walkMinutes, dto.steps, dto.updatedAt)
    }
}
