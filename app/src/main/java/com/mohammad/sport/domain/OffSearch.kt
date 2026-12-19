package com.mohammad.sport.domain

import java.net.URLEncoder
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonPrimitive

/**
 * بحث بالاسم على Open Food Facts، عربي أولاً.
 *
 * الـAPI المختار: `https://world.openfoodfacts.org/cgi/search.pl` (بحث بالاسم).
 * السبب: جرّبناه فعلاً وردّ بعدد نتايج صح وكلمات عربية (`فول مدمس` → 26 منتج
 * بأسماء عربية من أمريكانا ولونا وكاليفورنيا جاردن). البدائل اللي جُرّبت:
 * `api/v2/search?search_terms=` بيتجاهل الكلمة ويرجّع القاعدة كلها (4.9 مليون)،
 * و`api/v3/search` مش موجود. الـAPI القديم ده بيسمح بـ10 عمليات بحث في الدقيقة.
 *
 * الأصل كله هنا: بناء الـURL، قراءة الرد، وترتيب النتايج. مفيش Android ولا شبكة،
 * عشان الكود يختبر من غير جهاز.
 */
@Serializable
data class FoodHit(
    val id: String,
    val name: String,
    val nameEn: String? = null,
    val brand: String? = null,
    val barcode: String? = null,
    val kcal100: Double,
    val protein100: Double = 0.0,
    val carbs100: Double = 0.0,
    val fat100: Double = 0.0,
    val portionGrams: Double? = null,
    val portionLabel: String? = null,
    val source: String = "OPEN_FOOD_FACTS",
    val sourceLabel: String = "Open Food Facts (ODbL)",
    val fromCache: Boolean = false,
    val score: Double = 0.0
)

/** روابط بحث Open Food Facts. */
object OffSearchUrl {
    const val HOST = "https://world.openfoodfacts.org"
    private const val FIELDS =
        "code,product_name,product_name_ar,brands,nutriments,serving_quantity,serving_size"

    /** الرابط كما هو بالنص اللي المستخدم كتبه، عشان فهرس OFF يلاقي التهجئة اللي عنده. */
    fun build(query: String, pageSize: Int = 20): String? = buildFor(query, pageSize, folded = false)

    /**
     * نفس البحث بالتهجئة المطبّعة (أ/إ/آ→ا، ة→ه، ى→ي، بدون تشكيل).
     * بنستخدمه كإعادة محاولة واحدة لو النص الأصلي رجّع صفر.
     */
    fun buildFolded(query: String, pageSize: Int = 20): String? = buildFor(query, pageSize, folded = true)

    private fun buildFor(query: String, pageSize: Int, folded: Boolean): String? {
        val term = if (folded) ArabicText.normalize(query) else query.trim()
        if (term.isBlank()) return null
        val encoded = URLEncoder.encode(term, "UTF-8")
        val size = pageSize.coerceIn(1, 50)
        return "$HOST/cgi/search.pl?search_terms=$encoded&search_simple=1&action=process&json=1" +
            "&page_size=$size&fields=$FIELDS"
    }
}

/** درجة المطابقة بين كلمة البحث والاسم، على النص المطبّع. */
object OffSearchRank {
    fun score(query: String, name: String?, nameEn: String?): Double {
        val q = ArabicText.normalize(query)
        if (q.isBlank()) return 0.0
        var best = 0.0
        for (raw in listOfNotNull(name, nameEn)) {
            val n = ArabicText.normalize(raw)
            if (n.isBlank()) continue
            val value = when {
                n == q -> 1.0
                n.startsWith(q) || n.split(' ').any { it == q } -> 0.8
                n.contains(q) -> 0.5
                q.split(' ').filter { it.length >= 2 }.let { parts -> parts.isNotEmpty() && parts.all { n.contains(it) } } -> 0.4
                else -> 0.0
            }
            if (value > best) best = value
        }
        return best
    }
}

@Serializable
private data class OffSearchResponse(
    val products: List<OffSearchProduct> = emptyList()
)

