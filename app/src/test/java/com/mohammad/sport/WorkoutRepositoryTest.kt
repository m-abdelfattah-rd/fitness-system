package com.mohammad.sport

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mohammad.sport.data.AppDb
import com.mohammad.sport.data.ProfileEntity
import com.mohammad.sport.data.WeightEntryEntity
import com.mohammad.sport.data.repo.WorkoutRepository
import com.mohammad.sport.domain.ExerciseCalories
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

/**
 * The persistence contract of exercise logging (#94, #97): the burn is computed once at
 * logging time and stored on the entry; a missing weight keeps it null and counts as an
 * unknown entry instead of being added as zero.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class WorkoutRepositoryTest {
    private lateinit var db: AppDb

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDb::class.java)
            .addCallback(AppDb.ftsSyncCallback)
            .build()
    }

    @After
    fun closeDatabase() {
        db.close()
    }

    @Test
    fun storesComputedBurnAndSumsTheDay() = runBlocking {
        db.profileDao().upsert(ProfileEntity(1, "MALE", 2003, 181.0, "MODERATE", "CUT", null))
        db.weightDao().insert(WeightEntryEntity("w1", LocalDate.of(2026, 12, 19).toEpochDay(), 70.0))
        val repository = WorkoutRepository(db)
        val date = LocalDate.of(2026, 12, 19)
        // lower -> STRENGTH, intermediate MET 5: 5 x 3.5 x 70 / 200 x 30 = 183.75
        val id = repository.log("barbell-back-squat", "lower", ExerciseCalories.Level.INTERMEDIATE, 30.0, date, 10_000_000L)
        val saved = db.workoutDao().flowForDate(date.toString()).first().single()
        assertEquals(id, saved.id)
        assertEquals(183.75, saved.kcalBurned ?: 0.0, 0.001)
        // upper -> STRENGTH, beginner MET 4: 4 x 3.5 x 70 / 200 x 15 = 73.5; total 257.25
        repository.log("push-up", "upper", ExerciseCalories.Level.BEGINNER, 15.0, date, 20_000_000L)
        val burned = repository.burnedToday(date).first()
        assertEquals(257.25, burned.totalKcal, 0.001)
        assertEquals(0, burned.unknownEntries)
    }

    @Test
    fun keepsUnknownBurnNullInsteadOfZero() = runBlocking {
        db.profileDao().upsert(ProfileEntity(1, "MALE", 2003, 181.0, "MODERATE", "CUT", null))
        val repository = WorkoutRepository(db)
        val date = LocalDate.of(2026, 12, 19)
        repository.log("plank", "core", ExerciseCalories.Level.INTERMEDIATE, 20.0, date, 10_000_000L)
        val saved = db.workoutDao().flowForDate(date.toString()).first().single()
        assertNull(saved.kcalBurned)
        val burned = repository.burnedToday(date).first()
        assertEquals(0.0, burned.totalKcal, 0.0)
        assertEquals(1, burned.unknownEntries)
    }
}
