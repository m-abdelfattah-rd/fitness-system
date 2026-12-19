package com.mohammad.sport.data.ble

/**
 * قراءة Heart Rate Measurement 0x2A37.
 *
 * الحزمة: flags بايت واحد، وبعده قيمة النبض (بايت أو بايتين حسب bit0)، وبعدها
 * energy expended (uint16 كيلوجول) لو bit3، وبعدها فترات RR (uint16 لكل واحدة،
 * بوحدة 1/1024 ثانية) لو bit4. الترتيب هو ترتيب البتات.
 */
object HeartRateFrames {

    private const val VALUE_IS_UINT16 = 0x01
    private const val SENSOR_CONTACT_DETECTED = 0x02
    private const val SENSOR_CONTACT_SUPPORTED = 0x04
    private const val ENERGY_EXPENDED_PRESENT = 0x08
    private const val RR_INTERVAL_PRESENT = 0x10

    private const val RR_TICK_SECONDS = 1.0 / 1024.0

    fun parse(frame: ByteArray): HeartRateSample? {
        if (frame.size < 2) return null
        val flags = frame[0].toInt() and 0xFF
        var at = 1

        val wide = flags and VALUE_IS_UINT16 != 0
        val bpm = if (wide) {
            if (frame.size < at + 2) return null
            val value = frame.u16(at)
            at += 2
            value
        } else {
            frame.u8(at).also { at += 1 }
        }
        // صفر أو 65535 معناها إن الحساس مش قادر يقرا، مش نبض حقيقي.
        if (bpm <= 0 || bpm == 0xFFFF) return null

        val contactSupported = flags and SENSOR_CONTACT_SUPPORTED != 0
        val contactDetected = if (contactSupported) flags and SENSOR_CONTACT_DETECTED != 0 else null

        var energyExpendedKj: Int? = null
        if (flags and ENERGY_EXPENDED_PRESENT != 0) {
            if (frame.size < at + 2) return null
            energyExpendedKj = frame.u16(at)
            at += 2
        }

        val rrIntervalsMs = mutableListOf<Double>()
        if (flags and RR_INTERVAL_PRESENT != 0) {
            while (at + 2 <= frame.size) {
                rrIntervalsMs += frame.u16(at) * RR_TICK_SECONDS * 1000.0
                at += 2
            }
            // bit4 معناه إن فيه فترة RR واحدة على الأقل؛ حزمة مفيهاش ولا واحدة ناقصة.
            if (rrIntervalsMs.isEmpty()) return null
        }

        return HeartRateSample(
            bpm = bpm,
            sensorContactDetected = contactDetected,
            sensorContactSupported = contactSupported,
            energyExpendedKj = energyExpendedKj,
            rrIntervalsMs = rrIntervalsMs,
        )
    }

    private fun ByteArray.u8(at: Int): Int = this[at].toInt() and 0xFF

    private fun ByteArray.u16(at: Int): Int = u8(at) or (u8(at + 1) shl 8)
}

/** نبضة واحدة من الساعة. */
data class HeartRateSample(
    val bpm: Int,
    val sensorContactDetected: Boolean?,
    val sensorContactSupported: Boolean,
    val energyExpendedKj: Int?,
    val rrIntervalsMs: List<Double>,
)
