package com.mohammad.sport.data.ble

import com.mohammad.sport.data.AppDb
import com.mohammad.sport.data.WeightEntryEntity
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlin.math.abs

/**
 * تخزين قياسات الميزان في سجل الوزن الموجود.
 *
 * المشكلة اللي بتحكم التصميم: الميزان بيرسل القياسات اللي اتبعتت قبل كده كل مرة
 * عميل يتوصل. لو خزّنا كل حاجة زي ما هي، السجل هيتكرر فيه نفس الوزن عشرات المرات
 * والقرار اللي على السجل (الاتجاه، المتوسط) هيطلع غلط من غير ما حد ياخد باله.
 * فالقرار هنا دالة صريحة ومختبرة، مش شرط مخفي جوه الكود.
 */
class ScaleWeightIntake(private val store: Store) {

    interface Store {
        suspend fun recent(): List<WeightEntryEntity>
        suspend fun insert(entry: WeightEntryEntity)
    }

    enum class Decision {
        STORE,
        DUPLICATE,
        OUT_OF_RANGE,
        TOO_OLD,
    }

    /** القياس جاي من الميزان ومعاه وقت ولا لأ، والقرار بيتاخد قبل أي كتابة. */
    suspend fun accept(measurement: WeightMeasurement, now: Instant, zone: ZoneId = ZoneId.systemDefault()): Decision =
        accept(measurement.weightKg, measurement.timestamp, null, now, zone)

    /**
     * نفس القرار، بس بنسبة دهون وبمدة قبول للقياس القديم.
     *
     * المدة بتتوسّع لما القياس جاي من ذاكرة الميزان: القياس المخزّن عمره أسابيع،
     * ومدة السبعة أيام بتاعة القياس الحي كانت هترمي تاريخه كله على الأرض.
     */
    suspend fun accept(
        weightKg: Double,
        measuredAt: Instant?,
        bodyFatPercent: Double?,
        now: Instant,
        zone: ZoneId = ZoneId.systemDefault(),
        oldestAccepted: Duration = OLDEST_ACCEPTED,
    ): Decision {
        val decision = decide(weightKg, measuredAt, now, store.recent(), zone, oldestAccepted)
        if (decision == Decision.STORE) {
            val day = measuredAt?.atZone(zone)?.toLocalDate() ?: LocalDate.now(zone)
            store.insert(
                WeightEntryEntity(
                    id = UUID.randomUUID().toString(),
                    dateEpochDay = day.toEpochDay(),
                    weightKg = weightKg,
                    bodyFatPct = bodyFatPercent?.takeIf { it in MIN_BODY_FAT_PCT..MAX_BODY_FAT_PCT },
                    source = SOURCE_BLE_SCALE,
                )
            )
        }
        return decision
    }

    companion object {
        const val SOURCE_BLE_SCALE = "BLE_SCALE"
        const val MIN_KG = 20.0
        const val MAX_KG = 400.0
        const val SAME_WEIGHT_KG = 0.05
        const val MIN_BODY_FAT_PCT = 1.0
        const val MAX_BODY_FAT_PCT = 75.0
        val OLDEST_ACCEPTED: Duration = Duration.ofDays(7)

        /** قياس من ذاكرة الميزان: سنة كاملة مدة معقولة لتاريخ يخص المستخدم. */
        val HISTORY_WINDOW: Duration = Duration.ofDays(400)

        /**
         * القرار بس، من غير كتابة. [recent] هو آخر القياسات المخزنة.
         */
        fun decide(
            weightKg: Double,
            measuredAt: Instant?,
            now: Instant,
            recent: List<WeightEntryEntity>,
            zone: ZoneId,
            oldestAccepted: Duration = OLDEST_ACCEPTED,
        ): Decision {
            if (!weightKg.isFinite() || weightKg < MIN_KG || weightKg > MAX_KG) return Decision.OUT_OF_RANGE
            if (measuredAt != null && measuredAt.isBefore(now.minus(oldestAccepted))) return Decision.TOO_OLD
            val day = measuredAt?.atZone(zone)?.toLocalDate() ?: now.atZone(zone).toLocalDate()
            val sameDaySameWeight = recent.any { entry ->
                entry.dateEpochDay == day.toEpochDay() && abs(entry.weightKg - weightKg) <= SAME_WEIGHT_KG
            }
            return if (sameDaySameWeight) Decision.DUPLICATE else Decision.STORE
        }
    }
}

/** التخزين الحقيقي على الجدول الموجود؛ مفيش تغيير في الـschema. */
class RoomWeightStore(private val db: AppDb) : ScaleWeightIntake.Store {
    override suspend fun recent(): List<WeightEntryEntity> = db.weightDao().all()

    override suspend fun insert(entry: WeightEntryEntity) = db.weightDao().insert(entry)
}
