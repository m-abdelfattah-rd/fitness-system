package com.mohammad.sport.data.ble

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset

/** وحدة الوزن اللي الميزان بعت بيها القياس. */
enum class WeightUnit { KILOGRAM, POUND }

/** قياس وزن واحد جاي من Weight Measurement 0x2A9D. */
data class WeightMeasurement(
    val weightKg: Double,
    val unit: WeightUnit,
    val timestamp: Instant?,
    val userId: Int?,
    val bmi: Double?,
    val heightM: Double?,
)

/** قياس تكوين جسم واحد جاي من Body Composition Measurement 0x2A9C. */
data class BodyCompositionMeasurement(
    val bodyFatPercent: Double,
    val timestamp: Instant?,
    val userId: Int?,
    /** Basal Metabolism بالكيلوجول: الوحدة في الـspec كيلوجول بخطوة 1، مش كالوري. */
    val basalMetabolismKj: Int?,
    val musclePercent: Double?,
    val muscleMassKg: Double?,
    val fatFreeMassKg: Double?,
    val softLeanMassKg: Double?,
    val bodyWaterMassKg: Double?,
    val impedanceOhm: Double?,
    val weightKg: Double?,
    val heightM: Double?,
)

/**
 * قراءة الحزم الخام لخدمة الوزن (0x181D) وخدمة تكوين الجسم (0x181B).
 *
 * الأرقام هنا كلها من GATT Specification Supplement: الحقول little-endian، والترتيب
 * هو ترتيب البتات في الـflags، وأي حقل مش موجود بيتخطى. الدالة بترجع null لو الحزمة
 * أقصر من اللي الـflags بتقوله، ومبتكمّلش بأصفار.
 */
object ScaleFrames {

    /** بايت واحد: bit0 وحدة القياس، bit1 وقت، bit2 رقم المستخدم، bit3 BMI وطول. */
    private const val WSS_UNIT_IMPERIAL = 0x01
    private const val WSS_TIMESTAMP = 0x02
    private const val WSS_USER_ID = 0x04
    private const val WSS_BMI_AND_HEIGHT = 0x08

    /** 16 بت: bit0 الوحدة، 1 وقت، 2 مستخدم، 3 metabolism، 4 عضلات%، 5 كتلة عضلات،
     *  6 كتلة بدون دهون، 7 كتلة ناعمة، 8 ماء الجسم، 9 مقاومة، 10 وزن، 11 طول، 12 حزمة متعددة. */
    private const val BCS_UNIT_IMPERIAL = 0x0001
    private const val BCS_TIMESTAMP = 0x0002
    private const val BCS_USER_ID = 0x0004
    private const val BCS_BASAL_METABOLISM = 0x0008
    private const val BCS_MUSCLE_PERCENT = 0x0010
    private const val BCS_MUSCLE_MASS = 0x0020
    private const val BCS_FAT_FREE_MASS = 0x0040
    private const val BCS_SOFT_LEAN_MASS = 0x0080
    private const val BCS_BODY_WATER_MASS = 0x0100
    private const val BCS_IMPEDANCE = 0x0200
    private const val BCS_WEIGHT = 0x0400
    private const val BCS_HEIGHT = 0x0800
    private const val BCS_MULTIPLE_PACKET = 0x1000

    private const val POUND_IN_KG = 0.45359237
    private const val INCH_IN_M = 0.0254

    fun parseWeight(frame: ByteArray): WeightMeasurement? {
        if (frame.size < 3) return null
        val flags = frame.u8(0)
        var at = 1

        val imperial = flags and WSS_UNIT_IMPERIAL != 0
        if (frame.size < at + 2) return null
        val rawWeight = frame.u16(at)
        at += 2
        val weightKg = if (imperial) rawWeight * 0.01 * POUND_IN_KG else rawWeight * 0.005

        var timestamp: Instant? = null
        if (flags and WSS_TIMESTAMP != 0) {
            timestamp = frame.readTimestamp(at) ?: return null
            at += 7
        }

        var userId: Int? = null
        if (flags and WSS_USER_ID != 0) {
            if (frame.size < at + 1) return null
            userId = frame.u8(at)
            at += 1
        }

        var bmi: Double? = null
        var heightM: Double? = null
        if (flags and WSS_BMI_AND_HEIGHT != 0) {
            if (frame.size < at + 4) return null
            bmi = frame.u16(at) * 0.1
            heightM = frame.u16(at + 2) * 0.001
            at += 4
        }

        return WeightMeasurement(
            weightKg = weightKg,
            unit = if (imperial) WeightUnit.POUND else WeightUnit.KILOGRAM,
            timestamp = timestamp,
            userId = userId,
            bmi = bmi,
            heightM = heightM,
        )
    }

