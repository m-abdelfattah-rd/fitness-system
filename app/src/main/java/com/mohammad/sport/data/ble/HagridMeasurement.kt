package com.mohammad.sport.data.ble

import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** قياس واحد من ميزان Hagrid: وزن، ونسبة دهون، ونبض، ووقت. */
data class HagridReading(
    val weightKg: Double,
    val bodyFatPercent: Double?,
    val heartRateBpm: Int?,
    val measuredAt: Instant?,
    val impedanceOhm: Double?,
    /** جاي من ذاكرة الميزان (history) ولا من قياس حي. */
    val fromHistory: Boolean,
    /** آخر قياس في الذاكرة، حسب علم الميزان نفسه. */
    val historyComplete: Boolean = false,
)

/** بيانات المستخدم اللي الميزان بيحسب بيها تكوين الجسم. */
data class HagridProfile(
    val male: Boolean,
    val ageYears: Int,
    val heightCm: Int,
    val weightKg: Double,
)

/**
 * قراءة وكتابة حمولات Hagrid.
 *
 * القياس الحي 26 بايت (أو 38 لو فيه مقاومة عالية التردد)، والمخزّن 27/28/39/40.
 * التخطيط: الوزن u16 صغير/100 كجم، الدهون u16/10 نسبة، الوقت من 4 (سنة u16،
 * شهر، يوم، ساعة، دقيقة، ثانية)، النبض u16 عند 24، والمقاومة 6×u16 عند 12
 * (وعند 26 للمقاومة العالية لو الحزمة 38).
 */
object HagridMeasurements {

    private val REALTIME_LENGTHS = setOf(26, 38)
    private val HISTORY_LENGTHS = setOf(27, 28, 39, 40)

    private const val WEIGHT_OFFSET = 0
    private const val FAT_OFFSET = 2
    private const val TIME_OFFSET = 4
    private const val LOW_IMPEDANCE_OFFSET = 12
    private const val HEART_RATE_OFFSET = 24
    private const val HIGH_IMPEDANCE_OFFSET = 26
    private const val IMPEDANCE_SAMPLES = 6

    private const val MAX_HEART_RATE = 240

    /** مدى مقاومة جسم آدمي على ميزان بأربع إلكترودات؛ بره المدى ده الرقم مش مقاومة. */
    private val PLAUSIBLE_IMPEDANCE_OHM = 100.0..1500.0

    fun parseRealtime(payload: ByteArray, weightIsPounds: Boolean = false): HagridReading? =
        parse(payload, REALTIME_LENGTHS, timestampRequired = false, fromHistory = false, weightIsPounds = weightIsPounds)

    fun parseHistory(payload: ByteArray, weightIsPounds: Boolean = false): HagridReading? =
        parse(payload, HISTORY_LENGTHS, timestampRequired = true, fromHistory = true, weightIsPounds = weightIsPounds)

    private fun parse(
        payload: ByteArray,
        allowedLengths: Set<Int>,
        timestampRequired: Boolean,
        fromHistory: Boolean,
        weightIsPounds: Boolean,
    ): HagridReading? {
        if (payload.size !in allowedLengths) return null

        val rawWeight = u16(payload, WEIGHT_OFFSET)
        if (rawWeight <= 0) return null
        val hundredths = rawWeight / 100.0
        val weightKg = if (weightIsPounds) hundredths * 0.45359237 else hundredths
        if (!weightKg.isFinite() || weightKg <= 0.0) return null

        val rawFat = u16(payload, FAT_OFFSET)
        // صفر معناها "مش مقروء" مش "صفر دهون": الميزان بيبعتها كده لو الوزن
        // اتقاس بحاجة على القدمين أو الحساب ما تمّش.
        val bodyFat = rawFat.takeIf { it in 1..750 }?.let { it / 10.0 }

        val measuredAt = readTimestamp(payload)
        if (measuredAt == null && timestampRequired) return null

        val rawHeartRate = u16(payload, HEART_RATE_OFFSET)
        val heartRate = rawHeartRate.takeIf { it in 1..MAX_HEART_RATE }

        val hasHigh = payload.size >= 38
        val impedance = impedanceOhm(payload, LOW_IMPEDANCE_OFFSET)
            ?: if (hasHigh) impedanceOhm(payload, HIGH_IMPEDANCE_OFFSET) else null

        val flagsBase = if (hasHigh) 38 else 26
        val historyComplete = if (payload.size > flagsBase + 1) payload[flagsBase + 1].toInt() == 0 else false

        return HagridReading(
            weightKg = weightKg,
            bodyFatPercent = bodyFat,
            heartRateBpm = heartRate,
            measuredAt = measuredAt,
            impedanceOhm = impedance,
            fromHistory = fromHistory,
            historyComplete = historyComplete,
        )
    }

    /**
     * المقاومة أول قيمة غير صفر من الست قيم، بعُشر أوم.
     *
     * ملاحظة على المرجعين: openScale بيقرا 1..3999 أوم صريح و4000+ عُشر أوم
     * (ده سلوك عيلة Hagrid عموماً)، لكن hacs-huawei-scale بيقول إن Scale 3
     * بيبعت عُشر أوم دايماً: مقاومة 350 أوم حقيقية بتوصل 3500. الرقم ده
     * (3500 أوم) مستحيل فسيولوجياً، فبنمشي على قراءة Scale 3 هنا: عُشر أوم
     * دايماً، وأي قيمة تطلع بره المدى المعقول بترجع null بدل رقم غلط.
     */
    private fun impedanceOhm(payload: ByteArray, offset: Int): Double? {
        if (payload.size < offset + IMPEDANCE_SAMPLES * 2) return null
        for (index in 0 until IMPEDANCE_SAMPLES) {
            val raw = u16(payload, offset + index * 2)
            if (raw == 0) continue
            val ohm = raw / 10.0
            return if (ohm in PLAUSIBLE_IMPEDANCE_OHM) ohm else null
        }
        return null
    }

