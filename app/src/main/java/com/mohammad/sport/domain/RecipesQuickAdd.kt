package com.mohammad.sport.domain

import kotlin.math.abs

/**
 * Phase 2 pure-Kotlin domain: recipes, quick-add calories, and meal copying.
 *
 * Binding nutrition rule: source kcal is authoritative. This file never
 * derives kcal from protein/carbs/fat (4/4/9). Macros are scaled and summed
 * independently, exactly like source kcal.
 */

enum class RecipeMealType { BREAKFAST, LUNCH, DINNER, SNACK }

/** Immutable nutrition values. Used for totals, servings, and snapshots. */
data class RecipeNutrition(
    val kcal: Double,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0
) {
    init {
        requireFiniteNonNegative(kcal, "kcal")
        requireFiniteNonNegative(proteinG, "proteinG")
        requireFiniteNonNegative(carbsG, "carbsG")
        requireFiniteNonNegative(fatG, "fatG")
    }

    operator fun plus(other: RecipeNutrition): RecipeNutrition = RecipeNutrition(
        kcal = kcal + other.kcal,
        proteinG = proteinG + other.proteinG,
        carbsG = carbsG + other.carbsG,
        fatG = fatG + other.fatG
    )

    operator fun times(factor: Double): RecipeNutrition {
        requireFiniteNonNegative(factor, "factor")
        return RecipeNutrition(kcal * factor, proteinG * factor, carbsG * factor, fatG * factor)
    }

    operator fun div(divisor: Double): RecipeNutrition {
        require(divisor.isFinite() && divisor > 0.0) { "divisor must be finite and > 0" }
        return this * (1.0 / divisor)
    }

    companion object {
        val ZERO = RecipeNutrition(0.0)
    }
}

/**
 * Source nutrition per 100 g, captured as a snapshot in a recipe ingredient.
 * Later catalog corrections therefore do not silently rewrite old recipes.
 */
data class RecipeNutritionPer100g(
    val kcal: Double,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0
) {
    init {
        requireFiniteNonNegative(kcal, "kcalPer100g")
        requireFiniteNonNegative(proteinG, "proteinPer100g")
        requireFiniteNonNegative(carbsG, "carbsPer100g")
        requireFiniteNonNegative(fatG, "fatPer100g")
    }

    fun forGrams(grams: Double): RecipeNutrition {
        requireFiniteNonNegative(grams, "grams")
        val factor = grams / 100.0
        return RecipeNutrition(kcal * factor, proteinG * factor, carbsG * factor, fatG * factor)
    }
}

data class RecipeIngredient(
    val foodId: String,
    val nameSnapshot: String,
    val grams: Double,
    val nutritionPer100g: RecipeNutritionPer100g
) {
    init {
        require(foodId.isNotBlank()) { "foodId must not be blank" }
        require(nameSnapshot.isNotBlank()) { "nameSnapshot must not be blank" }
        require(grams.isFinite() && grams > 0.0) { "ingredient grams must be finite and > 0" }
    }

    val nutrition: RecipeNutrition get() = nutritionPer100g.forGrams(grams)
}

/**
 * A recipe made from gram ingredients.
 *
 * [servings] is the number of equal servings produced by the listed
 * ingredients. [cookedYieldGrams] is optional final cooked weight; when it
 * is absent, raw ingredient weight is used for per-100g calculations.
 */
data class Recipe(
    val id: String,
    val name: String,
    val ingredients: List<RecipeIngredient>,
    val servings: Double = 1.0,
    val cookedYieldGrams: Double? = null
) {
    init {
        require(id.isNotBlank()) { "recipe id must not be blank" }
        require(name.isNotBlank()) { "recipe name must not be blank" }
        require(ingredients.isNotEmpty()) { "recipe must contain at least one ingredient" }
        require(servings.isFinite() && servings > 0.0) { "servings must be finite and > 0" }
        cookedYieldGrams?.let {
            require(it.isFinite() && it > 0.0) { "cookedYieldGrams must be finite and > 0" }
        }
        require(ingredients.map { it.foodId }.distinct().size == ingredients.size) {
            "duplicate foodId in recipe; combine its grams into one ingredient"
        }
    }

    val rawWeightGrams: Double get() = ingredients.sumOf { it.grams }
    val yieldGrams: Double get() = cookedYieldGrams ?: rawWeightGrams

    /** Whole-recipe nutrition, using each ingredient's source kcal. */
    val totalNutrition: RecipeNutrition
        get() = ingredients.fold(RecipeNutrition.ZERO) { total, ingredient -> total + ingredient.nutrition }

    /** RecipeNutrition for one of the [servings] equal servings. */
    val nutritionPerServing: RecipeNutrition get() = totalNutrition / servings

    /** RecipeNutrition per 100 g of final yield, useful for logging by cooked grams. */
    val nutritionPer100g: RecipeNutritionPer100g
        get() {
            val per100 = totalNutrition * (100.0 / yieldGrams)
            return RecipeNutritionPer100g(per100.kcal, per100.proteinG, per100.carbsG, per100.fatG)
        }

    fun nutritionForServings(requestedServings: Double): RecipeNutrition {
        requireFiniteNonNegative(requestedServings, "requestedServings")
        return nutritionPerServing * requestedServings
    }

    fun nutritionForCookedGrams(grams: Double): RecipeNutrition = nutritionPer100g.forGrams(grams)

    /**
     * Returns the same recipe scaled to [targetServings]. Ingredient grams
     * and cooked yield scale linearly; nutrition per serving stays unchanged.
     */
    fun scaledToServings(targetServings: Double): Recipe {
        require(targetServings.isFinite() && targetServings > 0.0) {
            "targetServings must be finite and > 0"
        }
        val factor = targetServings / servings
        return copy(
            ingredients = ingredients.map { it.copy(grams = it.grams * factor) },
            servings = targetServings,
            cookedYieldGrams = cookedYieldGrams?.times(factor)
        )
    }
}

