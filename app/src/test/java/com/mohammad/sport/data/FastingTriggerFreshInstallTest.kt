package com.mohammad.sport.data

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * العيب التالت على main: قاعدة "جلسة صيام نشطة واحدة بس" موجودة في ترغرينز جوه MIGRATION_2_3
 * (data/AppDb.kt:259-278)، فالجهاز اللي بيتنصب عليه التطبيق جديد على version = 4 مابيشغّلش
 * الميجريشن دي خالص، والقاعدة غايبة عنه. التطبيق بيفتح بـonOpen callback (ftsSyncCallback)
 * اللي بيضمن ترغرينز FTS — نفس المكان اللي لازم يضمن فيه ترغرينز الصيام.
 *
 * الاختبار ده بيفشل على main عند assertNotNull: تنصيبة جديدة بتقبل جلستين نشطين.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FastingTriggerFreshInstallTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun aFreshInstallRefusesASecondActiveSession() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDb::class.java)
            .addCallback(AppDb.ftsSyncCallback)
            .allowMainThreadQueries()
            .build()
        try {
            db.fastSessionDao().insert(
                FastSessionEntity(
                    startedAt = 1_000L,
                    expectedEnd = 2_000L,
                    status = "active",
                    localDate = "2026-12-19"
                )
            )

            val refusal = runCatching {
                db.fastSessionDao().insert(
                    FastSessionEntity(
                        startedAt = 3_000L,
                        expectedEnd = 4_000L,
                        status = "active",
                        localDate = "2026-12-19"
                    )
                )
            }.exceptionOrNull()

            assertNotNull(
                "تنصيبة جديدة على version = 4 لازم ترفض جلسة صيام نشطة تانية",
                refusal
            )
            assertTrue(
                "الرفض لازم ييجي من قاعدة البيانات نفسها (RAISE/ABORT)، مش من طبقة تانية",
                refusal is SQLiteConstraintException
            )
            assertEquals("لازم تفضل جلسة نشطة واحدة", 1, db.fastSessionDao().forDate("2026-12-19").size)
        } finally {
            db.close()
        }
    }
}
