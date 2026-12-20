package com.mohammad.sport.data.ble

import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.round

/** قياس واحد خارج من الميزان. */
data class ScaleReading(
    val weightKg: Double,
    val bodyFatPercent: Double?,
    val heartRateBpm: Int?,
    val measuredAt: Instant?,
    val impedanceOhm: Double?,
    /** جاي من ذاكرة الميزان ولا من قياس حي. */
    val fromHistory: Boolean,
    /** آخر قياس في الذاكرة، حسب علم الميزان نفسه. */
    val historyComplete: Boolean = false,
)

/** اللي الميزان محتاجه عن صاحبه عشان يحسب تكوين الجسم. */
data class ScaleUser(
    val male: Boolean,
    val ageYears: Int,
    val heightCm: Int,
    val weightKg: Double,
)

/**
 * قراءة حمولات القياس.
 *
 * القياس الحي 26 بايت (أو 38 لو فيه مقاومة عالية التردد)، والمخزّن 27/28/39/40.
 * الترتيب: الوزن u16 صغير/100 كجم عند 0، الدهون u16/10 عند 2، الوقت عند 4
 * (سنة u16، شهر، يوم، ساعة، دقيقة، ثانية)، ست قيم مقاومة u16 عند 12، النبض u16
 * عند 24، وست قيم مقاومة عالية عند 26 لو الحزمة 38. الترتيب ده من وصف
 * البروتوكول في المشروعين المرجعيين، واتأكد على قياس حقيقي في التيست.
 */
object ScaleReadingCodec {

    private val LIVE_LENGTHS = setOf(26, 38)
    private val STORED_LENGTHS = setOf(27, 28, 39, 40)

    private const val WEIGHT_AT = 0
    private const val FAT_AT = 2
    private const val CLOCK_AT = 4
    private const val IMPEDANCE_AT = 12
    private const val PULSE_AT = 24
    private const val HIGH_IMPEDANCE_AT = 26
    private const val IMPEDANCE_SAMPLES = 6

    private const val POUND_IN_KG = 0.45359237
    private const val MAX_PULSE = 240
    private val PLAUSIBLE_IMPEDANCE = 100.0..1500.0

    fun live(body: ByteArray, pounds: Boolean = false): ScaleReading? =
        read(body, LIVE_LENGTHS, clockRequired = false, fromHistory = false, pounds = pounds)

    fun stored(body: ByteArray, pounds: Boolean = false): ScaleReading? =
        read(body, STORED_LENGTHS, clockRequired = true, fromHistory = true, pounds = pounds)

    private fun read(
        body: ByteArray,
        allowed: Set<Int>,
        clockRequired: Boolean,
        fromHistory: Boolean,
        pounds: Boolean,
    ): ScaleReading? {
        if (body.size !in allowed) return null

        val rawWeight = u16(body, WEIGHT_AT)
        if (rawWeight <= 0) return null
        val shown = rawWeight / 100.0
        val weightKg = if (pounds) shown * POUND_IN_KG else shown
        if (!weightKg.isFinite() || weightKg <= 0.0) return null

        // صفر في خانة الدهون معناها "مش مقروءة" مش "صفر دهون": الميزان بيبعتها
        // كده لو القياس اتعمل بحاجة على القدمين أو الحساب ما تمّش.
        val fatTenths = u16(body, FAT_AT)
        val bodyFat = fatTenths.takeIf { it in 1..750 }?.let { it / 10.0 }

        val measuredAt = clock(body)
        if (measuredAt == null && clockRequired) return null

        val pulseRaw = u16(body, PULSE_AT)
        val pulse = pulseRaw.takeIf { it in 1..MAX_PULSE }

        val hasHigh = body.size >= 38
        val impedance = impedance(body, IMPEDANCE_AT)
            ?: if (hasHigh) impedance(body, HIGH_IMPEDANCE_AT) else null

        val flagsAt = if (hasHigh) 38 else 26
        val complete = body.size > flagsAt + 1 && body[flagsAt + 1].toInt() == 0

        return ScaleReading(
            weightKg = weightKg,
            bodyFatPercent = bodyFat,
            heartRateBpm = pulse,
            measuredAt = measuredAt,
            impedanceOhm = impedance,
            fromHistory = fromHistory,
            historyComplete = complete,
        )
    }

    /**
     * أول قيمة مقاومة غير صفر، بعُشر أوم.
     *
     * فيه خلاف بين المرجعين هنا: openScale بيقرا 1..3999 أوم صريح و4000+ عُشر
     * أوم (سلوك عيلة Hagrid عموماً)، وhacs بيقول إن Scale 3 بيبعت عُشر أوم
     * دايماً (350 أوم حقيقية بتوصل 3500). القياس الحقيقي اللي في التيست
     * (5098 → 509.8 أوم) بيمشي مع التاني، فبنقسم على 10، وأي رقم يطلع بره
     * المدى المعقول بيرجع null بدل رقم غلط.
     */
    private fun impedance(body: ByteArray, at: Int): Double? {
        if (body.size < at + IMPEDANCE_SAMPLES * 2) return null
        for (sample in 0 until IMPEDANCE_SAMPLES) {
            val raw = u16(body, at + sample * 2)
            if (raw == 0) continue
            val ohm = raw / 10.0
            return if (ohm in PLAUSIBLE_IMPEDANCE) ohm else null
        }
        return null
    }