/**
 * One logged diary item with its own nutrition snapshot.
 *
 * [foodId] is null for quick-add and recipe servings unless the caller wants
 * to retain a recipe id there. [grams] is null for pure quick-add calories.
 */
data class LoggedMealItem(
    val id: String,
    val dateEpochDay: Long,
    val mealType: RecipeMealType,
    val labelSnapshot: String,
    val nutrition: RecipeNutrition,
    val foodId: String? = null,
    val grams: Double? = null,
    val loggedAtEpochMs: Long
) {
    init {
        require(id.isNotBlank()) { "logged item id must not be blank" }
        require(labelSnapshot.isNotBlank()) { "labelSnapshot must not be blank" }
        grams?.let { require(it.isFinite() && it > 0.0) { "grams must be finite and > 0" } }
        require(loggedAtEpochMs >= 0L) { "loggedAtEpochMs must not be negative" }
    }
}

object QuickAdd {
    /**
     * Creates a calories-first diary item. Macros are optional user/source
     * values and are stored as entered; kcal is never recalculated from them.
     */
    fun calories(
        id: String,
        dateEpochDay: Long,
        mealType: RecipeMealType,
        kcal: Double,
        proteinG: Double = 0.0,
        carbsG: Double = 0.0,
        fatG: Double = 0.0,
        label: String = "Quick add",
        loggedAtEpochMs: Long
    ): LoggedMealItem = LoggedMealItem(
        id = id,
        dateEpochDay = dateEpochDay,
        mealType = mealType,
        labelSnapshot = label,
        nutrition = RecipeNutrition(kcal, proteinG, carbsG, fatG),
        foodId = null,
        grams = null,
        loggedAtEpochMs = loggedAtEpochMs
    )

    /** Logs [servings] of a recipe as one snapshot diary item. */
    fun recipeServings(
        id: String,
        dateEpochDay: Long,
        mealType: RecipeMealType,
        recipe: Recipe,
        servings: Double,
        loggedAtEpochMs: Long
    ): LoggedMealItem {
        require(servings.isFinite() && servings > 0.0) { "servings must be finite and > 0" }
        return LoggedMealItem(
            id = id,
            dateEpochDay = dateEpochDay,
            mealType = mealType,
            labelSnapshot = recipe.name,
            nutrition = recipe.nutritionForServings(servings),
            foodId = recipe.id,
            grams = recipe.yieldGrams / recipe.servings * servings,
            loggedAtEpochMs = loggedAtEpochMs
        )
    }
}

object MealCopy {
    /**
     * Copies every item in one meal to another day.
     *
     * New ids come from [newId] in source order and must be unique and must
     * not reuse a source id. RecipeNutrition snapshots, labels, food ids, and grams
     * are preserved exactly; only date, optional meal type, id, and log time
     * change. Source items are not mutated.
     */
    fun copyMealToDay(
        sourceItems: List<LoggedMealItem>,
        targetDateEpochDay: Long,
        targetMealType: RecipeMealType? = null,
        loggedAtEpochMs: Long,
        newId: (source: LoggedMealItem, index: Int) -> String
    ): List<LoggedMealItem> {
        require(sourceItems.isNotEmpty()) { "source meal must contain at least one item" }
        require(loggedAtEpochMs >= 0L) { "loggedAtEpochMs must not be negative" }
        val sourceMeal = sourceItems.first().mealType
        val sourceDate = sourceItems.first().dateEpochDay
        require(sourceItems.all { it.mealType == sourceMeal && it.dateEpochDay == sourceDate }) {
            "sourceItems must all belong to the same meal and day"
        }

        val sourceIds = sourceItems.mapTo(mutableSetOf()) { it.id }
        val usedIds = mutableSetOf<String>()
        return sourceItems.mapIndexed { index, item ->
            val id = newId(item, index)
            require(id.isNotBlank()) { "copied item id must not be blank" }
            require(id !in sourceIds) { "copied item id must not reuse a source id: $id" }
            require(usedIds.add(id)) { "copied item ids must be unique: $id" }
            item.copy(
                id = id,
                dateEpochDay = targetDateEpochDay,
                mealType = targetMealType ?: item.mealType,
                loggedAtEpochMs = loggedAtEpochMs
            )
        }
    }

    fun totalNutrition(items: List<LoggedMealItem>): RecipeNutrition =
        items.fold(RecipeNutrition.ZERO) { total, item -> total + item.nutrition }
}

private fun requireFiniteNonNegative(value: Double, name: String) {
    require(value.isFinite() && value >= 0.0) { "$name must be finite and >= 0" }
}

/** Small tolerance helper for callers/tests comparing calculated doubles. */
fun RecipeNutrition.approxEquals(other: RecipeNutrition, tolerance: Double = 0.000001): Boolean =
    abs(kcal - other.kcal) <= tolerance &&
        abs(proteinG - other.proteinG) <= tolerance &&
        abs(carbsG - other.carbsG) <= tolerance &&
        abs(fatG - other.fatG) <= tolerance
