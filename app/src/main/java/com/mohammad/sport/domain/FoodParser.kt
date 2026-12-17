package com.mohammad.sport.domain

import com.mohammad.sport.data.FoodEntity

object ArabicText {
    private val diacritics = Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")
    private val punctuation = Regex("[\\u061F\\u060C,.!?;:\\-]")

    fun normalize(input: String): String {
        var s = input.replace(diacritics, "")
        s = s.replace('\\u0623', '\\u0627').replace('\\u0625', '\\u0627').replace('\\u0622', '\\u0627')
        s = s.replace('\\u0649', '\\u064A').replace('\\u0629', '\\u0647')
        s = s.replace('\\u0624', '\\u0648').replace('\\u0626', '\\u064A')
        s = s.replace("\\u0640", "")
        s = s.replace(punctuation, " ")
        return s.replace(Regex("\\\\s+"), " ").trim().lowercase()
    }

    fun tokens(input: String): List<String> =
        normalize(input).split(' ').filter { it.isNotBlank() }
}

data class FoodCandidate(
    val food: FoodEntity,
    val grams: Double,
    val score: Double
)

private data class Quantity(val value: Double, val unitGrams: Double?)

object FoodParser {

    private val numberRegex = Regex("[0-9]+([.,][0-9]+)?")

    private val units: Map<String, Double> = mapOf(
        "جرام" to 1.0, "جم" to 1.0, "غرام" to 1.0, "g" to 1.0, "gram" to 1.0,
        "كيلو" to 1000.0, "كجم" to 1000.0, "kg" to 1000.0,
        "مل" to 1.0, "ml" to 1.0,
        "كوبايه" to 240.0, "كوب" to 240.0, "cup" to 240.0,
        "ملعقه" to 15.0, "tbsp" to 15.0, "معلقه" to 15.0,
        "شريحه" to 30.0, "slice" to 30.0
    )

    fun parse(text: String, foods: List<FoodEntity>, limit: Int = 5): List<FoodCandidate> {
        val norm = ArabicText.normalize(text)
        if (norm.isBlank()) return emptyList()
        val qTokens = norm.split(' ').filter { it.isNotBlank() }
        if (qTokens.isEmpty()) return emptyList()
        val quantity = extractQuantity(norm)

        val scored = foods.mapNotNull { food ->
            val nameTokens = ArabicText.tokens(food.nameAr + " " + (food.nameEn ?: ""))
            if (nameTokens.isEmpty()) return@mapNotNull null
            val hits = qTokens.count { q ->
                q.length > 1 && nameTokens.any { n -> n.contains(q) || q.contains(n) }
            }
            if (hits == 0) return@mapNotNull null
            val exact = norm.contains(ArabicText.normalize(food.nameAr))
            val score = hits.toDouble() / qTokens.size + if (exact) 0.5 else 0.0
            val grams = gramsFor(food, quantity)
            FoodCandidate(food, grams, score)
        }
        return scored.sortedByDescending { it.score }.take(limit)
    }

    private fun gramsFor(food: FoodEntity, quantity: Quantity?): Double {
        val portion = food.defaultPortionGrams ?: 100.0
        if (quantity == null) return portion
        val unitGrams = quantity.unitGrams
        return when {
            unitGrams != null -> quantity.value * unitGrams
            quantity.value in 1.0..20.0 -> quantity.value * portion
            else -> quantity.value
        }
    }

    private fun extractQuantity(norm: String): Quantity? {
        val match = numberRegex.find(norm) ?: return null
        val value = match.value.replace(',', '.').toDoubleOrNull() ?: return null
        val rest = norm.substring(match.range.last + 1).trim()
        val unit = units.entries
            .filter { rest.startsWith(it.key) }
            .maxByOrNull { it.key.length }
            ?.value
        return Quantity(value, unit)
    }
}
