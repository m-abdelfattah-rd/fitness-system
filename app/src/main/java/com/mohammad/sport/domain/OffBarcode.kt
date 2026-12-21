package com.mohammad.sport.domain

/** Pure Kotlin, no Android, no network, no keys. Original code, no GPL copy. */

object Barcode {
    fun normalize(raw: String): String? {
        val digits = raw.trim().filter { it.isDigit() }
        if (digits.length != raw.trim().length) return null
        return when (digits.length) {
            8, 12, 13 -> if (checksumValid(digits)) digits else null
            else -> null
        }
    }
    fun checksumValid(code: String): Boolean {
        if (code.isEmpty() || !code.all { it.isDigit() }) return false
        val body = code.dropLast(1).reversed()
        var sum = 0
        for ((i, c) in body.withIndex()) sum += (c - '0') * if (i % 2 == 0) 3 else 1
        return (10 - sum % 10) % 10 == code.last() - '0'
    }
}

/** Sliding-window limiter. OFF limits: 15 reads/min, 10 searches/min. */
class RateLimiter(private val maxPerMinute: Int, private val clockMs: () -> Long) {
    private val hits = ArrayDeque<Long>()
    @Synchronized fun tryAcquire(): Boolean {
        val now = clockMs()
        while (hits.isNotEmpty() && now - hits.first() >= 60_000L) hits.removeFirst()
        if (hits.size >= maxPerMinute) return false
        hits.addLast(now); return true
    }
    @Synchronized fun retryAfterMs(): Long {
        val now = clockMs()
        while (hits.isNotEmpty() && now - hits.first() >= 60_000L) hits.removeFirst()
        return if (hits.size < maxPerMinute) 0L else 60_000L - (now - hits.first())
    }
}

data class OffProduct(
    val barcode: String,
    val name: String?,
    val brands: String?,
    val kcal100: Double?,
    val protein100: Double?,
    val carbs100: Double?,
    val fat100: Double?,
    val servingGrams: Double?
)

data class MappedFood(
    val id: String, val nameAr: String, val nameEn: String?,
    val kcal100: Double, val protein100: Double, val carbs100: Double, val fat100: Double,
    val defaultPortionGrams: Double?, val source: String, val barcode: String,
    val sourceLabel: String, val kind: String, val brand: String? = null
)

object OffFoodMapper {
    /** kcal comes from source only, never recalculated from macros. */
    fun map(p: OffProduct): MappedFood? {
        val kcal = p.kcal100 ?: return null
        if (kcal < 0.0 || kcal > 900.0) return null
        val name = p.name?.trim().takeUnless { it.isNullOrBlank() } ?: return null
        return MappedFood(
            id = "off:${p.barcode}", nameAr = name, nameEn = name,
            kcal100 = kcal, protein100 = p.protein100 ?: 0.0,
            carbs100 = p.carbs100 ?: 0.0, fat100 = p.fat100 ?: 0.0,
            defaultPortionGrams = p.servingGrams?.takeIf { it in 1.0..2000.0 },
            source = "OPEN_FOOD_FACTS", barcode = p.barcode,
            sourceLabel = "Open Food Facts (ODbL)", kind = "PRODUCT_LABEL",
            brand = p.brands?.substringBefore(',')?.trim()?.takeIf(String::isNotEmpty)
        )
    }
}

