package com.mohammad.sport

import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.domain.ArabicText
import com.mohammad.sport.domain.FoodParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodParserTest {

    private val foods = listOf(
        FoodEntity("1", "فراخ مشوية", "grilled chicken", 165.0, 31.0, 0.0, 3.6, 150.0),
        FoodEntity("2", "رز ابيض مطبوخ", "white rice", 130.0, 2.7, 28.0, 0.3, 150.0),
        FoodEntity("3", "بيض مسلوق", "boiled egg", 155.0, 13.0, 1.1, 11.0, 55.0),
        FoodEntity("4", "عيش بلدي", "baladi bread", 250.0, 8.0, 50.0, 1.5, 90.0)
    )

    @Test
    fun normalizeRemovesDiacriticsAndAlefVariants() {
        assertEquals("ارز ابيض", ArabicText.normalize("أرزٌ أبيض"))
    }

    @Test
    fun explicitGrams() {
        val r = FoodParser.parse("200 جرام فراخ", foods)
        assertTrue(r.isNotEmpty())
        assertEquals("1", r.first().food.id)
        assertEquals(200.0, requireNotNull(r.first().grams), 0.01)
    }

    @Test
    fun defaultPortionWhenNoNumber() {
        val r = FoodParser.parse("رز", foods)
        assertEquals(150.0, requireNotNull(r.first().grams), 0.01)
    }

    @Test
    fun countTimesPortion() {
        val r = FoodParser.parse("2 بيض", foods)
        assertEquals(110.0, requireNotNull(r.first().grams), 0.01)
    }

    @Test
    fun countTimesPortionPicksTheRightFood() {
        // regression: "ابيض" contains "بيض" and used to tie, so rice won over egg
        val r = FoodParser.parse("2 بيض", foods)
        assertEquals("3", r.first().food.id)
    }

    @Test
    fun unrelatedTextGivesNothing() {
        assertTrue(FoodParser.parse("قهوة بالحليب", foods).isEmpty())
    }
    @Test
    fun aliasesRespectFullEggTokenAndAlifNormalization() {
        val rice = foods[1].copy(nameAr = "رز مطبوخ", nameEn = null, aliasesAr = listOf("أبيض"))
        val egg = foods[2].copy(nameAr = "صنف إفطار", nameEn = null, aliasesAr = listOf("بيض"))
        assertEquals(egg.id, FoodParser.parse("2 بَيض", listOf(rice, egg)).first().food.id)
        assertEquals(rice.id, FoodParser.parse("أبيض", listOf(egg, rice)).first().food.id)
    }

    @Test
    fun fractionalCountTimesPortion() {
        // regression: "0.5 بيض" used to become 0.5 raw grams
        val r = FoodParser.parse("0.5 بيض", foods)
        assertEquals(27.5, requireNotNull(r.first().grams), 0.01)
    }

    @Test
    fun easternNumeralsAndThousands() {
        assertEquals(27.5, requireNotNull(FoodParser.parse("٠٫٥ بيض", foods).first().grams), 0.01)
        assertEquals("1234", ArabicText.normalize("١٬٢٣٤"))
    }

    @Test
    fun latinThousandsComma() {
        assertEquals("1234", ArabicText.normalize("1,234"))
        assertTrue(FoodParser.hasInvalidQuantity("-2 بيض"))
        assertTrue(FoodParser.hasInvalidQuantity("0 فراخ"))
    }

    @Test
    fun latinDecimalComma() {
        // PR #16 rule: 1,5 = 1.5, so 1.5 eggs x 55g portion = 82.5g
        assertEquals("1.5", ArabicText.normalize("1,5"))
        assertTrue(!FoodParser.hasInvalidQuantity("1,5 بيض"))
        val r = FoodParser.parse("1,5 بيض", foods)
        assertEquals("3", r.first().food.id)
        assertEquals(82.5, requireNotNull(r.first().grams), 0.01)
    }

    @Test
    fun explicitLocalizedQuantityUsesThousandsCommaAndDecimalPoint() {
        assertEquals(1234.5, requireNotNull(FoodParser.parse("1,234.5 جرام فراخ", foods).first().grams), 0.01)
        assertEquals(1234.5, requireNotNull(FoodParser.parse("١٬٢٣٤٫٥ جرام فراخ", foods).first().grams), 0.01)
    }

    @Test
    fun missingDatasetPortionDoesNotInventOne() {
        val foodWithoutPortion = foods.first().copy(defaultPortionGrams = null)
        val result = FoodParser.parse("فراخ", listOf(foodWithoutPortion)).first()
        assertNull(result.grams)
    }
}
