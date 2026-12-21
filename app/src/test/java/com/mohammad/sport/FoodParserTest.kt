package com.mohammad.sport

import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.domain.ArabicText
import com.mohammad.sport.domain.FoodParser
import org.junit.Assert.assertEquals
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
        assertEquals(200.0, r.first().grams, 0.01)
    }

    @Test
    fun defaultPortionWhenNoNumber() {
        val r = FoodParser.parse("رز", foods)
        assertEquals(150.0, r.first().grams, 0.01)
    }

    @Test
    fun countTimesPortion() {
        val r = FoodParser.parse("2 بيض", foods)
        assertEquals(110.0, r.first().grams, 0.01)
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
        assertEquals(27.5, r.first().grams, 0.01)
    }

    @Test
    fun easternNumeralsAndThousands() {
        assertEquals(27.5, FoodParser.parse("٠٫٥ بيض", foods).first().grams, 0.01)
        assertEquals("1234", ArabicText.normalize("١٬٢٣٤"))
    }

    @Test
    fun latinThousandsComma() {
        assertEquals("1234", ArabicText.normalize("1,234"))
        assertEquals("1.5", ArabicText.normalize("1,5"))
    }

    @Test
    fun unitPrefixIsNotAUnit() {
        // "جم" in جمبري and "مل" in ملوخية are food names, not units.
        val shrimp = foods[0].copy(id = "5", nameAr = "جمبري مطبوخ", nameEn = null, defaultPortionGrams = 22.0)
        assertEquals(66.0, FoodParser.parse("٣ جمبري", listOf(shrimp)).first().grams, 0.01)
        val molokhia = foods[0].copy(id = "6", nameAr = "ملوخية مطبوخة", nameEn = null, defaultPortionGrams = 240.0)
        assertEquals(480.0, FoodParser.parse("٢ ملوخية", listOf(molokhia)).first().grams, 0.01)
    }

    @Test
    fun quantityWordsAndBareUnits() {
        assertEquals(120.0, FoodParser.parse("نص كوباية رز", foods).first().grams, 0.01)
        assertEquals(240.0, FoodParser.parse("كوباية رز", foods).first().grams, 0.01)
        assertEquals(37.5, FoodParser.parse("ربع فراخ", foods).first().grams, 0.01)
        assertEquals(110.0, FoodParser.parse("اتنين بيض", foods).first().grams, 0.01)
    }

    @Test
    fun fractionsAndLeadingDecimal() {
        assertEquals(120.0, FoodParser.parse("١/٢ كوباية رز", foods).first().grams, 0.01)
        assertEquals(120.0, FoodParser.parse(".٥ كوباية رز", foods).first().grams, 0.01)
    }

    @Test
    fun egyptianUnits() {
        val milk = foods[0].copy(id = "7", nameAr = "لبن كامل", nameEn = null, defaultPortionGrams = 244.0)
        assertEquals(1000.0, FoodParser.parse("١ لتر لبن", listOf(milk)).first().grams, 0.01)
        val sugar = foods[0].copy(id = "8", nameAr = "سكر أبيض", nameEn = null, defaultPortionGrams = 4.2)
        assertEquals(10.0, FoodParser.parse("٢ معلقة صغيرة سكر", listOf(sugar)).first().grams, 0.01)
        assertEquals(45.0, FoodParser.parse("٣ معالق سكر", listOf(sugar)).first().grams, 0.01)
    }

    @Test
    fun quantityTokensDoNotPolluteRanking() {
        val taameya = foods[0].copy(id = "9", nameAr = "طعمية مقلية", nameEn = null, aliasesAr = listOf("فلافل فول"))
        val foul = foods[0].copy(id = "10", nameAr = "فول مدمس", nameEn = null, aliasesAr = listOf("فول سادة"))
        assertEquals("10", FoodParser.parse("٥٠٠ جرام فول", listOf(taameya, foul)).first().food.id)
    }

    @Test
    fun userCopyHidesItsOriginalInTextSearch() {
        val original = foods[0].copy(source = "SEED")
        val copy = original.copy(id = "personal-1", kcal100 = 180.0, source = "USER_COPY", copyOfId = "1")
        val r = FoodParser.parse("فراخ مشوية", listOf(original, copy))
        assertEquals(1, r.size)
        assertEquals("personal-1", r.first().food.id)
        assertEquals(180.0, r.first().food.kcal100, 0.01)
    }

    @Test
    fun originalShowsWhenThereIsNoUserCopy() {
        val original = foods[0].copy(source = "SEED")
        val r = FoodParser.parse("فراخ مشوية", listOf(original))
        assertEquals(1, r.size)
        assertEquals("1", r.first().food.id)
    }

    @Test
    fun differentFoodsAreNotMergedByUserCopyDedupe() {
        val original = foods[0].copy(source = "SEED")
        val copy = original.copy(id = "personal-1", source = "USER_COPY", copyOfId = "1")
        val other = foods[0].copy(id = "2", nameAr = "فراخ محمرة", nameEn = null, source = "SEED")
        val r = FoodParser.parse("فراخ", listOf(original, copy, other))
        assertEquals(setOf("personal-1", "2"), r.map { it.food.id }.toSet())
    }

    @Test
    fun definiteArticleMatchesExactly() {
        assertEquals("1", FoodParser.parse("الفراخ", foods).first().food.id)
        assertEquals(1.0, FoodParser.parse("الفراخ", foods).first().score, 0.01)
    }
}