    private fun clock(body: ByteArray): Instant? {
        if (body.size < CLOCK_AT + 7) return null
        val year = u16(body, CLOCK_AT)
        val month = body[CLOCK_AT + 2].toInt() and 0xFF
        val day = body[CLOCK_AT + 3].toInt() and 0xFF
        val hour = body[CLOCK_AT + 4].toInt() and 0xFF
        val minute = body[CLOCK_AT + 5].toInt() and 0xFF
        val second = body[CLOCK_AT + 6].toInt() and 0xFF
        if (year < 2000 || year > 2100) return null
        return try {
            LocalDateTime.of(year, month, day, hour, minute, second)
                .atZone(ZoneId.systemDefault())
                .toInstant()
        } catch (error: DateTimeException) {
            null
        }
    }

    private fun u16(body: ByteArray, at: Int): Int =
        (body[at].toInt() and 0xFF) or ((body[at + 1].toInt() and 0xFF) shl 8)
}

/** الحمولات اللي بنبعتها للميزان. */
object ScaleEnrolment {

    const val USER_RECORD_BYTES = 69
    private const val HUID_BYTES = 30
    private const val UID_BYTES = 32

    /** ساعة الميزان: 8 بايت، السنة u16 صغير، وبعدها الشهر واليوم والساعة والدقيقة والثانية ويوم الأسبوع. */
    fun clock(now: ZonedDateTime = ZonedDateTime.now()): ByteArray = byteArrayOf(
        (now.year and 0xFF).toByte(),
        ((now.year shr 8) and 0xFF).toByte(),
        now.monthValue.toByte(),
        now.dayOfMonth.toByte(),
        now.hour.toByte(),
        now.minute.toByte(),
        now.second.toByte(),
        now.dayOfWeek.value.toByte(),
    )

    /** وحدة الوزن: 1 كجم، 2 رطل. بنكتب كجم عشان القياس يتسجل بالكيلو. */
    fun kilograms(): ByteArray = byteArrayOf(1)

    /**
     * سجل المستخدم اللي الميزان بيحسب بيه تكوين الجسم: 69 بايت،
     * هوية 30، معرّف 32، النوع، السن، الطول u16، الوزن u16 بالسنتي كجم، والنوع.
     */
    fun userRecord(
        huid: String,
        uid: String,
        user: ScaleUser,
        userType: Int = 0,
    ): ByteArray {
        val record = ByteArray(USER_RECORD_BYTES)
        putText(record, huid, 0, HUID_BYTES)
        putText(record, uid, HUID_BYTES, UID_BYTES)
        // على Scale 3: ذكر = 1، أنثى = 0.
        record[62] = (if (user.male) 1 else 0).toByte()
        record[63] = user.ageYears.coerceIn(0, 255).toByte()
        putU16(record, 64, user.heightCm.coerceIn(0, 0xFFFF))
        putU16(record, 66, round(user.weightKg * 100.0).toInt().coerceIn(0, 0xFFFF))
        record[68] = userType.coerceIn(0, 255).toByte()
        return record
    }

    /** هوية محلية لما الميزان ما بيبعتهاش: بادئة ثابتة وعنوان البلوتوث من غير فواصل. */
    fun localHuid(address: String): String = "SYN" + address.replace(":", "").replace("-", "").uppercase()

    fun localUid(seed: String): String = "u:" + seed.take(8).uppercase()

    private fun putText(target: ByteArray, text: String, at: Int, length: Int) {
        val raw = text.toByteArray(Charsets.UTF_8)
        raw.copyInto(target, at, 0, minOf(raw.size, length))
    }

    private fun putU16(target: ByteArray, at: Int, value: Int) {
        target[at] = (value and 0xFF).toByte()
        target[at + 1] = ((value shr 8) and 0xFF).toByte()
    }
}

/**
 * هل الجهاز ده من عيلة Hagrid؟ الاسم هو اللي بيحدد المسار، عشان المسار
 * القياسي يفضل زي ما هو لأي ميزان تاني.
 */
object HagridModels {

    /**
     * بس عيلة Scale 3. باقي موازين Hagrid (HONOR Scale 2، LUP-B19، DOBBY-B19،
     * HAG-B19، Scale 2 Pro) ليها نفس شكل الرسالة بس تخطيط تكوين جسم مختلف،
     * فتحويلها للمسار ده كان هيخليها تفشل مكان ما كانت شغالة.
     */
    private val FAMILY = listOf(
        "HAGRID",
        "HUAWEI SCALE 3",
    )

    fun isHagrid(name: String?): Boolean {
        if (name.isNullOrBlank()) return false
        val upper = name.uppercase()
        return FAMILY.any { upper.contains(it) }
    }
}
