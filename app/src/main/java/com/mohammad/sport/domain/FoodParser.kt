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
        s = s.replace(Regex("(?<=\\d)[.,](?=\\d)"), "\u0001")
        s = s.replace(Regex("(?<!\\d)[.,](?=\\d)"), "0\u0001")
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
    val grams: Double,
    val score: Double
)

private data class Quantity(val value: Double, val unitGrams: Double?)

object FoodParser {

    private val numberRegex = Regex("[0-9]+([.,][0-9]+)?")

    // Longest key wins, and a unit only counts when it ends at a word boundary,
    // so "٣ جمبري" is three shrimp, not three grams ("جم" prefix), and
    // "٢ ملوخية" is two portions, not two millilitres ("مل" prefix).
    private val units: Map<String, Double> = mapOf(
        "جرام" to 1.0, "جم" to 1.0, "غرام" to 1.0, "g" to 1.0, "gram" to 1.0,
        "كيلو" to 1000.0, "كجم" to 1000.0, "kg" to 1000.0,
        "لتر" to 1000.0, "مل" to 1.0, "ml" to 1.0,
        "كوبايات" to 240.0, "كوبايه" to 240.0, "كوب" to 240.0, "cup" to 240.0,
        "معلقه صغيره" to 5.0, "ملعقه صغيره" to 5.0,
        "معالق" to 15.0, "ملعقه" to 15.0, "معلقه" to 15.0, "tbsp" to 15.0,
        "شرايح" to 30.0, "شريحه" to 30.0, "slice" to 30.0
    )

    private val quantityWords: Map<String, Double> = mapOf(
        "نص" to 0.5, "نصف" to 0.5, "ربع" to 0.25, "تلت" to 1.0 / 3.0, "ثلث" to 1.0 / 3.0,
        "واحد" to 1.0, "واحده" to 1.0, "اتنين" to 2.0, "اثنين" to 2.0,
        "تلاته" to 3.0, "ثلاثه" to 3.0, "اربعه" to 4.0, "خمسه" to 5.0
    )

    private val fractionRegex = Regex("([0-9]+)/([0-9]+)")

    // "الفراخ" should match "فراخ" exactly, not as a substring.
    private fun stripAl(token: String): String =
        if (token.length > 4 && token.startsWith("ال")) token.substring(2) else token

    fun parse(text: String, foods: List<FoodEntity>, limit: Int = 5): List<FoodCandidate> {
        val norm = ArabicText.normalize(text)
        if (norm.isBlank()) return emptyList()
        val allTokens = norm.split(' ').filter { it.isNotBlank() }
        if (allTokens.isEmpty()) return emptyList()
        val quantity = extractQuantity(norm)
        // Quantity/unit/number tokens are not food words: keeping them in the
        // denominator made ranking depend on phrasing ("٥٠٠ جرام فول" topped
        // طعمية, whose alias contains فول).
        val qTokens = allTokens
            .filter { t -> t.none { it.isDigit() } && t !in units && t !in quantityWords }
            .map(::stripAl)
            .ifEmpty { allTokens.map(::stripAl) }

        val scored = foods.filterNot(FoodDatasetUpgrade::isDeprecated).mapNotNull { food ->
            val names = listOfNotNull(food.nameAr, food.nameEn) + food.aliasesAr
            // A hit in the food's own name outweighs a hit in an alias.
            val nameTokens = listOfNotNull(food.nameAr, food.nameEn)
                .flatMap(ArabicText::tokens).map(::stripAl).distinct()
            val aliasTokens = food.aliasesAr
                .flatMap(ArabicText::tokens).map(::stripAl).distinct()
            if (nameTokens.isEmpty() && aliasTokens.isEmpty()) return@mapNotNull null
            var hits = 0.0
            for (q in qTokens) {
                if (q.length < 2) continue
                var best = 0.0
                for (n in nameTokens) {
                    if (n == q) best = maxOf(best, 1.0)
                    else if (n.contains(q) || q.contains(n)) best = maxOf(best, 0.5)
                }
                for (n in aliasTokens) {
                    if (n == q) best = maxOf(best, 0.8)
                    else if (n.contains(q) || q.contains(n)) best = maxOf(best, 0.4)
                }
                hits += best
            }
            if (hits <= 0.0) return@mapNotNull null
            val exactPhrase = names.map(ArabicText::normalize).any { it.isNotBlank() && (" $norm ").contains(" $it ") }
            val score = hits / qTokens.size + if (exactPhrase) 0.5 else 0.0
            FoodCandidate(food, gramsFor(food, quantity), score)
        }
        return collapseUserCopies(scored.sortedByDescending { it.score }).take(limit)
    }

    // #206: a USER_COPY row and its original share a name, so both match the
    // same text search; show one row, the copy. #203 (copyOfId) is not on
    // main yet, so the link is read from the convention #203 already uses:
    // source = "USER_COPY" and id = "user-copy:<originalId>". That stays
    // correct after #203 merges; no migration and no ranking change.
    private fun collapseUserCopies(sorted: List<FoodCandidate>): List<FoodCandidate> {
        val originalIds = sorted.mapNotNull { candidate ->
            val food = candidate.food
            if (food.source != "USER_COPY" || !food.id.startsWith("user-copy:")) null
            else food.id.removePrefix("user-copy:").takeIf { it.isNotBlank() }
        }.toSet()
        if (originalIds.isEmpty()) return sorted
        return sorted.filterNot { it.food.id in originalIds }
    }

    private fun gramsFor(food: FoodEntity, quantity: Quantity?): Double {
        val portion = food.defaultPortionGrams ?: 100.0
        if (quantity == null) return portion
        val unitGrams = quantity.unitGrams
        return when {
            unitGrams != null -> quantity.value * unitGrams
            quantity.value in 0.0..20.0 -> quantity.value * portion
            else -> quantity.value
        }
    }

    private fun unitAfter(rest: String): Double? = units.entries
        .filter { (key, _) ->
            rest.startsWith(key) &&
                (rest.length == key.length || !rest[key.length].isLetterOrDigit())
        }
        .maxByOrNull { it.key.length }
        ?.value

    private fun extractQuantity(norm: String): Quantity? {
        fractionRegex.find(norm)?.let { f ->
            val den = f.groupValues[2].toDouble()
            if (den != 0.0) {
                val rest = norm.substring(f.range.last + 1).trim()
                return Quantity(f.groupValues[1].toDouble() / den, unitAfter(rest))
            }
        }
        val match = numberRegex.find(norm)
        if (match == null) {
            // Quantity words and bare units: "نص كوباية رز" = 120 g,
            // "كوباية رز" = one cup, "ربع فرخة" = a quarter portion.
            val tokens = norm.split(' ').filter { it.isNotBlank() }
            val word = tokens.firstOrNull()?.let { quantityWords[it] }
            if (word != null) {
                val rest = tokens.drop(1).joinToString(" ")
                return Quantity(word, unitAfter(rest))
            }
            unitAfter(norm)?.let { return Quantity(1.0, it) }
            return null
        }
        val value = match.value.replace(',', '.').toDoubleOrNull() ?: return null
        val rest = norm.substring(match.range.last + 1).trim()
        return Quantity(value, unitAfter(rest))
    }
}
