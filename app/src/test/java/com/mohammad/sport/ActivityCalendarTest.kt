package com.mohammad.sport

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mohammad.sport.data.AppDb
import com.mohammad.sport.data.FastDayLogEntity
import com.mohammad.sport.data.FastSessionEntity
import com.mohammad.sport.data.MealEntryEntity
import com.mohammad.sport.data.WaterEntryEntity
import com.mohammad.sport.data.entity.WorkoutEntity
import com.mohammad.sport.data.repo.DailyWellnessRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.time.LocalDate
import java.time.YearMonth

/**
 * عقد تقويم النشاط: كل علامة في اليوم بتيجي من صف حقيقي في الجدول اللي بيملكها،
 * واليوم اللي مفيش فيه حاجة بيفضل فاضي، ومفيش مشي لأن الجدول مبيحملش دقايق مشي.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class ActivityCalendarTest {
    private lateinit var db: AppDb
    private lateinit var wellness: DailyWellnessRepository

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDb::class.java)
            .addCallback(AppDb.ftsSyncCallback)
            .build()
        wellness = DailyWellnessRepository(db)
    }

    @After
    fun closeDatabase() {
        db.close()
    }

    @Test
    fun eachActivityComesFromItsOwnRow() = runBlocking {
        val month = YearMonth.of(2026, 12)
        val mealDay = LocalDate.of(2026, 12, 1)
        val waterDay = LocalDate.of(2026, 12, 2)
        val fastDay = LocalDate.of(2026, 12, 3)
        val gymDay = LocalDate.of(2026, 12, 4)
        val sleepDay = LocalDate.of(2026, 12, 5)

        db.mealDao().insert(
            MealEntryEntity(
                id = "m1", dateEpochDay = mealDay.toEpochDay(), meal = "breakfast",
                foodId = "f1", grams = 100.0, loggedAt = 1L
            )
        )
        db.waterDao().insert(
            WaterEntryEntity(ts = 2L, localDate = waterDay.toString(), amountMl = 250, source = "quick")
        )
        db.fastSessionDao().insert(
            FastSessionEntity(
                startedAt = 3L, expectedEnd = 4L, endedAt = null, status = "active",
                localDate = fastDay.toString()
            )
        )
        db.workoutDao().insert(
            WorkoutEntity(
                id = "w1", profileId = "1", exerciseId = "e1",
                localDate = gymDay.toString(), startedAt = 5L, endedAt = 6L
            )
        )
        wellness.recordSleep(sleepDay, 420, updatedAt = 7L)

        val calendar = wellness.activityCalendar(month, through = LocalDate.of(2026, 12, 10))
        val byDate = calendar.associate { it.date to it.activities }

        assertEquals(10, calendar.size)
        assertEquals(listOf("أكل"), byDate[mealDay])
        assertEquals(listOf("مياه"), byDate[waterDay])
        assertEquals(listOf("صيام"), byDate[fastDay])
        assertEquals(listOf("جيم"), byDate[gymDay])
        assertEquals(listOf("نوم"), byDate[sleepDay])
        assertTrue("اليوم الفاضي بيفضل فاضي", byDate[LocalDate.of(2026, 12, 6)]!!.isEmpty())
        assertTrue(
            "المشي مش جزء من التقويم لأنه مش في الجدول",
            byDate.values.none { activities -> activities.contains("مشي") }
        )
    }

    @Test
    fun aFastDayLogAlsoCountsAsFasting() = runBlocking {
        val month = YearMonth.of(2026, 12)
        val day = LocalDate.of(2026, 12, 7)
        db.fastDayLogDao().upsert(
            FastDayLogEntity(
                hijriDate = "1-1-1448", gregorianDate = day.toString(), offsetUsed = 0,
                status = "COMPLETED", isRamadan = 0, note = null, updatedAt = 1L
            )
        )
        val calendar = wellness.activityCalendar(month, through = LocalDate.of(2026, 12, 7))
        assertEquals(listOf("صيام"), calendar.single { it.date == day }.activities)
    }

    @Test
    fun sleepIsWrittenOnceAndUpdatedInPlace() = runBlocking {
        val day = LocalDate.of(2026, 12, 9)
        wellness.recordSleep(day, 400, updatedAt = 10L)
        wellness.recordSleep(day, 450, updatedAt = 11L)
        val row = db.dailyWellnessDao().byDate(day.toString())
        assertEquals(450, row!!.sleepMinutes)
        assertEquals(DailyWellnessRepository.MANUAL_SOURCE, row.source)
        assertEquals(1, db.dailyWellnessDao().forRange(day.toString(), day.toString()).size)
        assertEquals(450, wellness.forDate(day).first()!!.sleepMinutes)
    }

    @Test
    fun sleepOutsideTheRealDayIsRefused() = runBlocking {
        val day = LocalDate.of(2026, 12, 9)
        try {
            wellness.recordSleep(day, 0, updatedAt = 1L)
            throw AssertionError("لازم يرفض صفر دقيقة")
        } catch (expected: IllegalArgumentException) {
        }
        try {
            wellness.recordSleep(day, 24 * 60 + 1, updatedAt = 1L)
            throw AssertionError("لازم يرفض أكتر من يوم")
        } catch (expected: IllegalArgumentException) {
        }
        assertNull("مفيش صف اتكتب", db.dailyWellnessDao().byDate(day.toString()))
    }
}
