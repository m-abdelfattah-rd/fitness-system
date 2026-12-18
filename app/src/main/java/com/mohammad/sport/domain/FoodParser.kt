package com.mohammad.sport.domain

import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.FoodDatasetUpgrade

object ArabicText {

    private val diacritics = Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")
    private val punctuation = Regex("[\\u061F\\u060C,.!?;:\\-]")
    private val whitespace = Regex("\\s+")

    fun normalize(input: String): String {
        var s = input.map { c -> when (c) { in '٠'..'٩' -> '0' + (c - '٠'); in '۰'..'۹' -> '0' + (c - '۰'); '٫' -> '.'; '٬' -> '\u0000'; else -> c } }.joinToString("").replace("\u0000", "")
        s = s.replace(diacritics, "")
        s = s.replace("\u0623", "\u0627")
        s = s.replace("\u0625", "\u0627")
        s = s.replace("\u0622", "\u0627")
        s = s.replace("\u0649", "\u064A")
        s = s.replace("\u0629", "\u0647")
        s = s.replace("\u0624", "\u0648")
        s = s.replace("\u0626", "\u064A")
        s = s.replace("\u0640", "")
        s = s.replace(Regex("(?<=\\d),(?=\\d{3}(\\D|$))"), "\u0000")
        // PR #16 rule: single comma + 1-2 digits is decimal (1,5 = 1.5)
        s = s.replace(Regex("(?<=\\d),(?=\\d{1,2}(\\D|$))"), "\u0001")
        s = s.replace(Regex("(?<=\\d)\\.(?=\\d)"), "\u0001")
        s = s.replace(punctuation, " ")
        s = s.replace("\u0000", "")
        s = s.replace("\u0001", ".")
        return s.replace(whitespace, " ").trim().lowercase()
    }

    fun tokens(input: String): List<String> =
        normalize(input).split(' ').filter { it.isNotBlank() }
}

data class FoodCandidate(
    val food: FoodEntity,
    val grams: Double?,
    val score: Double
)

private data class Quantity(val value: Double, val unitGrams: Double?)

object FoodParser {

    private val numberRegex = Regex("[+-]?[0-9٠-٩۰-۹][0-9٠-٩۰-۹,،٬٫.]*")

    private val units: Map<String, Double> = mapOf(
        "جرام" to 1.0, "جم" to 1.0, "غرام" to 1.0, "g" to 1.0, "gram" to 1.0,
        "كيلو" to 1000.0, "كجم" to 1000.0, "kg" to 1000.0,
        "مل" to 1.0, "ml" to 1.0,
        "كوبايه" to 240.0, "كوب" to 240.0, "cup" to 240.0,
        "ملعقه" to 15.0, "معلقه" to 15.0, "tbsp" to 15.0,
        "شريحه" to 30.0, "slice" to 30.0
    )

    fun parse(text: String, foods: List<FoodEntity>, limit: Int = 5): List<FoodCandidate> {
        if (hasInvalidQuantity(text)) return emptyList()
        val norm = ArabicText.normalize(text)
        if (norm.isBlank()) return emptyList()
        val qTokens = norm.split(' ').filter { it.isNotBlank() }
        if (qTokens.isEmpty()) return emptyList()
        val quantity = extractQuantity(text)

        val scored = foods.filterNot(FoodDatasetUpgrade::isDeprecated).mapNotNull { food ->
            val names = listOfNotNull(food.nameAr, food.nameEn) + food.aliasesAr
            val nameTokens = names.flatMap(ArabicText::tokens).distinct()
            if (nameTokens.isEmpty()) return@mapNotNull null
            var hits = 0.0
            for (q in qTokens) {
                if (q.length < 2) continue
                var best = 0.0
                for (n in nameTokens) {
                    if (n == q) {
                        best = 1.0
                        break
                    }
                    if (n.contains(q) || q.contains(n)) {
                        if (best < 0.5) best = 0.5
                    }
                }
                hits += best
            }
            if (hits <= 0.0) return@mapNotNull null
            val exactPhrase = names.map(ArabicText::normalize).any { it.isNotBlank() && (" $norm ").contains(" $it ") }
            val score = hits / qTokens.size + if (exactPhrase) 0.5 else 0.0
            FoodCandidate(food, gramsFor(food, quantity), score)
        }
        return scored.sortedByDescending { it.score }.take(limit)
    }

    fun hasInvalidQuantity(text: String): Boolean {
        val match = numberRegex.find(text) ?: return false
        val quantity = parseLocalizedDecimal(match.value)
        return quantity == null || quantity <= 0.0
    }

    private fun gramsFor(food: FoodEntity, quantity: Quantity?): Double? {
        if (quantity == null) return food.defaultPortionGrams
        val unitGrams = quantity.unitGrams
        return when {
            unitGrams != null -> quantity.value * unitGrams
            quantity.value in 0.0..20.0 -> food.defaultPortionGrams?.let { quantity.value * it }
            else -> quantity.value
        }
    }

    private fun extractQuantity(text: String): Quantity? {
        val match = numberRegex.find(text) ?: return null
        val value = parseLocalizedDecimal(match.value) ?: return null
        val rest = ArabicText.normalize(text.substring(match.range.last + 1))
        val unit = units.entries
            .filter { rest.startsWith(it.key) }
            .maxByOrNull { it.key.length }
            ?.value
        return Quantity(value, unit)
    }
}
