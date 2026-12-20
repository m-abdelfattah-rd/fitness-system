package com.mohammad.sport.data.repo

import androidx.room.withTransaction
import com.mohammad.sport.data.AppDb
import com.mohammad.sport.data.entity.DailyWellnessEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth

/** يوم في تقويم النشاط: التاريخ، والأنشطة اللي اتسجلت فيه فعلًا. */
data class ActivityDayUi(val date: LocalDate, val activities: List<String>)

/**
 * قرايات اليوم (خطوات، نبض راحة، نوم) وتقويم النشاط الشهري.
 *
 * مفيش صفر بيتكتب مكان قراية مش موجودة، ومفيش نشاط بيتحسب من غير صف حقيقي:
 * كل علامة في التقويم بتيجي من استعلام على الجدول اللي بيملكها.
 */
class DailyWellnessRepository(private val db: AppDb) {

    fun forDate(date: LocalDate): Flow<DailyWellnessEntity?> =
        db.dailyWellnessDao().flowForDate(date.toString())

    /** وقت النوم بالدقايق لليوم المختار، على صف اليوم نفسه. */
    suspend fun recordSleep(
        date: LocalDate,
        minutes: Int,
        updatedAt: Long = System.currentTimeMillis()
    ) {
        require(minutes in 1..(24 * 60)) { "sleep minutes must be between 1 and 1440" }
        require(updatedAt >= 0L) { "updatedAt must not be negative" }
        db.withTransaction {
            val current = db.dailyWellnessDao().byDate(date.toString())
            val base = current ?: DailyWellnessEntity(
                id = "wellness-${date}",
                localDate = date.toString(),
                source = MANUAL_SOURCE,
                updatedAt = updatedAt
            )
            db.dailyWellnessDao().upsert(base.copy(sleepMinutes = minutes, updatedAt = updatedAt))
        }
    }

    /**
     * قراية مستوردة (خطوات، نبض راحة، نوم) على يومها: بتتكتب في نفس صف اليوم،
     * وبتدمج مع اللي موجود بدل ما تمسحه، والقيمة اللي مش في الاستيراد بتفضل زي ما هي.
     * بترجع false لو مفيش قيمة تتحفظ أو التاريخ مش صالح.
     */
    suspend fun saveImportedReading(
        dateIso: String,
        steps: Int?,
        restingHeartRate: Int?,
        sleepMinutes: Int?,
        updatedAt: Long = System.currentTimeMillis()
    ): Boolean {
        if (steps == null && restingHeartRate == null && sleepMinutes == null) return false
        val date = runCatching { LocalDate.parse(dateIso) }.getOrNull() ?: return false
        require(updatedAt >= 0L) { "updatedAt must not be negative" }
        db.withTransaction {
            val current = db.dailyWellnessDao().byDate(date.toString())
            val base = current ?: DailyWellnessEntity(
                id = "wellness-$date",
                localDate = date.toString(),
                source = IMPORT_SOURCE,
                updatedAt = updatedAt
            )
            db.dailyWellnessDao().upsert(
                base.copy(
                    steps = steps ?: base.steps,
                    restingHeartRate = restingHeartRate ?: base.restingHeartRate,
                    sleepMinutes = sleepMinutes ?: base.sleepMinutes,
                    source = IMPORT_SOURCE,
                    updatedAt = updatedAt
                )
            )
        }
        return true
    }

    /**
     * تقويم الشهر لحد اليوم: لكل يوم، الأنشطة اللي اتسجلت فيه.
     * المشي مش موجود هنا لأن جدول القرايات مبيحملش دقايق مشي.
     */
    suspend fun activityCalendar(month: YearMonth, through: LocalDate): List<ActivityDayUi> {
        require(YearMonth.from(through) == month) { "through must be inside month" }
        val firstDay = month.atDay(1)
        val startDate = firstDay.toString()
        val endDate = through.toString()

        val mealDays = db.mealDao()
            .daysWithMeals(firstDay.toEpochDay(), through.toEpochDay())
            .map(LocalDate::ofEpochDay)
            .toSet()
        val waterDays = db.waterDao().datesWithEntries(startDate, endDate).toSet()
        val fastDays = (
            db.fastSessionDao().datesWithSessions(startDate, endDate) +
                db.fastDayLogDao().datesWithLogs(startDate, endDate)
            ).toSet()
        val workoutDays = db.workoutDao().datesWithEntries(startDate, endDate).toSet()
        val wellnessByDate = db.dailyWellnessDao()
            .forRange(startDate, endDate)
            .associateBy { it.localDate }

        return (1..through.dayOfMonth).map { dayOfMonth ->
            val date = month.atDay(dayOfMonth)
            val key = date.toString()
            val wellness = wellnessByDate[key]
            val activities = buildList {
                if (date in mealDays) add(MEAL_LABEL)
                if (key in waterDays) add(WATER_LABEL)
                if (key in fastDays) add(FAST_LABEL)
                if (key in workoutDays) add(GYM_LABEL)
                if (wellness?.sleepMinutes != null) add(SLEEP_LABEL)
            }
            ActivityDayUi(date, activities)
        }
    }

    companion object {
        const val MANUAL_SOURCE = "MANUAL"
        const val IMPORT_SOURCE = "HUAWEI_IMPORT"
        const val MEAL_LABEL = "أكل"
        const val WATER_LABEL = "مياه"
        const val FAST_LABEL = "صيام"
        const val GYM_LABEL = "جيم"
        const val SLEEP_LABEL = "نوم"
    }
}
