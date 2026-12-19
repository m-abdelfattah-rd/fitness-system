package com.mohammad.sport.data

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
 * بوابة v5: قاعدة حقيقية على 4 بتترقّى لـ5 عن طريق MIGRATION_4_5، وRoom نفسه بيفتحها
 * ويتحقق إن المخطط الناتج مطابق للمخطط اللي الكود المترجم بيقوله — نفس التحقق اللي
 * بيحصل على الموبايل. الصف اللي كان موجود قبل الترقية لسه موجود، والجدول الجديد
 * بياخد صف، والقراية اللي مش موجودة تفضل NULL.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DailyWellnessMigrationTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun migration4To5KeepsRowsAndRoomAcceptsTheSchema() {
        context.deleteDatabase(TEST_DB)
        val helper = MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            AppDb::class.java,
            emptyList<AutoMigrationSpec>(),
            FrameworkSQLiteOpenHelperFactory()
        )
        helper.createDatabase(TEST_DB, 4).apply {
            execSQL(
                "INSERT INTO weight_entry (id, dateEpochDay, weightKg, source) " +
                    "VALUES ('w1', 20000, 80.5, 'MANUAL')"
            )
            close()
        }

        val db = Room.databaseBuilder(context, AppDb::class.java, TEST_DB)
            .addMigrations(*AppDb.MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            val sqlite = db.openHelper.writableDatabase
            assertEquals(APP_DB_SCHEMA_VERSION, sqlite.version)

            sqlite.query("SELECT weightKg FROM weight_entry WHERE id = 'w1'").use { cursor ->
                assertTrue("الصف القديم لسه موجود", cursor.moveToFirst())
                assertEquals(80.5, cursor.getDouble(0), 0.001)
            }

            sqlite.query(
                "SELECT name FROM sqlite_master WHERE type = 'index' " +
                    "AND name = 'index_daily_wellness_localDate'"
            ).use { cursor ->
                assertTrue("فهرس فريد على localDate", cursor.moveToFirst())
            }

            sqlite.execSQL(
                "INSERT INTO daily_wellness " +
                    "(id, localDate, steps, restingHeartRate, sleepMinutes, source, updatedAt) " +
                    "VALUES ('d1', '2026-12-19', 5432, 58, 420, 'WATCH', 1)"
            )
            sqlite.query("SELECT steps, restingHeartRate, sleepMinutes FROM daily_wellness WHERE id = 'd1'")
                .use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals(5432, cursor.getInt(0))
                    assertEquals(58, cursor.getInt(1))
                    assertEquals(420, cursor.getInt(2))
                }

            sqlite.execSQL(
                "INSERT INTO daily_wellness (id, localDate, source, updatedAt) " +
                    "VALUES ('d2', '2026-12-20', 'IMPORT', 2)"
            )
            sqlite.query("SELECT steps FROM daily_wellness WHERE id = 'd2'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertTrue("القراية اللي مش موجودة تفضل NULL", cursor.isNull(0))
            }
        } finally {
            db.close()
            context.deleteDatabase(TEST_DB)
        }
    }

    private companion object {
        const val TEST_DB = "daily-wellness-migration"
    }
}
