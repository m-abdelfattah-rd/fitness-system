package com.mohammad.sport

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mohammad.sport.data.AppDb
import com.mohammad.sport.data.WeightEntryEntity
import com.mohammad.sport.data.repo.DailyWellnessRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.time.LocalDate

/**
 * استيراد Huawei بقى بيسجّل اللي في الملف كله، مش الوزن بس: الخطوات والنبض والنوم
 * بيروحوا لصف اليوم في daily_wellness، والوزن بيفضل في weight_entry زي ما كان.
 * اليوم اللي فيه خطوات من غير وزن بيتحفظ برضه، واليوم اللي فيه الاتنين بيتحفظوا مع بعض،
 * والقيمة اللي الاستيراد مش شايلها (نوم مسجل بإيد) بتفضل زي ما هي.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class HuaweiWellnessImportTest {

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
    fun aDayWithStepsAndNoWeightStillLandsInDailyWellness() = runBlocking {
        val saved = wellness.saveImportedReading(
            dateIso = "2026-12-19",
            steps = 5432,
            restingHeartRate = 58,
            sleepMinutes = 420
        )
        assertTrue("القراية لازم تتحفظ حتى من غير وزن", saved)

        val row = db.dailyWellnessDao().byDate("2026-12-19")
        assertNotNull("مفيش صف لليوم ده", row)
        val stored = row!!
        assertEquals(5432, stored.steps)
        assertEquals(58, stored.restingHeartRate)
        assertEquals(420, stored.sleepMinutes)
        assertEquals("HUAWEI_IMPORT", stored.source)

        assertTrue("يوم من غير وزن مش المفروض يكتب وزن", db.weightDao().all().isEmpty())
    }

    @Test
    fun aDayWithBothWeightAndStepsKeepsBoth() = runBlocking {
        val day = LocalDate.of(2026, 12, 19)
        db.weightDao().insert(
            WeightEntryEntity(
                id = "w1",
                dateEpochDay = day.toEpochDay(),
                weightKg = 92.4,
                source = "HUAWEI_IMPORT"
            )
        )
        val saved = wellness.saveImportedReading("2026-12-19", steps = 7000, restingHeartRate = null, sleepMinutes = 380)
        assertTrue(saved)

        assertEquals(1, db.weightDao().all().size)
        val row = db.dailyWellnessDao().byDate("2026-12-19")!!
        assertEquals(7000, row.steps)
        assertEquals(380, row.sleepMinutes)
        assertNull("نبض مش في الاستيراد يفضل NULL مش صفر", row.restingHeartRate)
    }

    @Test
    fun anImportWithoutStepsKeepsTheSleepThatWasTypedByHand() = runBlocking {
        wellness.recordSleep(LocalDate.of(2026, 12, 19), 400, updatedAt = 1)
        val saved = wellness.saveImportedReading("2026-12-19", steps = 8100, restingHeartRate = 60, sleepMinutes = null)
        assertTrue(saved)

        val row = db.dailyWellnessDao().byDate("2026-12-19")!!
        assertEquals(8100, row.steps)
        assertEquals(60, row.restingHeartRate)
        assertEquals("النوم اليدوي ما يتمسحش لو الاستيراد مش شايله", 400, row.sleepMinutes)
    }

    @Test
    fun aReadingWithNothingToSaveOrABadDateIsRefused() = runBlocking {
        assertFalse(wellness.saveImportedReading("2026-12-19", null, null, null))
        assertFalse(wellness.saveImportedReading("19/12/2026", steps = 100, restingHeartRate = null, sleepMinutes = null))
        assertNull(db.dailyWellnessDao().byDate("2026-12-19"))
    }
}
