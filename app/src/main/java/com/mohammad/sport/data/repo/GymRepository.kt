package com.mohammad.sport.data.repo

import androidx.room.withTransaction
import com.mohammad.sport.data.AppDb
import com.mohammad.sport.data.entity.GymSessionEntity
import com.mohammad.sport.data.entity.GymSessionSetEntity
import com.mohammad.sport.data.entity.WorkoutProgramItemEntity
import java.util.UUID

/** جلسة جيم زي ما الشاشة بتعرضها: بيانات الجلسة ومعاها مجموعاتها. */
data class WorkoutSessionDetailsUi(
    val id: String,
    val name: String,
    val startedAt: Long,
    val endedAt: Long?,
    val status: String,
    val sets: List<GymSessionSetEntity>,
    /** يوم البرنامج اللي التمرينة بدأت منه، أو null لو بدأت يدوي. */
    val programWeekday: Int? = null,
    /** تمارين برنامج اليوم بترتيبها، أو قائمة فاضية لو التمرينة مش من برنامج. */
    val plannedExercises: List<String> = emptyList()
) {
    val isActive: Boolean get() = status == GymRepository.ACTIVE
}

/** برنامج يوم واحد: تمارينه بترتيبها. */
data class ProgramDayUi(
    val weekday: Int,
    val exercises: List<String>
)

/**
 * منطق جلسة الجيم: جلسة شغالة واحدة في نفس الوقت، ومجموعاتها بتتسجل باسم التمرين
 * اللي المستخدم كتبه. كل القيود جوه ترانزاكشن واحدة، ومفيش trigger صامت بيفرضها.
 */
class GymRepository(private val db: AppDb) {

    suspend fun active(): WorkoutSessionDetailsUi? =
        db.gymSessionDao().active()?.let { details(it) }

    suspend fun history(): List<WorkoutSessionDetailsUi> =
        db.gymSessionDao().all().map { details(it) }

    /** برنامج اليوم بترتيبه. يوم فاضي بيرجع قائمة فاضية، مش استثناء. */
    suspend fun programDay(weekday: Int): ProgramDayUi {
        require(weekday in 1..7) { "weekday must be between 1 and 7" }
        return ProgramDayUi(weekday, db.workoutProgramDao().forDay(weekday).map { it.exerciseName })
    }

    /** حفظ برنامج اليوم: بيمسح اليوم ويحط التمارين بترتيبها الجديد، كله في ترانزاكشن واحدة. */
    suspend fun saveProgramDay(weekday: Int, exercises: List<String>): ProgramDayUi {
        require(weekday in 1..7) { "weekday must be between 1 and 7" }
        val cleaned = exercises.map { it.trim() }
        require(cleaned.none { it.isEmpty() }) { "exercise name must not be blank" }
        db.withTransaction {
            db.workoutProgramDao().clearDay(weekday)
            db.workoutProgramDao().insertAll(
                cleaned.mapIndexed { position, name ->
                    WorkoutProgramItemEntity(weekday = weekday, position = position, exerciseName = name)
                }
            )
        }
        return programDay(weekday)
    }

    /** تشغيل تمرينة من برنامج اليوم: جلسة مربوطة باليوم وتمارينه بترتيبها. */
    suspend fun startFromProgram(weekday: Int, startedAt: Long): String {
        val day = programDay(weekday)
        require(day.exercises.isNotEmpty()) { "Program day $weekday has no exercises" }
        return start(name = "برنامج ${dayName(weekday)}", startedAt = startedAt, programWeekday = weekday)
    }

    suspend fun start(name: String, startedAt: Long, programWeekday: Int? = null): String {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "session name must not be blank" }
        require(startedAt >= 0L) { "startedAt must not be negative" }
        require(programWeekday == null || programWeekday in 1..7) {
            "programWeekday must be between 1 and 7"
        }
        return db.withTransaction {
            check(db.gymSessionDao().active() == null) { "A gym session is already active" }
            val id = UUID.randomUUID().toString()
            db.gymSessionDao().insert(
                GymSessionEntity(
                    id = id,
                    name = trimmed,
                    startedAt = startedAt,
                    status = ACTIVE,
                    programWeekday = programWeekday
                )
            )
            id
        }
    }

    suspend fun addSet(
        sessionId: String,
        exerciseName: String,
        reps: Int,
        weightKg: Double,
        loggedAt: Long
    ): String {
        val trimmed = exerciseName.trim()
        require(trimmed.isNotEmpty()) { "exercise name must not be blank" }
        require(reps in 1..1000) { "reps must be between 1 and 1000" }
        require(weightKg.isFinite() && weightKg >= 0.0) { "weight must be finite and >= 0" }
        require(loggedAt >= 0L) { "loggedAt must not be negative" }
        return db.withTransaction {
            val active = requireNotNull(db.gymSessionDao().active()) { "No active gym session" }
            require(active.id == sessionId) { "Gym session is no longer active" }
            val setNumber = db.gymSessionSetDao().countForExercise(sessionId, trimmed) + 1
            val id = UUID.randomUUID().toString()
            db.gymSessionSetDao().insert(
                GymSessionSetEntity(
                    id = id,
                    sessionId = sessionId,
                    exerciseName = trimmed,
                    setNumber = setNumber,
                    reps = reps,
                    weightKg = weightKg,
                    loggedAt = loggedAt
                )
            )
            id
        }
    }

    suspend fun finish(sessionId: String, endedAt: Long) {
        require(endedAt >= 0L) { "endedAt must not be negative" }
        db.withTransaction {
            val active = requireNotNull(db.gymSessionDao().active()) { "No active gym session" }
            require(active.id == sessionId) { "Gym session is no longer active" }
            require(endedAt >= active.startedAt) { "endedAt must not be before startedAt" }
            check(db.gymSessionDao().finish(sessionId, endedAt) == 1) {
                "Gym session could not be finished"
            }
        }
    }

    private suspend fun details(session: GymSessionEntity) = WorkoutSessionDetailsUi(
        id = session.id,
        name = session.name,
        startedAt = session.startedAt,
        endedAt = session.endedAt,
        status = session.status,
        sets = db.gymSessionSetDao().forSession(session.id),
        programWeekday = session.programWeekday,
        plannedExercises = session.programWeekday
            ?.let { day -> db.workoutProgramDao().forDay(day).map { it.exerciseName } }
            .orEmpty()
    )

    companion object {
        const val ACTIVE = "active"
        const val FINISHED = "finished"

        /** أسماء أيام الأسبوع بالعربي بترتيب ISO: 1 = الاثنين … 7 = الأحد. */
        private val DAY_NAMES =
            listOf("الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد")

        fun dayName(weekday: Int): String {
            require(weekday in 1..7) { "weekday must be between 1 and 7" }
            return DAY_NAMES[weekday - 1]
        }
    }
}
