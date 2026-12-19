package com.mohammad.sport.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/**
 * استعلامات كاش البحث الأونلاين. مفيش أعمدة جديدة هنا، فمفيش ميجريشن:
 * بنستخدم جداول `off_product` و`search_cache` اللي موجودة في الإصدار 4.
 * الفهرسة النصية (`off_product_fts`) بتتحدث لوحدها من التريجرز.
 */
@Dao
interface OffSearchDao {
    @Query("SELECT * FROM off_product ORDER BY fetched_at DESC LIMIT :limit")
    suspend fun newest(limit: Int): List<OffProductEntity>

    @Query("SELECT * FROM off_product WHERE fetched_at >= :since ORDER BY fetched_at DESC LIMIT :limit")
    suspend fun newerThan(since: Long, limit: Int): List<OffProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<OffProductEntity>)

    @Query("SELECT COUNT(*) FROM off_product")
    suspend fun productCount(): Int

    @Query("DELETE FROM off_product WHERE barcode NOT IN (SELECT barcode FROM off_product ORDER BY fetched_at DESC LIMIT :keep)")
    suspend fun trimProducts(keep: Int): Int

    @Query("DELETE FROM search_cache WHERE id NOT IN (SELECT id FROM search_cache ORDER BY fetched_at DESC LIMIT :keep)")
    suspend fun trimQueries(keep: Int): Int

    @Query("DELETE FROM search_cache WHERE fetched_at < :cutoff")
    suspend fun deleteQueriesOlderThan(cutoff: Long): Int
}
