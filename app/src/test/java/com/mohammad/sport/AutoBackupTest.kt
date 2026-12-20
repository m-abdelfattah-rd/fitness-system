package com.mohammad.sport

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.mohammad.sport.data.AutoBackup
import com.mohammad.sport.data.AutoBackupScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

/**
 * النسخة الاحتياطية الأسبوعية على الجهاز: الملف بيتكتب باسم تاريخه، والعدد بيتحدد
 * بآخر ثمانية، والسطر في شاشة النسخ بيقول الحقيقة بأرقام غربية.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AutoBackupTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun noonOf(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atTime(12, 0)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test
    fun writesADatedFileAndRecordsTheRun() {
        val now = noonOf(2026, 12, 20)
        val file = AutoBackup.write(context, """{"hello":"world"}""", now)

        assertEquals("sport-backup-2026-12-20.json", file.name)
        assertEquals("""{"hello":"world"}""", file.readText())
        assertEquals(now, AutoBackup.lastRun(context))
    }

    @Test
    fun pruningFollowsTheOneWeeklyBackupPolicy() {
        for (day in 1..10) {
            AutoBackup.write(context, """{"day":$day}""", noonOf(2026, 12, day))
        }
        val names = AutoBackup.directory(context).listFiles()!!.map(File::getName).sorted()
        // العدد والحذف من سياسة WeeklyBackup (KEEP = 4) مش من الكائن ده.
        assertEquals(4, names.size)
        assertEquals("sport-backup-2026-12-07.json", names.first())
        assertEquals("sport-backup-2026-12-10.json", names.last())
    }

    @Test
    fun theRowSaysWhenItLastRanWithWesternDigits() {
        val line = AutoBackup.describeLastRun(noonOf(2026, 12, 13), noonOf(2026, 12, 20))
        assertEquals("آخر نسخة تلقائية: 2026/12/13", line)
        assertFalse("مفيش أرقام عربية-هندية", line.any { it in '٠'..'٩' })
    }

    @Test
    fun theRowMarksTodayAndYesterday() {
        val now = noonOf(2026, 12, 20)
        assertTrue(AutoBackup.describeLastRun(now, now).endsWith("(النهارده)"))
        assertTrue(AutoBackup.describeLastRun(noonOf(2026, 12, 19), now).endsWith("(امبارح)"))
    }

    @Test
    fun theRowIsHonestBeforeTheFirstRun() {
        val line = AutoBackup.describeLastRun(null)
        assertTrue(line.contains("لسه مفيش"))
        assertFalse("مش المفروض يخترع تاريخ", line.contains("/"))
    }

    @Test
    fun aWeekIsTheThreshold() {
        val now = noonOf(2026, 12, 20)
        assertTrue(AutoBackup.isDue(null, now))
        assertFalse(AutoBackup.isDue(now - 6L * 24 * 60 * 60 * 1000, now))
        assertTrue(AutoBackup.isDue(now - 8L * 24 * 60 * 60 * 1000, now))
    }

    @Test
    fun schedulingIsIdempotentAndPersisted() {
        assertTrue(AutoBackupScheduler.schedule(context))
        assertTrue(AutoBackupScheduler.schedule(context))
        val scheduler = context.getSystemService(JobScheduler::class.java)
        val job: JobInfo? = scheduler.getPendingJob(AutoBackupScheduler.jobId)
        assertNotNull(job)
        assertTrue("لازم يعيش بعد ريستارت الموبايل", job!!.isPersisted)
        assertEquals(JobInfo.NETWORK_TYPE_NONE, job.networkType)
    }
}
