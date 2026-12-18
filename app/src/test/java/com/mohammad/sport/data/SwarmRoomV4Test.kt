package com.mohammad.sport.data

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.mohammad.sport.data.entity.FoodEntity
import com.mohammad.sport.data.entity.FoodEntryEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Room v4 — طبقة البيانات الجديدة (docs/swarm/PORT-MAP.tsv).
 * التيستات دي بتحمي حاجتين: إن MIGRATION_3_4 بتعمل كل الجداول فعلًا،
 * وإن تعديل food بعد ما اتسجل مابيغيّرش أرقام اليوم.
 */
@RunWith(RobolectricTestRunner::class)
class SwarmRoomV4Test {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun migration3To4CreatesEverySwarmTable() {
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val db = helper.writableDatabase
        AppDb.MIGRATION_3_4.migrate(db)

        val tables = mutableSetOf<String>()
        db.query("SELECT name FROM sqlite_master WHERE type='table'").use { c ->
            while (c.moveToNext()) tables.add(c.getString(0))
        }
        listOf(
            "profiles", "user_preferences", "foods", "food_variants", "food_entries",
            "meal_types", "exercises", "exercise_entries", "exercise_entry_sets",
            "check_in_measurements", "water_intake", "sleep_entries", "fasting_logs",
            "user_fasting_preferences", "goals"
        ).forEach { assertTrue("جدول $it ناقص بعد MIGRATION_3_4", tables.contains(it)) }

        val notNull = mutableMapOf<String, Boolean>()
        db.query("PRAGMA table_info(food_entries)").use { c ->
            while (c.moveToNext()) {
                notNull[c.getString(c.getColumnIndexOrThrow("name"))] =
                    c.getInt(c.getColumnIndexOrThrow("notnull")) == 1
            }
        }
        assertEquals(true, notNull["kcal"])
        assertEquals(true, notNull["kcalPer100Snapshot"])
        assertEquals(true, notNull["foodNameSnapshot"])
        assertEquals(false, notNull["foodId"])
        db.close()
    }

    @Test
    fun editingAFoodNeverMovesTodaysTotals() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDb::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val food = FoodEntity(
                id = "food-egg",
                name = "بيض",
                kcalPer100 = 155.0,
                proteinPer100 = 13.0,
                carbsPer100 = 1.1,
                fatPer100 = 11.0,
                defaultPortionGrams = 50.0,
                source = "manual",
                updatedAt = 1L
            )
            db.swarmFoodDao().upsert(food)
            db.swarmFoodEntryDao().insert(
                FoodEntryEntity.fromFood(
                    id = "entry-1",
                    food = food,
                    grams = 200.0,
                    localDate = "2026-12-19",
                    profileId = "p1",
                    loggedAt = 1L
                )
            )
            val before = db.swarmFoodEntryDao().kcalTotal("2026-12-19")
            assertEquals(310.0, before, 0.001)

            db.swarmFoodDao().update(
                food.copy(kcalPer100 = 900.0, proteinPer100 = 90.0, updatedAt = 2L)
            )

            val after = db.swarmFoodEntryDao().kcalTotal("2026-12-19")
            assertEquals(before, after, 0.001)
            val stored = db.swarmFoodEntryDao().forDate("2026-12-19").single()
            assertEquals(310.0, stored.kcal, 0.001)
            assertEquals(26.0, stored.proteinG, 0.001)
            assertEquals(155.0, stored.kcalPer100Snapshot, 0.001)
            assertFalse(stored.foodNameSnapshot.isEmpty())
        } finally {
            db.close()
        }
    }
}