/** Minimal field extractor for OFF v3 product JSON. No external JSON lib. */
object OffJson {
    fun parseProduct(barcode: String, json: String): OffProduct? {
        if (!json.contains("\"product\"")) return null
        fun str(key: String): String? =
            Regex("\"" + Regex.escape(key) + "\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
                .find(json)?.groupValues?.get(1)
                ?.replace("\\\"", "\"")?.replace("\\/", "/")
        fun num(key: String): Double? =
            Regex("\"" + Regex.escape(key) + "\"\\s*:\\s*(-?[0-9]+(?:\\.[0-9]+)?)")
                .find(json)?.groupValues?.get(1)?.toDoubleOrNull()
        val kcal = num("energy-kcal_100g") ?: num("energy-kj_100g")?.div(4.184)
        return OffProduct(
            barcode = barcode,
            name = str("product_name_ar") ?: str("product_name"),
            brands = str("brands"),
            kcal100 = kcal,
            protein100 = num("proteins_100g"),
            carbs100 = num("carbohydrates_100g"),
            fat100 = num("fat_100g"),
            servingGrams = num("serving_quantity")
        )
    }
}

fun interface HttpTransport { fun get(url: String, userAgent: String): Pair<Int, String> }

sealed class OffResult {
    data class Found(val food: MappedFood, val fromCache: Boolean) : OffResult()
    data class NotFound(val barcode: String) : OffResult()
    data class RateLimited(val retryAfterMs: Long) : OffResult()
    data class Failed(val reason: String) : OffResult()
    object InvalidBarcode : OffResult()
}

/** One request per scan. Cache first, negative cache, no search-as-you-type. */
class OffClient(
    private val transport: HttpTransport,
    private val cache: BarcodeCache,
    clockMs: () -> Long,
    private val userAgent: String = "FitnessSystem/1.0 (personal use)"
) {
    private val readLimiter = RateLimiter(15, clockMs)
    private val searchLimiter = RateLimiter(10, clockMs)

    fun productByBarcode(rawBarcode: String): OffResult {
        val code = Barcode.normalize(rawBarcode) ?: return OffResult.InvalidBarcode
        cache.get(code)?.let { return OffResult.Found(it, fromCache = true) }
        if (cache.isNegative(code)) return OffResult.NotFound(code)
        if (!readLimiter.tryAcquire()) return OffResult.RateLimited(readLimiter.retryAfterMs())
        val url = "https://world.openfoodfacts.org/api/v3/product/$code.json" +
            "?fields=product_name,product_name_ar,brands,nutriments,serving_quantity"
        val (status, body) = try { transport.get(url, userAgent) }
            catch (e: Exception) { return OffResult.Failed(e.message ?: "network") }
        if (status == 404) { cache.putNegative(code); return OffResult.NotFound(code) }
        if (status !in 200..299) return OffResult.Failed("HTTP $status")
        val product = OffJson.parseProduct(code, body) ?: run {
            cache.putNegative(code); return OffResult.NotFound(code)
        }
        val food = OffFoodMapper.map(product) ?: return OffResult.Failed("missing kcal or name")
        cache.put(food)
        return OffResult.Found(food, fromCache = false)
    }

    /** Search is explicit-on-submit only. Returns URL after limit check, or null if limited. */
    fun searchUrl(query: String, pageSize: Int = 20): String? {
        if (query.isBlank()) return null
        if (!searchLimiter.tryAcquire()) return null
        val q = query.trim().replace(" ", "+")
        return "https://world.openfoodfacts.org/api/v3/search?q=$q&page_size=${pageSize.coerceIn(1, 50)}" +
            "&fields=code,product_name,product_name_ar,brands,nutriments,serving_quantity"
    }
}

/** LRU cache with TTL. Persistence adapter (Room) plugs in behind same API. */
class BarcodeCache(
    private val maxEntries: Int = 500,
    private val ttlMs: Long = 30L * 24 * 3600 * 1000,
    private val clockMs: () -> Long
) {
    private data class Entry(val food: MappedFood?, val atMs: Long)
    private val map = LinkedHashMap<String, Entry>(64, 0.75f, true)
    @Synchronized fun get(code: String): MappedFood? = fresh(code)?.food
    @Synchronized fun isNegative(code: String): Boolean = fresh(code)?.let { it.food == null } == true
    @Synchronized fun put(food: MappedFood) { map[food.barcode] = Entry(food, clockMs()); evict() }
    @Synchronized fun putNegative(code: String) { map[code] = Entry(null, clockMs()); evict() }
    @Synchronized fun size(): Int = map.size
    private fun fresh(code: String): Entry? {
        val e = map[code] ?: return null
        if (clockMs() - e.atMs > ttlMs) { map.remove(code); return null }
        return e
    }
    private fun evict() { while (map.size > maxEntries) map.remove(map.keys.first()) }
}
