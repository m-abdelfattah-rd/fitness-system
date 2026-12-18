package com.mohammad.sport.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.FtsOptions
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "off_product",
    indices = [Index(value = ["name"], name = "idx_off_product_name")]
)
data class OffProductEntity(
    @PrimaryKey val barcode: String,
    val name: String? = null,
    val brand: String? = null,
    @ColumnInfo(name = "quantity_text") val quantityText: String? = null,
    @ColumnInfo(name = "serving_quantity_g") val servingQuantityG: Double? = null,
    @ColumnInfo(name = "kcal_100g") val kcal100g: Double? = null,
    @ColumnInfo(name = "kcal_source_value") val kcalSourceValue: Double? = null,
    @ColumnInfo(name = "kcal_source_unit") val kcalSourceUnit: String? = null,
    @ColumnInfo(name = "kcal_derived", defaultValue = "0") val kcalDerived: Int = 0,
    @ColumnInfo(name = "protein_100g") val protein100g: Double? = null,
    @ColumnInfo(name = "carbs_100g") val carbs100g: Double? = null,
    @ColumnInfo(name = "fat_100g") val fat100g: Double? = null,
    @ColumnInfo(name = "fiber_100g") val fiber100g: Double? = null,
    @ColumnInfo(name = "sugar_100g") val sugar100g: Double? = null,
    @ColumnInfo(name = "salt_100g") val salt100g: Double? = null,
    @ColumnInfo(name = "serving_weight_g") val servingWeightG: Double? = null,
    @ColumnInfo(name = "serving_weight_src") val servingWeightSource: String? = null,
    @ColumnInfo(name = "image_url") val imageUrl: String? = null,
    val source: String,
    @ColumnInfo(name = "is_partial", defaultValue = "0") val isPartial: Int = 0,
    @ColumnInfo(name = "fetched_at") val fetchedAt: Long,
    @ColumnInfo(name = "last_modified_t") val lastModifiedT: Long? = null,
    @ColumnInfo(name = "raw_json") val rawJson: String? = null
)

@Fts4(contentEntity = OffProductEntity::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "off_product_fts")
data class OffProductFtsEntity(
    val name: String?,
    val brand: String?
)

@Entity(tableName = "barcode_pending")
data class BarcodePendingEntity(
    @PrimaryKey val barcode: String,
    @ColumnInfo(name = "first_seen_at") val firstSeenAt: Long,
    @ColumnInfo(defaultValue = "0") val attempts: Int = 0,
    @ColumnInfo(name = "last_try_at") val lastTryAt: Long? = null
)

@Entity(tableName = "usda_food")
data class UsdaFoodEntity(
    @PrimaryKey @ColumnInfo(name = "fdc_id") val fdcId: Long,
    val description: String,
    @ColumnInfo(name = "data_type") val dataType: String,
    @ColumnInfo(name = "kcal_100g") val kcal100g: Double? = null,
    @ColumnInfo(name = "protein_100g") val protein100g: Double? = null,
    @ColumnInfo(name = "carbs_100g") val carbs100g: Double? = null,
    @ColumnInfo(name = "fat_100g") val fat100g: Double? = null,
    @ColumnInfo(name = "fiber_100g") val fiber100g: Double? = null,
    @ColumnInfo(name = "sugar_100g") val sugar100g: Double? = null
)

@Fts4(contentEntity = UsdaFoodEntity::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "usda_food_fts")
data class UsdaFoodFtsEntity(
    val description: String?
)

@Entity(
    tableName = "search_cache",
    indices = [Index(value = ["query_norm", "source"], unique = true, name = "idx_search_cache_q")]
)
data class SearchCacheEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "query_norm") val queryNorm: String,
    val source: String,
    @ColumnInfo(name = "result_json") val resultJson: String,
    @ColumnInfo(name = "fetched_at") val fetchedAt: Long
)

@Entity(tableName = "recipe")
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(defaultValue = "1") val servings: Double = 1.0,
    @ColumnInfo(name = "total_weight_g") val totalWeightG: Double? = null,
    @ColumnInfo(name = "kcal_per_serving") val kcalPerServing: Double? = null,
    @ColumnInfo(name = "protein_per_serving") val proteinPerServing: Double? = null,
    @ColumnInfo(name = "carbs_per_serving") val carbsPerServing: Double? = null,
    @ColumnInfo(name = "fat_per_serving") val fatPerServing: Double? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)

