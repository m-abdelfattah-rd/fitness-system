package com.mohammad.sport.data

import com.mohammad.sport.domain.FoodHit
import com.mohammad.sport.domain.HttpTransport
import com.mohammad.sport.domain.OffSearchJson
import com.mohammad.sport.domain.OffSearchRank
import com.mohammad.sport.domain.OffSearchUrl
import com.mohammad.sport.domain.RateLimiter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * بحث الأكل الأونلاين + الكاش المحلي.
 *
 * الترتيب: الكاش المحلي الأول (بيشتغل من غير نت)، وبعده الشبكة لو مسموح
 * والكاش قديم. كل منتج راجع بيتخزن في `off_product` فبيبقى قابل للبحث أوفلاين
 * بعد كده، وكل استعلام بيتخزن في `search_cache` بصلاحية 7 أيام.
 *
 * سقف الكاش: 2000 منتج (الأقدم بـ`fetched_at` بيتشال) و300 استعلام.
 * الأكل اللي المستخدم سجّله مش بيتأثر بالتنظيف: `meal_entry` بياخد نسخة من
 * القيم وقت التسجيل، والـseed نفسه في `assets/egypt-food-offline.json`.
 */
class OffSearchRepository(
    private val db: AppDb,
    private val transport: HttpTransport,
    private val clock: () -> Long = System::currentTimeMillis,
    private val userAgent: String = "FitnessSystem/1.0 (personal use; github.com/m-abdelfattah-rd)"
) {
    private val dao: OffSearchDao get() = db.offSearchDao()
    private val limiter = RateLimiter(SEARCHES_PER_MINUTE, clock)
    private val json = Json { encodeDefaults = true }

    /** بحث محلي فقط: من غير شبكة خالص. */
    suspend fun searchCached(query: String, limit: Int = 20): List<FoodHit> {
        if (query.isBlank()) return emptyList()
        val size = limit.coerceIn(1, 50)
        return rank(query, dao.newest(CACHE_SCAN_LIMIT)).take(size)
    }

    /**
     * بحث كامل. بيرجع نتايج الكاش فوراً لو موجودة، وبيحاول الشبكة لو
     * [allowNetwork] والكاش أقدم من [CACHE_TTL_MS]. لو الشبكة فشلت أو اتحدّت
     * بيرجع اللي عنده بدل ما يرمي استثناء.
     */
    suspend fun search(query: String, limit: Int = 20, allowNetwork: Boolean = true): List<FoodHit> {
        if (query.isBlank()) return emptyList()
        val size = limit.coerceIn(1, 50)
        val cached = rank(query, dao.newest(CACHE_SCAN_LIMIT))
        if (!allowNetwork) return cached.take(size)
        if (cached.isNotEmpty() && isFresh(query)) return cached.take(size)
        val fresh = fetch(query, size) ?: return cached.take(size)
        val merged = (fresh + cached).distinctBy(FoodHit::id).sortedByDescending(FoodHit::score)
        return merged.take(size)
    }

    /** يحدّث الكاش لو المستخدم طلب بحث صريح، وبيرجّع الحالة للـUI. */
    suspend fun refresh(query: String, limit: Int = 20): OffSearchRefresh {
        if (query.isBlank()) return OffSearchRefresh.Idle
        if (!limiter.tryAcquire()) {
            return OffSearchRefresh.Limited(limiter.retryAfterMs(), searchCached(query, limit))
        }
        val hits = fetch(query, limit.coerceIn(1, 50)) ?: return OffSearchRefresh.Offline(searchCached(query, limit))
        return OffSearchRefresh.Fresh(hits)
    }

    private suspend fun isFresh(query: String): Boolean {
        val row = db.searchCacheDao().get(cacheKey(query), SOURCE) ?: return false
        return clock() - row.fetchedAt < CACHE_TTL_MS
    }

    private suspend fun fetch(query: String, limit: Int): List<FoodHit>? = withContext(Dispatchers.IO) {
        if (!limiter.tryAcquire()) return@withContext null
        var hits = request(OffSearchUrl.build(query, limit), query)
        if (hits.isEmpty()) {
            val folded = OffSearchUrl.buildFolded(query, limit)
            if (folded != null) hits = request(folded, query)
        }
        if (hits.isEmpty()) return@withContext null
        store(query, hits)
        hits
    }

    private fun request(url: String?, query: String): List<FoodHit> {
        if (url == null) return emptyList()
        val (status, body) = runCatching { transport.get(url, userAgent) }.getOrNull() ?: return emptyList()
        if (status !in 200..299 || body.isBlank()) return emptyList()
        return OffSearchJson.parse(query, body)
    }

    private suspend fun store(query: String, hits: List<FoodHit>) {
        val now = clock()
        dao.upsertAll(hits.map { hit ->
            OffProductEntity(
                barcode = hit.barcode.orEmpty(),
                name = hit.name,
                brand = hit.brand,
                servingQuantityG = hit.portionGrams,
                kcal100g = hit.kcal100,
                protein100g = hit.protein100,
                carbs100g = hit.carbs100,
                fat100g = hit.fat100,
                servingWeightG = hit.portionGrams,
                servingWeightSource = hit.portionGrams?.let { SOURCE },
                source = SOURCE,
                fetchedAt = now
            )
        }.filter { it.barcode.isNotBlank() })
        db.searchCacheDao().upsert(
            SearchCacheEntity(
                queryNorm = cacheKey(query),
                source = SOURCE,
                resultJson = json.encodeToString(hits.take(MAX_RESULTS_STORED)),
                fetchedAt = now
            )
        )
        dao.trimProducts(MAX_PRODUCTS)
        dao.trimQueries(MAX_QUERIES)
    }

    /** مطابقة عربية متسامحة (أ/ا، ة/ه، ى/ي، تشكيل) فوق المنتجات المخزنة. */
    private fun rank(query: String, rows: List<OffProductEntity>): List<FoodHit> = rows.mapNotNull { row ->
        val name = row.name?.takeIf(String::isNotBlank) ?: return@mapNotNull null
        val kcal = row.kcal100g ?: return@mapNotNull null
        if (!kcal.isFinite() || kcal <= 0.0 || kcal > 900.0) return@mapNotNull null
        val score = OffSearchRank.score(query, name, null)
        if (score <= 0.0) return@mapNotNull null
        FoodHit(
            id = "off:${row.barcode}",
            name = name,
            brand = row.brand,
            barcode = row.barcode,
            kcal100 = kcal,
            protein100 = row.protein100g ?: 0.0,
            carbs100 = row.carbs100g ?: 0.0,
            fat100 = row.fat100g ?: 0.0,
            portionGrams = row.servingWeightG ?: row.servingQuantityG,
            source = row.source,
            fromCache = true,
            score = score
        )
    }.sortedByDescending(FoodHit::score)

    /** مفتاح الكاش: نفس التهجئة لأي كتابة، عشان "جبنه" و"جبنة" ما يعملوش استعلامين. */
    private fun cacheKey(query: String) =
        com.mohammad.sport.domain.ArabicText.normalize(query).replace(Regex("\\s+"), " ").trim()

    companion object {
        const val SOURCE = "OPEN_FOOD_FACTS"
        const val MAX_PRODUCTS = 2000
        const val MAX_QUERIES = 300
        const val MAX_RESULTS_STORED = 50
        const val CACHE_SCAN_LIMIT = 2000
        const val SEARCHES_PER_MINUTE = 10
        const val CACHE_TTL_MS = 7L * 24 * 3600 * 1000
    }
}

sealed class OffSearchRefresh {
    data class Fresh(val hits: List<FoodHit>) : OffSearchRefresh()
    data class Limited(val retryAfterMs: Long, val hits: List<FoodHit>) : OffSearchRefresh()
    data class Offline(val hits: List<FoodHit>) : OffSearchRefresh()
    object Idle : OffSearchRefresh()
}
