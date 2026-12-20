package com.mohammad.sport.data

import android.content.Context
import androidx.room.Room
import androidx.room.migration.AutoMigrationSpec
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * السلسلة كلها في تيست واحد: قاعدة حقيقية على 3 بتترقّى لـ5 عن طريق MIGRATION_3_4 و
 * MIGRATION_4_5 ورا بعض، من غير ما تقف على الحد الأخير بس. الـ[AppDbMigrationTest]
 * بيقيس 3→4 لوحده والـ[DailyWellnessMigrationTest] بيقيس 4→5 لوحده؛ التيست ده بيثبت إن
 * الاتنين بيشتغلوا متتاليين على نفس القاعدة، وإن الصفوف اللي كانت موجودة على 3 لسه موجودة
 * بعد الترقيتين، وإن كل جدول جديد في 4 و5 موجود في الآخر.
 *
 * الحد اللي مش مقيس هنا: 1→2 و2→3 مش بيتنفذوا من قاعدة 1، لأن ملفات 1.json و2.json مش
 * في الريبو. اللي بنقدر نثبته من غيرهم إن الطريق من 3 لـ5 سليم.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppDbChainMigrationTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun migrationsChainFrom3To5AndKeepTheRows() {
        context.deleteDatabase(TEST_DB)
        val helper = MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            AppDb::class.java,
            emptyList<AutoMigrationSpec>(),
            FrameworkSQLiteOpenHelperFactory()
        )
        helper.createDatabase(TEST_DB, 3).apply {
            execSQL(
                "INSERT INTO fast_session " +
                    "(id, protocol_id, started_at, expected_end, ended_at, status, end_reason, local_date) " +
                    "VALUES (1, NULL, 100, 200, NULL, 'active', NULL, '2026-12-19')"
            )
            execSQL(
                "INSERT INTO water_entry (id, ts, local_date, amount_ml, source) " +
                    "VALUES ('w1', 1700000000000, '2026-12-19', 250, 'MANUAL')"
            )
            close()
        }

        val db = Room.databaseBuilder(context, AppDb::class.java, TEST_DB)
            .addMigrations(*AppDb.MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            val sqlite = db.openHelper.writableDatabase
            assertEquals("السلسلة لازم توصل لنسخة الكود", APP_DB_SCHEMA_VERSION, sqlite.version)

            sqlite.query("SELECT status FROM fast_session WHERE id = 1").use { cursor ->
                assertTrue("صف الصيام اللي كان على 3 لازم يفضل موجود", cursor.moveToFirst())
                assertEquals("active", cursor.getString(0))
            }
            sqlite.query("SELECT amount_ml FROM water_entry WHERE id = 'w1'").use { cursor ->
                assertTrue("صف المياه اللي كان على 3 لازم يفضل موجود", cursor.moveToFirst())
                assertEquals(250, cursor.getInt(0))
            }

            // جدول من 3→4: 15 entity اتضافوا في الترقية دي.
            assertTable(sqlite, "exercise_entries")
            // جدولين من 4→5، بنفس الترقية اللي فيها daily_wellness.
            assertTable(sqlite, "daily_wellness")
            assertTable(sqlite, "gym_sessions")
            assertTable(sqlite, "gym_session_sets")

            sqlite.query(
                "SELECT name FROM sqlite_master WHERE type = 'index' " +
                    "AND name = 'index_daily_wellness_localDate'"
            ).use { cursor ->
                assertTrue("الفهرس الفريد على اليوم لازم يكون موجود", cursor.moveToFirst())
            }
        } finally {
            db.close()
        }
    }

    private fun assertTable(db: androidx.sqlite.db.SupportSQLiteDatabase, table: String) {
        db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = ?", arrayOf(table))
            .use { cursor ->
                assertTrue("الجدول $table لازم يكون موجود بعد السلسلة", cursor.moveToFirst())
            }
    }

    private companion object {
        const val TEST_DB = "chain-migration-test"
    }
}
