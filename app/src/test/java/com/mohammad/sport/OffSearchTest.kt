package com.mohammad.sport

import com.mohammad.sport.domain.OffSearchJson
import com.mohammad.sport.domain.OffSearchRank
import com.mohammad.sport.domain.OffSearchUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** تيستات البحث الأونلاين: بناء الرابط، قراءة الرد، والمطابقة العربية. */
class OffSearchTest {

    private val response = """
        {"count":26,"page":1,"products":[
          {"code":"0032894022165","product_name":"فول مدمس جاهز للأكل","product_name_ar":"فول مدمس جاهز للأكل",
           "brands":"أمريكانا","serving_quantity":"200","serving_size":"200 g",
           "nutriments":{"energy-kcal_100g":100,"proteins_100g":6.5,"carbohydrates_100g":12,"fat_100g":3.2}},
          {"code":"5285001400164","product_name":"فول مدمس حر","brands":"",
           "nutriments":{"energy-kj_100g":423,"proteins_100g":7,"carbohydrates_100g":13,"fat_100g":2}},
          {"code":"0000000000000","product_name":"منتج من غير سعرات","nutriments":{}}
        ]}
    """.trimIndent()

    @Test
    fun `arabic term is percent-encoded in the search url`() {
        val url = OffSearchUrl.build("جبنة")
        assertNotNull(url)
        assertTrue(url!!.contains("search_terms=%D8%AC%D8%A8%D9%86%D8%A9"))
        assertTrue(url.contains("cgi/search.pl"))
        assertTrue(url.contains("json=1"))
    }

    @Test
    fun `folded url treats hamza and taa marbuta the same`() {
        assertEquals(OffSearchUrl.build("ارز"), OffSearchUrl.buildFolded("أرز"))
        assertEquals(OffSearchUrl.build("جبنه"), OffSearchUrl.buildFolded("جبنة"))
    }

    @Test
    fun `blank query builds no url`() {
        assertNull(OffSearchUrl.build("   "))
        assertNull(OffSearchUrl.buildFolded(""))
    }

    @Test
    fun `ranking folds arabic letters and tashkeel`() {
        assertEquals(1.0, OffSearchRank.score("فول مدمس", "فول مدمس", null), 0.001)
        assertEquals(0.8, OffSearchRank.score("جبنه", "جبنة قريش", null), 0.001)
        assertEquals(1.0, OffSearchRank.score("أرز أبيض", "ارز ابيض", null), 0.001)
        assertTrue(OffSearchRank.score("كَشْرِي", "كشري", null) == 1.0)
        assertEquals(0.0, OffSearchRank.score("شوكولاتة", "فول مدمس", null), 0.001)
    }

    @Test
    fun `parsing keeps arabic names and drops products without energy`() {
        val hits = OffSearchJson.parse("فول مدمس", response)
        assertEquals(2, hits.size)
        val first = hits.first()
        assertEquals("off:0032894022165", first.id)
        assertEquals("فول مدمس جاهز للأكل", first.name)
        assertEquals("أمريكانا", first.brand)
        assertEquals(100.0, first.kcal100, 0.001)
        assertEquals(200.0, first.portionGrams!!, 0.001)
        assertTrue(first.score > hits[1].score)
    }

    @Test
    fun `kj is converted when kcal is missing`() {
        val hit = OffSearchJson.parse("فول مدمس", response).first { it.id == "off:5285001400164" }
        assertEquals(423.0 / 4.184, hit.kcal100, 0.001)
    }

    @Test
    fun `broken json returns no hits instead of throwing`() {
        assertTrue(OffSearchJson.parse("فول", "<html>rate limited</html>").isEmpty())
    }
}
