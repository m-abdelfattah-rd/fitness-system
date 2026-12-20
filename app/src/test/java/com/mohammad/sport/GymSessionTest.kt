package com.mohammad.sport

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mohammad.sport.data.AppDb
import com.mohammad.sport.data.repo.GymRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

/**
 * عقد جلسة الجيم: جلسة شغالة واحدة في نفس الوقت، والمجموعات بتترقم لكل تمرين على حدة،
 * والإنهاء بيقفل الجلسة ويسيبها في السجل. الحاجات اللي مش مسموحة بترجع خطأ قبل ما توصل
 * للداتابيز، عشان مفيش صف نص-صح بيتكتب.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class GymSessionTest {
    private lateinit var db: AppDb
    private lateinit var gym: GymRepository

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDb::class.java)
            .addCallback(AppDb.ftsSyncCallback)
            .build()
        gym = GymRepository(db)
    }

    @After
    fun closeDatabase() {
        db.close()
    }

    @Test
    fun startMakesOneActiveSession() = runBlocking {
        assertNull("مفيش جلسة قبل ما نبدأ", gym.active())
        val id = gym.start("دفع وظهر", 1_000L)
        val active = gym.active()
        assertNotNull(active)
        assertEquals(id, active!!.id)
        assertEquals("دفع وظهر", active.name)
        assertEquals(GymRepository.ACTIVE, active.status)
        assertNull(active.endedAt)
    }

    @Test
    fun aSecondSessionIsRefusedWhileOneIsActive() = runBlocking {
        gym.start("دفع", 1_000L)
        try {
            gym.start("سحب", 2_000L)
            fail("لازم يرفض جلسة تانية والواحدة شغالة")
        } catch (expected: IllegalStateException) {
        }
        assertEquals(1, gym.history().size)
    }

    @Test
    fun setsAreNumberedPerExercise() = runBlocking {
        val id = gym.start("دفع", 1_000L)
        gym.addSet(id, "بنش برس", 8, 60.0, 1_100L)
        gym.addSet(id, "بنش برس", 8, 62.5, 1_200L)
        gym.addSet(id, "كتف", 10, 20.0, 1_300L)
        val active = gym.active()!!
        assertEquals(listOf(1, 2), active.sets.filter { it.exerciseName == "بنش برس" }.map { it.setNumber })
        assertEquals(listOf(1), active.sets.filter { it.exerciseName == "كتف" }.map { it.setNumber })
        assertEquals(62.5, active.sets.first { it.exerciseName == "بنش برس" && it.setNumber == 2 }.weightKg, 0.001)
    }

    @Test
    fun finishingClosesTheSessionAndKeepsItInHistory() = runBlocking {
        val id = gym.start("دفع", 1_000L)
        gym.addSet(id, "بنش برس", 8, 60.0, 1_100L)
        gym.finish(id, 5_000L)
        assertNull("مفيش جلسة شغالة بعد الإنهاء", gym.active())
        val history = gym.history()
        assertEquals(1, history.size)
        assertEquals(GymRepository.FINISHED, history[0].status)
        assertEquals(5_000L, history[0].endedAt)
        assertEquals(1, history[0].sets.size)
    }

    @Test
    fun aSetOnAStaleSessionIsRefused() = runBlocking {
        val first = gym.start("دفع", 1_000L)
        gym.finish(first, 2_000L)
        val second = gym.start("سحب", 3_000L)
        assertTrue(second != first)
        try {
            gym.addSet(first, "بنش برس", 8, 60.0, 3_100L)
            fail("لازم يرفض مجموعة على جلسة مقفولة")
        } catch (expected: IllegalArgumentException) {
        }
        assertEquals(0, gym.active()!!.sets.size)
    }

    @Test
    fun invalidInputIsRefusedBeforeItReachesTheDatabase() = runBlocking {
        val id = gym.start("دفع", 1_000L)
        try {
            gym.addSet(id, "   ", 8, 60.0, 1_100L)
            fail("اسم تمرين فاضي")
        } catch (expected: IllegalArgumentException) {
        }
        try {
            gym.addSet(id, "بنش", 0, 60.0, 1_100L)
            fail("صفر عدّات")
        } catch (expected: IllegalArgumentException) {
        }
        try {
            gym.addSet(id, "بنش", 8, -1.0, 1_100L)
            fail("وزن سالب")
        } catch (expected: IllegalArgumentException) {
        }
        assertEquals(0, gym.active()!!.sets.size)
    }
}
