package com.mohammad.sport.data

import android.content.Context
import androidx.room.withTransaction
import java.time.Clock
import java.time.ZonedDateTime
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal object MealTimes {
    fun suggest(clock: Clock = Clock.systemDefaultZone()): String = suggestHour(ZonedDateTime.now(clock).hour)

    fun suggestHour(hour: Int): String = when (hour) {
        in 5..10 -> "BREAKFAST"
        in 11..15 -> "LUNCH"
        in 16..21 -> "DINNER"
        else -> "SNACK"
    }
}

@Serializable
data class UsualMealItemDto(val foodId: String, val nutritionFoodId: String, val grams: Double)

internal class UsualMealStore(context: Context, private val db: AppDb) {
    private val prefs = context.getSharedPreferences("usual_meal", Context.MODE_PRIVATE)
    private val key = "servings_v1"

    private fun read(): List<UsualMealItemDto> = prefs.getString(key, null)?.let {
        Json.decodeFromString<List<UsualMealItemDto>>(it)
    }.orEmpty()

    fun count(): Int = read().size
    fun backupItems(): List<UsualMealItemDto> = read()

    internal suspend fun write(items: List<UsualMealItemDto>) {
        withContext(Dispatchers.IO) { check(prefs.edit().putString(key, Json.encodeToString(items)).commit()) }
    }

    suspend fun replaceFromBackup(items: List<UsualMealItemDto>) {
        val ids = db.foodDao().all().mapTo(hashSetOf()) { it.id }
        require(items.all { it.foodId in ids && it.nutritionFoodId in ids && it.grams.isFinite() && it.grams > 0 })
        write(items)
    }

    suspend fun saveFrom(day: Long, meal: String): Int {
        val items = db.withTransaction {
            val entries = db.mealDao().all().filter { it.dateEpochDay == day && it.meal == meal }.sortedBy { it.loggedAt }
            require(entries.isNotEmpty())
            val foods = db.foodDao().all().associateBy { it.id }
            entries.map { entry ->
                require(entry.grams.isFinite() && entry.grams > 0)
                requireNotNull(foods[entry.foodId])
                val nutrition = requireNotNull(foods[entry.nutritionFoodId ?: entry.foodId])
                val snapshot = entry.nutritionFoodId ?: FoodDatasetUpgrade.snapshot(db.foodDao(), nutrition)
                UsualMealItemDto(entry.foodId, snapshot, entry.grams)
            }
        }
        write(items)
        return items.size
    }

    suspend fun logNow(clock: Clock = Clock.systemDefaultZone()): Pair<Long, String> {
        val (day, meal, time) = ZonedDateTime.now(clock).let {
            Triple(it.toLocalDate().toEpochDay(), MealTimes.suggestHour(it.hour), it.toInstant().toEpochMilli())
        }
        val items = read()
        require(items.isNotEmpty())
        db.withTransaction {
            val ids = db.foodDao().all().mapTo(hashSetOf()) { it.id }
            require(items.all { it.foodId in ids && it.nutritionFoodId in ids && it.grams.isFinite() && it.grams > 0 })
            for (item in items) {
                db.mealDao().insert(MealEntryEntity(UUID.randomUUID().toString(), day, meal,
                    item.foodId, item.grams, time, item.nutritionFoodId))
            }
        }
        return day to meal
    }
}
