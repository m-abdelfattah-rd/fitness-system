package com.mohammad.sport

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.mohammad.sport.data.FoodCatalog
import com.mohammad.sport.domain.FoodParser
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Scoreboard: 63 realistic Egyptian Arabic queries against the real parser
 * and the real 240-row catalog. Prints top-1 accuracy and every miss.
 * The floor is a count, not a percentage: 56 of 63 is 88.888…%, so a rounded
 * 88.9 floor would fail on the very number it was derived from. It only ratchets up.
 * The five dataset gaps the food audit named (حواوشي، بطاطس مقلية، رز بشعرية،
 * كفتة، سلطة) now have catalog rows, so they are scored like any other food.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FoodScoreboardTest {

    private val fixture: List<Pair<String, String>> = listOf(
        "فول مدمس" to "fdc:173753",
        "طعمية" to "eg:taameya-fried",
        "فلافل" to "eg:taameya-fried",
        "كشري" to "eg:koshary-cooked-model",
        "ملوخية" to "eg:molokhia-broth-model",
        "فراخ مشوية" to "fdc:171054",
        "رز بشعرية" to "eg:rice-vermicelli-model",
        "بطاطس مقلية" to "eg:batatis-fried-model",
        "عيش بلدي" to "eg:baladi-brown",
        "خبز بلدي" to "eg:baladi-brown",
        "بيض مسلوق" to "fdc:173424",
        "جبنة قريش" to "eg:kareish-ezbetna",
        "جبنة رومي" to "off:6224009414840",
        "عدس" to "fdc:172421",
        "شوربة عدس" to "fdc:172421",
        "مكرونة" to "fdc:168928",
        "لحمة مفرومة" to "fdc:171796",
        "سمك بلطي" to "fdc:175177",
        "تونة" to "fdc:173708",
        "زبادي" to "fdc:171284",
        "لبن" to "fdc:172217",
        "شاي" to "fdc:173227",
        "قهوة" to "fdc:171890",
        "تمر" to "fdc:171726",
        "موز" to "fdc:173944",
        "تفاح" to "fdc:171688",
        "برتقال" to "fdc:169097",
        "خيار" to "fdc:168409",
        "طماطم" to "fdc:170457",
        "حمص" to "fdc:173757",
        "٢٠٠ جرام فراخ" to "fdc:171054",
        "200 جرام رز" to "fdc:168932",
        "كوباية رز" to "fdc:168932",
        "٢ كوباية لبن" to "fdc:172217",
        "معلقة سكر" to "fdc:169655",
        "٣ معالق زيت زيتون" to "fdc:171413",
        "رغيف عيش بلدي" to "eg:baladi-brown",
        "٢ بيضة" to "fdc:173424",
        "نص فرخة" to "fdc:171054",
        "ربع كيلو لحمة" to "fdc:171796",
        "١ كيلو بطاطس" to "fdc:170440",
        "٥٠٠ جرام فول" to "fdc:173753",
        "شريحة جبنة رومي" to "off:6224009414840",
        "طبق كشري" to "eg:koshary-cooked-model",
        "علبة تونة" to "fdc:173708",
        "دجاج مشوي" to "fdc:171054",
        "أرز أبيض" to "fdc:168932",
        "جبنه قريش" to "eg:kareish-ezbetna",
        "طعميه" to "eg:taameya-fried",
        "ملوخيه بالفراخ" to "eg:molokhia-broth-model",
        "بطاطا مقلية" to "eg:batatis-fried-model",
        "فرخة مشوية" to "fdc:171054",
        "بيض مقلي" to "fdc:173423",
        "فول سادة" to "fdc:173753",
        "كشري مصري" to "eg:koshary-cooked-model",
        "رز أبيض" to "fdc:168932",
        "شوربة فراخ" to "fdc:172884",
        "جمبري" to "fdc:171971",
        "٣ جمبري" to "fdc:171971",
        "٢ ملوخية" to "eg:molokhia-broth-model",
        "حواوشي" to "eg:hawawshi-cooked-model",
        "كفتة" to "eg:kofta-grilled-model",
        "سلطة" to "eg:salad-green-model"
    )

    @Test
    fun egyptianScoreboard() {
        val ctx: Context = ApplicationProvider.getApplicationContext()
        val foods = ctx.assets.open("egypt-food-offline.json")
            .bufferedReader().use { FoodCatalog.read(it.readText()) }.foods
        var correct = 0
        for ((query, expectedId) in fixture) {
            val top = FoodParser.parse(query, foods).firstOrNull()
            if (top?.food?.id == expectedId) {
                correct++
            } else {
                println("MISS: $query -> ${top?.food?.id} ${top?.food?.nameAr} (expected $expectedId)")
            }
        }
        val pct = correct * 100.0 / fixture.size
        println("SCOREBOARD accuracy = $correct/${fixture.size} = ${"%.1f".format(pct)}%")
        assertTrue("accuracy $correct/${fixture.size} is below the floor $FLOOR_CORRECT/$FIXTURE",
            correct >= FLOOR_CORRECT)
    }

    private companion object {
        // Ratchet on the count. 56/63 = 88.888…%, and a floor written as a rounded
        // percentage fails at the exact number it was measured from.
        const val FLOOR_CORRECT = 56
        const val FIXTURE = 63
    }
}
