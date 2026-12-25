package com.mohammad.sport.data

import android.content.Context
import androidx.room.Room
import androidx.room.migration.AutoMigrationSpec
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.mohammad.sport.data.repo.GymRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

/**
 * #240: البرنامج الأسبوعي المحفوظ. البرنامج جدول في الداتابيز (يوم + ترتيب + اسم تمرين)،
 * وتشغيل التمرينة من يوم بيعمل جلسة مربوطة باليوم ده وبتعرض تمارينه بنفس الترتيب،
 * والمجموعات بتتسجل عليها بالاسم الحر نفسه اللي البرنامج بيحفظه.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class WorkoutProgramTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDb::class.java,
        emptyList<AutoMigrationSpec>(),
        FrameworkSQLiteOpenHelperFactory()
    )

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
    fun programDayKeepsOrderAndEmptyDayIsNotAnError() = runBlocking {
        assertEquals(
            "اليوم اللي مفيش فيه برنامج بيرجع قائمة فاضية مش استثناء",
            emptyList<String>(),
            gym.programDay(3).exercises
        )
        gym.saveProgramDay(2, listOf("سكوات", "بنش", "سحب"))
        gym.saveProgramDay(5, listOf("رفعة أرضية"))
        assertEquals("الترتيب زي ما اتحفظ", listOf("سكوات", "بنش", "سحب"), gym.programDay(2).exercises)
        assertEquals(listOf("رفعة أرضية"), gym.programDay(5).exercises)
        assertEquals("يوم تاني ما اتأثرش", emptyList<String>(), gym.programDay(6).exercises)
        gym.saveProgramDay(2, listOf("بنش", "سكوات"))
        assertEquals(
            "إعادة الحفظ بتحل محل اليوم مش تضيف عليه",
            listOf("بنش", "سكوات"),
            gym.programDay(2).exercises
        )
    }

    @Test
    fun startFromProgramCarriesTheOrderedExercisesAndAcceptsSets() = runBlocking {
        gym.saveProgramDay(2, listOf("سكوات", "بنش"))
        val sessionId = gym.startFromProgram(2, 5_000L)
        val active = requireNotNull(gym.active()) { "التمرينة اللي بدأت من البرنامج لازم تبقى شغالة" }
        assertEquals(sessionId, active.id)
        assertEquals("تمارين البرنامج بترتيبها", listOf("سكوات", "بنش"), active.plannedExercises)
        assertEquals(2, active.programWeekday)
        gym.addSet(sessionId, "بنش", 8, 60.0, 6_000L)
        val after = requireNotNull(gym.active())
        assertEquals(1, after.sets.size)
        assertEquals("بنش", after.sets.first().exerciseName)
        assertEquals(
            "الترتيب لسه زي البرنامج بعد تسجيل مجموعة",
            listOf("سكوات", "بنش"),
            after.plannedExercises
        )
    }

    @Test
    fun migration6To7KeepsSessionsAndMatchesTheExportedSchema() {
        helper.createDatabase(TEST_DB, 6).apply {
            execSQL(
                "INSERT INTO gym_sessions (id, name, startedAt, endedAt, status) " +
                    "VALUES ('s-old', 'دفع وظهر', 100, 200, 'finished')"
            )
            close()
        }
        val migrated = helper.runMigrationsAndValidate(TEST_DB, 7, true, *AppDb.MIGRATIONS)
        migrated.query("SELECT name, status, programWeekday FROM gym_sessions WHERE id = 's-old'").use { rows ->
            assertEquals("الجلسة القديمة لازم تفضل موجودة بعد الترقية", 1, rows.count)
            rows.moveToFirst()
            assertEquals("دفع وظهر", rows.getString(0))
            assertEquals("finished", rows.getString(1))
            assertTrue("العمود الجديد بيبدأ NULL", rows.isNull(2))
        }
        migrated.query("SELECT COUNT(*) FROM workout_program_item").use { rows ->
            rows.moveToFirst()
            assertEquals("جدول البرنامج موجود وفاضي", 0, rows.getInt(0))
        }
        migrated.close()
    }

    private companion object {
        const val TEST_DB = "workout-program-migration-test"
    }
}
