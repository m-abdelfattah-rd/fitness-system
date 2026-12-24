package com.mohammad.sport

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.mohammad.sport.data.FoodCatalog
import com.mohammad.sport.domain.FoodParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Scoreboard: 60 realistic Egyptian Arabic queries against the real parser
 * and the real catalog asset. Prints top-1 accuracy and every miss, and
 * asserts the parsed grams for every quantity-bearing query (explicit-unit
 * grams derived from FoodParser's unit table; portion counts as a multiple
 * of the food's defaultPortionGrams). A correct food with wrong grams fails.
 *
 * FLOOR honesty: 81.0 is the historical baseline floor (49/60 = 81.7% before
 * the food-domain fixes), NOT a verified current value. It must not be
 * raised by guessing: run this test in CI, read the printed
 * "SCOREBOARD accuracy = n/60 = x%" line, and set FLOOR to that x in the
 * same PR as any fix that improves it (ratchet: floor = true current).
 * Until that run is read, the gap between 81.0 and the true score is
 * unmeasured headroom a regression could silently consume.
 *
 * Not in this fixture (no expected id asserted here): حواوشي, كفتة.
 * رز بشعرية IS scored below (fdc:168932).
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
        "رز بشعرية" to "fdc:168932",
        "بطاطس مقلية" to "fdc:170440",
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
        "بطاطا مقلية" to "fdc:170440",
        "فرخة مشوية" to "fdc:171054",
        "بيض مقلي" to "fdc:173423",
        "فول سادة" to "fdc:173753",
        "كشري مصري" to "eg:koshary-cooked-model",
        "رز أبيض" to "fdc:168932",
        "شوربة فراخ" to "fdc:172884",
        "جمبري" to "fdc:171971",
        "٣ جمبري" to "fdc:171971",
        "٢ ملوخية" to "eg:molokhia-broth-model"
    )

    // Explicit-unit queries: expected grams follow directly from the unit
    // table in FoodParser (جرام=1, كيلو=1000, كوباية=240, معلقة=15,
    // شريحة=30), independent of the catalog row's portion.
    private val expectedGrams: Map<String, Double> = mapOf(
        "٢٠٠ جرام فراخ" to 200.0,
        "200 جرام رز" to 200.0,
        "كوباية رز" to 240.0,
        "٢ كوباية لبن" to 480.0,
        "معلقة سكر" to 15.0,
        "٣ معالق زيت زيتون" to 45.0,
        "ربع كيلو لحمة" to 250.0,
        "١ كيلو بطاطس" to 1000.0,
        "٥٠٠ جرام فول" to 500.0,
        "شريحة جبنة رومي" to 30.0
    )

    // Count/portion queries: grams must be this multiple of the matched
    // food's defaultPortionGrams (100 g fallback in FoodParser.gramsFor).
    // This is what stops "٣ جمبري" passing as 3 grams instead of 3 shrimp.
    private val expectedPortions: Map<String, Double> = mapOf(
        "رغيف عيش بلدي" to 1.0,
        "٢ بيضة" to 2.0,
        "نص فرخة" to 0.5,
        "طبق كشري" to 1.0,
        "علبة تونة" to 1.0,
        "٣ جمبري" to 3.0,
        "٢ ملوخية" to 2.0
    )

    @Test
    fun egyptianScoreboard() {
        val ctx: Context = ApplicationProvider.getApplicationContext()
        val foods = ctx.assets.open("egypt-food-offline.json")
            .bufferedReader().use { FoodCatalog.read(it.readText()) }.foods

        // Fixture integrity: a broken fixture must fail as a fixture break,
        // not masquerade as parser misses.
        assertEquals("fixture size changed; update FLOOR math and this guard together", 60, fixture.size)
        assertEquals("duplicate queries in fixture", fixture.size, fixture.map { it.first }.toSet().size)
        val catalogIds = foods.map { it.id }.toSet()
        val missingIds = fixture.map { it.second }.filter { it !in catalogIds }.distinct()
        assertTrue("fixture expects ids absent from catalog (fixture break, not a miss): $missingIds", missingIds.isEmpty())
        val fixtureQueries = fixture.map { it.first }.toSet()
        assertTrue("grams expectations for non-fixture queries", fixtureQueries.containsAll(expectedGrams.keys))
        assertTrue("portion expectations for non-fixture queries", fixtureQueries.containsAll(expectedPortions.keys))

        var correct = 0
        var gramsChecked = 0
        val gramsFailures = mutableListOf<String>()
        for ((query, expectedId) in fixture) {
            val top = FoodParser.parse(query, foods).firstOrNull()
            if (top?.food?.id != expectedId) {
                println("MISS: $query -> ${top?.food?.id} ${top?.food?.nameAr} (expected $expectedId)")
                continue
            }
            correct++
            val expected = expectedGrams[query]
                ?: expectedPortions[query]?.times(top.food.defaultPortionGrams ?: 100.0)
            if (expected != null) {
                gramsChecked++
                if (kotlin.math.abs(top.grams - expected) > 0.001) {
                    gramsFailures += "$query -> ${top.grams}g (expected ${expected}g)"
                }
            }
        }
        val pct = correct * 100.0 / fixture.size
        println("SCOREBOARD accuracy = $correct/${fixture.size} = ${"%.1f".format(pct)}%")
        println("SCOREBOARD grams checked = $gramsChecked, failures = ${gramsFailures.size}")
        assertTrue("grams failures: $gramsFailures", gramsFailures.isEmpty())
        assertTrue("accuracy $pct below floor $FLOOR", pct >= FLOOR)
    }

    private companion object {
        // Historical baseline floor only; see class doc for the ratchet step
        // that replaces it with the true current score from a CI run.
        const val FLOOR = 81.0
    }
}