@Serializable
private data class OffSearchProduct(
    val code: String = "",
    @SerialName("product_name") val productName: String? = null,
    @SerialName("product_name_ar") val productNameAr: String? = null,
    val brands: String? = null,
    @SerialName("serving_quantity") val servingQuantity: JsonElement? = null,
    @SerialName("serving_size") val servingSize: String? = null,
    val nutriments: OffNutriments = OffNutriments()
)

/**
 * قيم OFF بتيجي أحياناً رقم وأحياناً نص فاضي، فبنقراها كـJsonElement
 * وبنحوّلها بنفسنا بدل ما الرد كله يفشل.
 */
@Serializable
private data class OffNutriments(
    @SerialName("energy-kcal_100g") val energyKcal100g: JsonElement? = null,
    @SerialName("energy-kj_100g") val energyKj100g: JsonElement? = null,
    @SerialName("proteins_100g") val proteins100g: JsonElement? = null,
    @SerialName("carbohydrates_100g") val carbs100g: JsonElement? = null,
    @SerialName("fat_100g") val fat100g: JsonElement? = null
)

/** قراءة رد البحث وتحويله لنتايج جاهزة. بترجع قائمة فاضية لو الرد مش JSON مفهوم. */
object OffSearchJson {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    fun parse(query: String, body: String): List<FoodHit> {
        val response = runCatching { json.decodeFromString<OffSearchResponse>(body) }.getOrNull()
            ?: return emptyList()
        return response.products.mapNotNull { product -> toHit(query, product) }
            .filter { it.score > 0.0 }
            .sortedByDescending { it.score }
    }

    private fun toHit(query: String, product: OffSearchProduct): FoodHit? {
        val barcode = product.code.trim()
        if (barcode.isEmpty()) return null
        val nameAr = product.productNameAr?.trim()?.takeIf(String::isNotEmpty)
        val namePlain = product.productName?.trim()?.takeIf(String::isNotEmpty)
        val name = nameAr ?: namePlain ?: return null
        val kcal = num(product.nutriments.energyKcal100g)
            ?: num(product.nutriments.energyKj100g)?.div(4.184)
            ?: return null
        if (!kcal.isFinite() || kcal <= 0.0 || kcal > 900.0) return null
        val score = OffSearchRank.score(query, nameAr, namePlain) +
            if (nameAr != null) 0.1 else 0.0
        return FoodHit(
            id = "off:$barcode",
            name = name,
            nameEn = namePlain,
            brand = product.brands?.substringBefore(',')?.trim()?.takeIf(String::isNotEmpty),
            barcode = barcode,
            kcal100 = kcal,
            protein100 = num(product.nutriments.proteins100g)?.takeIf { it >= 0.0 } ?: 0.0,
            carbs100 = num(product.nutriments.carbs100g)?.takeIf { it >= 0.0 } ?: 0.0,
            fat100 = num(product.nutriments.fat100g)?.takeIf { it >= 0.0 } ?: 0.0,
            portionGrams = servingGrams(product.servingQuantity, product.servingSize),
            portionLabel = product.servingSize?.trim()?.takeIf(String::isNotEmpty)?.take(24),
            score = score
        )
    }

    /** OFF بيرجّع أرقام كنصوص أحياناً، وبيرجّع "" للمجهول. */
    private fun num(element: JsonElement?): Double? = runCatching {
        element?.jsonPrimitive?.content?.replace(',', '.')?.toDoubleOrNull()
    }.getOrNull()?.takeIf { it.isFinite() }

    private fun servingGrams(quantity: JsonElement?, sizeText: String?): Double? {
        val fromField = runCatching { quantity?.jsonPrimitive?.content?.toDoubleOrNull() }.getOrNull()
        val grams = fromField ?: Regex("([0-9]+(?:[.,][0-9]+)?)\\s*(g|جم|غرام)\\b", RegexOption.IGNORE_CASE)
            .find(sizeText.orEmpty())?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()
        return grams?.takeIf { it.isFinite() && it in 1.0..2000.0 }
    }
}
