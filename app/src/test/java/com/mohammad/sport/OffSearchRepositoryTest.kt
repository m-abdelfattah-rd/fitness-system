package com.mohammad.sport

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mohammad.sport.data.AppDb
import com.mohammad.sport.data.OffProductEntity
import com.mohammad.sport.data.OffSearchRefresh
import com.mohammad.sport.data.OffSearchRepository
import com.mohammad.sport.data.SearchCacheEntity
import com.mohammad.sport.domain.HttpTransport
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Repository/cache paths: cache-first, TTL freshness, offline fallback, rate limit. */
@RunWith(RobolectricTestRunner::class)
class OffSearchRepositoryTest {
    private lateinit var db: AppDb
    private var now = 1_700_000_000_000L
    private var calls = 0
    private var response: Pair<Int, String> = 200 to RESPONSE

    private val transport = object : HttpTransport {
        override fun get(url: String, userAgent: String): Pair<Int, String> {
            calls++
            return response
        }
    }

    private fun repo() = OffSearchRepository(db, transport, clock = { now })

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(), AppDb::class.java
        ).allowMainThreadQueries().build()
        calls = 0
        response = 200 to RESPONSE
    }

    @After fun tearDown() = db.close()

    private fun seedCached() = runBlocking {
        db.offSearchDao().upsertAll(listOf(
            OffProductEntity(
                barcode = "111", name = "جبنة قريش", brand = null,
                servingQuantityG = 100.0, kcal100g = 98.0, protein100g = 11.0,
                carbs100g = 3.0, fat100g = 4.0, servingWeightG = 100.0,
                servingWeightSource = "OPEN_FOOD_FACTS", source = "OPEN_FOOD_FACTS",
                fetchedAt = now
            )
        ))
    }

    @Test fun cachedSearchWorksOfflineWithoutNetwork() = runBlocking {
        seedCached()
        val hits = repo().search("جبنه", allowNetwork = false)
        assertEquals(1, hits.size)
        assertTrue(hits.first().fromCache)
        assertEquals(0, calls)
    }

    @Test fun freshCacheSkipsNetwork() = runBlocking {
        seedCached()
        db.searchCacheDao().upsert(SearchCacheEntity("جبنه", "OPEN_FOOD_FACTS", "[]", now))
        val hits = repo().search("جبنة")
        assertEquals(1, hits.size)
        assertEquals(0, calls)
    }

    @Test fun staleCacheFetchesStoresAndTrims() = runBlocking {
        val hits = repo().search("فول مدمس")
        assertEquals(1, hits.size)
        assertEquals(1, calls)
        assertEquals(1, db.offSearchDao().productCount())
        // Second search within TTL is served from cache, no new request.
        repo().search("فول مدمس")
        assertEquals(1, calls)
    }

    @Test fun networkFailureFallsBackToCache() = runBlocking {
        seedCached()
        response = 503 to "down"
        val hits = repo().search("جبنة")
        assertEquals(1, hits.size)
        assertTrue(hits.first().fromCache)
    }

    @Test fun refreshReportsOfflineAndFresh() = runBlocking {
        response = 503 to "down"
        assertTrue(repo().refresh("فول مدمس") is OffSearchRefresh.Offline)
        response = 200 to RESPONSE
        assertTrue(repo().refresh("فول مدمس") is OffSearchRefresh.Fresh)
    }

    @Test fun blankQueryNeverTouchesNetworkOrCache() = runBlocking {
        assertTrue(repo().search("  ").isEmpty())
        assertTrue(repo().refresh("") is OffSearchRefresh.Idle)
        assertEquals(0, calls)
    }

    companion object {
        private const val RESPONSE = """{"products":[
          {"code":"0032894022165","product_name":"فول مدمس جاهز للأكل",
           "product_name_ar":"فول مدمس جاهز للأكل","brands":"أمريكانا",
           "serving_quantity":"200","serving_size":"200 g",
           "nutriments":{"energy-kcal_100g":100,"proteins_100g":6.5,
           "carbohydrates_100g":12,"fat_100g":3.2}}]}"""
    }
}