    private fun readTimestamp(payload: ByteArray): Instant? {
        if (payload.size < TIME_OFFSET + 7) return null
        val year = u16(payload, TIME_OFFSET)
        val month = payload[TIME_OFFSET + 2].toInt() and 0xFF
        val day = payload[TIME_OFFSET + 3].toInt() and 0xFF
        val hour = payload[TIME_OFFSET + 4].toInt() and 0xFF
        val minute = payload[TIME_OFFSET + 5].toInt() and 0xFF
        val second = payload[TIME_OFFSET + 6].toInt() and 0xFF
        if (year < 2000 || year > 2100) return null
        return try {
            LocalDateTime.of(year, month, day, hour, minute, second).atZone(ZoneId.systemDefault()).toInstant()
        } catch (error: DateTimeException) {
            null
        }
    }

    private fun u16(payload: ByteArray, offset: Int): Int =
        (payload[offset].toInt() and 0xFF) or ((payload[offset + 1].toInt() and 0xFF) shl 8)
}

/** الحمولات اللي بنبعتها للميزان. */
object HagridPayloads {

    const val USER_INFO_BYTES = 69
    private const val HUID_BYTES = 30
    private const val UID_BYTES = 32

    /** وقت الميزان: 8 بايت، السنة u16 صغير، وبعدها شهر/يوم/ساعة/دقيقة/ثانية/يوم الأسبوع. */
    fun currentTime(now: ZonedDateTime = ZonedDateTime.now()): ByteArray {
        val value = ByteArray(8)
        value[0] = (now.year and 0xFF).toByte()
        value[1] = ((now.year shr 8) and 0xFF).toByte()
        value[2] = now.monthValue.toByte()
        value[3] = now.dayOfMonth.toByte()
        value[4] = now.hour.toByte()
        value[5] = now.minute.toByte()
        value[6] = now.second.toByte()
        // يوم الأسبوع: 1 = الاثنين.
        value[7] = now.dayOfWeek.value.toByte()
        return value
    }

    /** وحدة الوزن: 1 كجم، 2 رطل. بنكتبها كجم عشان القياس يوصف بالكيلو. */
    fun weightUnitKilograms(): ByteArray = byteArrayOf(1)

    /**
     * ملف المستخدم اللي الميزان بيحسب بيه تكوين الجسم (69 بايت).
     * الميزان بيقبله مشفّر بمفتاح الشغل، ورد 01 مش خطأ: الميزان الحقيقي بيرد كده
     * وبيكمّل قياس عادي.
     */
    fun userInfo(
        huid: String,
        uid: String,
        male: Boolean,
        ageYears: Int,
        heightCm: Int,
        weightKg: Double,
        userType: Int = 0,
    ): ByteArray {
        val payload = ByteArray(USER_INFO_BYTES)
        putText(payload, huid, 0, HUID_BYTES)
        putText(payload, uid, HUID_BYTES, UID_BYTES)
        // ميزان Scale 3 بيستخدم male=1 / female=0 (الموازين التانية معكوسة).
        payload[62] = (if (male) 1 else 0).toByte()
        payload[63] = ageYears.coerceIn(0, 255).toByte()
        putU16(payload, 64, heightCm.coerceIn(0, 0xFFFF))
        // round مش toInt: 78.35 * 100 = 7834.999… في الفاصلة العائمة.
        val centiKg = kotlin.math.round(weightKg * 100.0).toInt().coerceIn(0, 0xFFFF)
        putU16(payload, 66, centiKg)
        payload[68] = userType.coerceIn(0, 255).toByte()
        return payload
    }

    /** HUID محلي لما الميزان ما يبعتهوش: بادئة ثابتة + عنوان البلوتوث من غير فواصل. */
    fun syntheticHuid(address: String): String =
        "SYN" + address.replace(":", "").replace("-", "").uppercase()

    /** معرّف مستخدم ثابت في التطبيق ده. */
    fun localUid(seed: String): String = "u:" + seed.take(8).uppercase()

    private fun putText(target: ByteArray, text: String, offset: Int, length: Int) {
        val raw = text.toByteArray(Charsets.UTF_8)
        val copy = minOf(raw.size, length)
        raw.copyInto(target, offset, 0, copy)
    }

    private fun putU16(target: ByteArray, offset: Int, value: Int) {
        target[offset] = (value and 0xFF).toByte()
        target[offset + 1] = ((value shr 8) and 0xFF).toByte()
    }
}

/**
 * الميزان بيعلن نفسه باسم زي "Hagrid-B29" أو "HUAWEI Scale 3 Pro-977".
 * الاسم هو اللي بيحدد إن ده ميزان Hagrid ولا ميزان BLE عادي، عشان المسار
 * القياسي يفضل زي ما هو لباقي الموازين.
 */
object HagridScaleNames {

    private val MARKERS = listOf(
        "HAGRID",
        "HUAWEI SCALE 3 PRO",
        "HUAWEI SCALE 3",
        "HONOR SCALE 2",
        "HUAWEI SCALE 2 PRO",
        "HAG-B19",
        "LUP-B19",
        "DOBBY-B19",
    )

    fun looksLikeHagrid(name: String?): Boolean {
        if (name.isNullOrBlank()) return false
        val upper = name.uppercase()
        return MARKERS.any { upper.contains(it) }
    }
}