    fun parseBodyComposition(frame: ByteArray): BodyCompositionMeasurement? {
        if (frame.size < 4) return null
        val flags = frame.u16(0)
        var at = 2

        // حزمة متعددة: القياس مقسوم على أكتر من حزمة، والقراءة الناقصة تفضل ناقصة.
        // بنرفضها بدل ما نطلع رقم من أول حزمة كأنه القياس الكامل.
        if (flags and BCS_MULTIPLE_PACKET != 0) return null

        val imperial = flags and BCS_UNIT_IMPERIAL != 0
        val bodyFatPercent = frame.u16(at) * 0.1
        at += 2

        var timestamp: Instant? = null
        if (flags and BCS_TIMESTAMP != 0) {
            timestamp = frame.readTimestamp(at) ?: return null
            at += 7
        }

        var userId: Int? = null
        if (flags and BCS_USER_ID != 0) {
            if (frame.size < at + 1) return null
            userId = frame.u8(at)
            at += 1
        }

        fun optionalU16(bit: Int): Int? {
            if (flags and bit == 0) return null
            if (frame.size < at + 2) return null
            val value = frame.u16(at)
            at += 2
            return value
        }

        val basalMetabolism = optionalU16(BCS_BASAL_METABOLISM)
        val musclePercent = optionalU16(BCS_MUSCLE_PERCENT)?.let { it * 0.1 }
        val muscleMass = optionalU16(BCS_MUSCLE_MASS)?.let { it.massKg(imperial) }
        val fatFreeMass = optionalU16(BCS_FAT_FREE_MASS)?.let { it.massKg(imperial) }
        val softLeanMass = optionalU16(BCS_SOFT_LEAN_MASS)?.let { it.massKg(imperial) }
        val bodyWaterMass = optionalU16(BCS_BODY_WATER_MASS)?.let { it.massKg(imperial) }
        val impedance = optionalU16(BCS_IMPEDANCE)?.let { it * 0.1 }
        val weight = optionalU16(BCS_WEIGHT)?.let { it.massKg(imperial) }
        val height = optionalU16(BCS_HEIGHT)?.let { it.heightM(imperial) }

        // optionalU16 بترجع null لو الحزمة اتقطعت، فلازم نتأكد إن كل حقل مطلوب اتقرا.
        fun promised(bit: Int, value: Any?): Boolean = (flags and bit) == 0 || value != null
        val requiredFieldsRead = promised(BCS_BASAL_METABOLISM, basalMetabolism) &&
            promised(BCS_MUSCLE_PERCENT, musclePercent) &&
            promised(BCS_MUSCLE_MASS, muscleMass) &&
            promised(BCS_FAT_FREE_MASS, fatFreeMass) &&
            promised(BCS_SOFT_LEAN_MASS, softLeanMass) &&
            promised(BCS_BODY_WATER_MASS, bodyWaterMass) &&
            promised(BCS_IMPEDANCE, impedance) &&
            promised(BCS_WEIGHT, weight) &&
            promised(BCS_HEIGHT, height)
        if (!requiredFieldsRead) return null

        return BodyCompositionMeasurement(
            bodyFatPercent = bodyFatPercent,
            timestamp = timestamp,
            userId = userId,
            basalMetabolismKj = basalMetabolism,
            musclePercent = musclePercent,
            muscleMassKg = muscleMass,
            fatFreeMassKg = fatFreeMass,
            softLeanMassKg = softLeanMass,
            bodyWaterMassKg = bodyWaterMass,
            impedanceOhm = impedance,
            weightKg = weight,
            heightM = height,
        )
    }

    /**
     * كتل تكوين الجسم: الـspec بيقول 0.005 كجم في SI و0.01 رطل في imperial
     * (نفس خطوة وزن الميزان)، مع إن عمود الـexponent في نفس الجدول مكتوب -3.
     * اخترنا اللي مكتوب في الـresolution نفسه لأنه مطابق لوزن خدمة الوزن.
     */
    private fun Int.massKg(imperial: Boolean): Double =
        if (imperial) this * 0.01 * POUND_IN_KG else this * 0.005

    /** الطول: 0.001 متر في SI، و0.1 بوصة في imperial. */
    private fun Int.heightM(imperial: Boolean): Double =
        if (imperial) this * 0.1 * INCH_IN_M else this * 0.001

    private fun ByteArray.u8(at: Int): Int = this[at].toInt() and 0xFF

    private fun ByteArray.u16(at: Int): Int = u8(at) or (u8(at + 1) shl 8)

    private fun ByteArray.readTimestamp(at: Int): Instant? {
        if (size < at + 7) return null
        val year = u16(at)
        val month = u8(at + 2)
        val day = u8(at + 3)
        val hour = u8(at + 4)
        val minute = u8(at + 5)
        val second = u8(at + 6)
        if (year < 1900 || month !in 1..12 || day !in 1..31 || hour > 23 || minute > 59 || second > 59) return null
        return try {
            LocalDateTime.of(year, month, day, hour, minute, second).toInstant(ZoneOffset.UTC)
        } catch (e: java.time.DateTimeException) {
            null
        }
    }
}