@Entity(
    tableName = "recipe_ingredient",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipe_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["recipe_id", "position"], name = "idx_recipe_ing_recipe")]
)
data class RecipeIngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "recipe_id") val recipeId: Long,
    val position: Int,
    val name: String,
    @ColumnInfo(name = "source_type") val sourceType: String,
    @ColumnInfo(name = "source_id") val sourceId: String? = null,
    @ColumnInfo(name = "quantity_g") val quantityG: Double,
    @ColumnInfo(name = "kcal_100g") val kcal100g: Double? = null,
    @ColumnInfo(name = "protein_100g") val protein100g: Double? = null,
    @ColumnInfo(name = "carbs_100g") val carbs100g: Double? = null,
    @ColumnInfo(name = "fat_100g") val fat100g: Double? = null
)

@Entity(
    tableName = "recipe_step",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipe_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["recipe_id", "position"], name = "idx_recipe_step")]
)
data class RecipeStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "recipe_id") val recipeId: Long,
    val position: Int,
    val text: String
)

@Entity(
    tableName = "water_entry",
    indices = [Index(value = ["local_date", "ts"], name = "idx_water_date")]
)
data class WaterEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ts: Long,
    @ColumnInfo(name = "local_date") val localDate: String,
    @ColumnInfo(name = "amount_ml") val amountMl: Int,
    @ColumnInfo(defaultValue = "'quick'") val source: String = "quick"
)

@Entity(tableName = "water_goal")
data class WaterGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "goal_ml") val goalMl: Int,
    @ColumnInfo(name = "effective_from") val effectiveFrom: String
)

@Entity(tableName = "fast_protocol")
data class FastProtocolEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "fast_hours") val fastHours: Double,
    @ColumnInfo(name = "eat_hours") val eatHours: Double,
    @ColumnInfo(name = "start_local") val startLocal: String,
    @ColumnInfo(name = "is_active", defaultValue = "0") val isActive: Int = 0
)

@Entity(
    tableName = "fast_session",
    foreignKeys = [
        ForeignKey(
            entity = FastProtocolEntity::class,
            parentColumns = ["id"],
            childColumns = ["protocol_id"]
        )
    ],
    indices = [Index(value = ["local_date"], name = "idx_fast_date")]
)
data class FastSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "protocol_id") val protocolId: Long? = null,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "expected_end") val expectedEnd: Long,
    @ColumnInfo(name = "ended_at") val endedAt: Long? = null,
    val status: String,
    @ColumnInfo(name = "end_reason") val endReason: String? = null,
    @ColumnInfo(name = "local_date") val localDate: String
)

@Entity(
    tableName = "fast_day_log",
    indices = [Index(value = ["hijri_date"], unique = true, name = "idx_fast_day")]
)
data class FastDayLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "hijri_date") val hijriDate: String,
    @ColumnInfo(name = "gregorian_date") val gregorianDate: String,
    @ColumnInfo(name = "offset_used") val offsetUsed: Int,
    val status: String,
    @ColumnInfo(name = "is_ramadan", defaultValue = "0") val isRamadan: Int = 0,
    val note: String? = null,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)

@Entity(
    tableName = "workout_session",
    indices = [
        Index(value = ["status"], name = "idx_workout_session_status"),
        Index(value = ["started_at"], name = "idx_workout_session_started")
    ]
)
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "ended_at") val endedAt: Long? = null,
    val status: String
)

@Entity(
    tableName = "workout_set",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["session_id", "exercise_name", "set_number"], unique = true, name = "idx_workout_set_order"),
        Index(value = ["exercise_name", "logged_at"], name = "idx_workout_set_exercise_time")
    ]
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "session_id") val sessionId: Long,
    @ColumnInfo(name = "exercise_name") val exerciseName: String,
    @ColumnInfo(name = "set_number") val setNumber: Int,
    val reps: Int,
    @ColumnInfo(name = "weight_kg") val weightKg: Double,
    @ColumnInfo(name = "logged_at") val loggedAt: Long
)

@Entity(tableName = "daily_wellness")
data class DailyWellnessEntity(
    @PrimaryKey @ColumnInfo(name = "local_date") val localDate: String,
    @ColumnInfo(name = "sleep_minutes") val sleepMinutes: Int? = null,
    @ColumnInfo(name = "walk_minutes") val walkMinutes: Int? = null,
    @ColumnInfo(name = "steps") val steps: Long? = null,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)
