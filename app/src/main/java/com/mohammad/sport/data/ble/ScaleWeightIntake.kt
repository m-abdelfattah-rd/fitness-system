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
    suspend fun accept(measurement: WeightMeasurement, now: Instant, zone: ZoneId = ZoneId.systemDefault()): Decision {
        val decision = decide(measurement.weightKg, measurement.timestamp, now, store.recent(), zone)
        if (decision == Decision.STORE) {
            val day = measurement.timestamp?.atZone(zone)?.toLocalDate() ?: LocalDate.now(zone)
            store.insert(
                WeightEntryEntity(
                    id = UUID.randomUUID().toString(),
                    dateEpochDay = day.toEpochDay(),
                    weightKg = measurement.weightKg,
                    bodyFatPct = null,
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
        val OLDEST_ACCEPTED: Duration = Duration.ofDays(7)

        /**
         * القرار بس، من غير كتابة. [recent] هو آخر القياسات المخزنة.
         */
        fun decide(
            weightKg: Double,
            measuredAt: Instant?,
            now: Instant,
            recent: List<WeightEntryEntity>,
            zone: ZoneId,
        ): Decision {
            if (!weightKg.isFinite() || weightKg < MIN_KG || weightKg > MAX_KG) return Decision.OUT_OF_RANGE
            if (measuredAt != null && measuredAt.isBefore(now.minus(OLDEST_ACCEPTED))) return Decision.TOO_OLD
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
