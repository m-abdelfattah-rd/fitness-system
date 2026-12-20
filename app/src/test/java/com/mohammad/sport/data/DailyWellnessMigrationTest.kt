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

            // جلسة جيم ومجموعة فيها: الجدولين بيتعملوا في نفس الترقية، والقيم بترجع زي ما اتكتبت.
            sqlite.execSQL(
                "INSERT INTO gym_sessions (id, name, startedAt, endedAt, status) " +
                    "VALUES ('s1', 'دفع وظهر', 1000, NULL, 'active')"
            )
            sqlite.execSQL(
                "INSERT INTO gym_session_sets " +
                    "(id, sessionId, exerciseName, setNumber, reps, weightKg, loggedAt) " +
                    "VALUES ('set1', 's1', 'بنش برس', 1, 8, 60.5, 1200)"
            )
            sqlite.query(
                "SELECT s.name, s.status, t.exerciseName, t.reps, t.weightKg " +
                    "FROM gym_sessions s JOIN gym_session_sets t ON t.sessionId = s.id " +
                    "WHERE s.id = 's1'"
            ).use { cursor ->
                assertTrue("الجلسة والمجموعة اتقروا بعد الترقية", cursor.moveToFirst())
                assertEquals("دفع وظهر", cursor.getString(0))
                assertEquals("active", cursor.getString(1))
                assertEquals("بنش برس", cursor.getString(2))
                assertEquals(8, cursor.getInt(3))
                assertEquals(60.5, cursor.getDouble(4), 0.001)
            }
        } finally {
            db.close()
            context.deleteDatabase(TEST_DB)
        }
    }

    /**
     * الحد اللي كان ناقص: الترقية 4→5 بتتقارن بملف المخطط المصدَّر 5.json نفسه.
     * [MigrationTestHelper.runMigrationsAndValidate] بيقرا الـ5.json من assets وبيفشل لو
     * الـidentityHash أو أي جدول أو عمود أو فهرس اختلف عن اللي الميجريشن بتبنيه. قبل كده كان
     * الـRoom بس هو اللي بيتحقق من المخطط وقت الفتح، ومفيش ملف مصدَّر يتقارن بيه.
     */
    @Test
    fun migration4To5MatchesTheExportedSchema5() {
        context.deleteDatabase(TEST_DB_SCHEMA)
        val helper = MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            AppDb::class.java,
            emptyList<AutoMigrationSpec>(),
            FrameworkSQLiteOpenHelperFactory()
        )
        helper.createDatabase(TEST_DB_SCHEMA, 4).apply {
            execSQL(
                "INSERT INTO weight_entry (id, dateEpochDay, weightKg, source) " +
                    "VALUES ('w1', 20000, 80.5, 'MANUAL')"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB_SCHEMA, APP_DB_SCHEMA_VERSION, true, *AppDb.MIGRATIONS)
        try {
            db.query("SELECT weightKg FROM weight_entry WHERE id = 'w1'").use { cursor ->
                assertTrue("الصف اللي كان على 4 لسه موجود", cursor.moveToFirst())
                assertEquals(80.5, cursor.getDouble(0), 0.001)
            }
        } finally {
            db.close()
            context.deleteDatabase(TEST_DB_SCHEMA)
        }
    }

    private companion object {
        const val TEST_DB = "daily-wellness-migration"
        const val TEST_DB_SCHEMA = "daily-wellness-schema-5"
    }
}
