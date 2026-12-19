package com.mohammad.sport.data

import androidx.room.migration.AutoMigrationSpec
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * بوابة تغيير الـschema: الميجريشن بتترقّي قاعدة حقيقية من 3 لـ4، Room بيتحقق إن الناتج
 * مطابق للملف المصدَّر app/schemas/com.mohammad.sport.data.AppDb/4.json، والصف اللي كان
 * موجود قبل الترقية لسه موجود بعدها.
 *
 * من غير التيست ده الـ4.json ممكن يبعد عن الكود بصمت، وكل تنصيبة قديمة تتكسر وهي بتحدّث.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppDbMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDb::class.java,
        emptyList<AutoMigrationSpec>(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migration3To4KeepsRowsAndMatchesTheExportedSchema() {
        helper.createDatabase(TEST_DB, 3).apply {
            execSQL(
                "INSERT INTO fast_session " +
                    "(id, protocol_id, started_at, expected_end, ended_at, status, end_reason, local_date) " +
                    "VALUES (1, NULL, 100, 200, NULL, 'active', NULL, '2026-12-19')"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 4, true, *AppDb.MIGRATIONS)

        db.query("SELECT status, local_date FROM fast_session WHERE id = 1").use { cursor ->
            assertEquals("الصف اللي كان قبل الترقية لازم يفضل موجود", 1, cursor.count)
            cursor.moveToFirst()
            assertEquals("active", cursor.getString(0))
            assertEquals("2026-12-19", cursor.getString(1))
        }
        db.close()
    }

    private companion object {
        const val TEST_DB = "migration-test"
    }
}
