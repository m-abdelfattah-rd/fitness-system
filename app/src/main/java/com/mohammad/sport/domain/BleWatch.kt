package com.mohammad.sport.domain

import java.util.UUID

/**
 * Pure BLE domain for Huawei Watch Fit 4 Pro. No Android, no GMS.
 *
 * Standard GATT used:
 *  - Heart Rate service 0x180D, Heart Rate Measurement 0x2A37 (notify).
 *  - Running Speed and Cadence 0x1814 / RSC Measurement 0x2A53 may expose
 *    cumulative stride count on some firmware; treated as a *candidate*
 *    step source only after on-device inspection confirms it.
 *
 * There is NO standard GATT "daily steps" characteristic, and Huawei's
 * proprietary step characteristic is undocumented. So steps are handled by
 * inspection: enumerate every service/characteristic, score candidates,
 * and only trust a value the user confirms against the watch face.
 * Anything unconfirmed falls back to Huawei Health import / manual entry.
 * Never invent a reading.
 */
object BleUuids {
    val HEART_RATE_SERVICE: UUID = uuid16(0x180D)
    val HEART_RATE_MEASUREMENT: UUID = uuid16(0x2A37)
    val BODY_SENSOR_LOCATION: UUID = uuid16(0x2A38)
    val RSC_SERVICE: UUID = uuid16(0x1814)
    val RSC_MEASUREMENT: UUID = uuid16(0x2A53)
    val DEVICE_INFORMATION: UUID = uuid16(0x180A)
    val BATTERY_SERVICE: UUID = uuid16(0x180F)
    val BATTERY_LEVEL: UUID = uuid16(0x2A19)
    val CCCD: UUID = uuid16(0x2902)

    fun uuid16(short: Int): UUID =
        UUID.fromString("0000%04x-0000-1000-8000-00805f9b34fb".format(short))
}

data class HeartRateReading(
    val bpm: Int,
    val sensorContact: Boolean?,
    val energyExpendedKj: Int?,
    val rrIntervalsMs: List<Double>,
    val atEpochMs: Long,
)

object HeartRateParser {
    /** Parse a 0x2A37 payload. Returns null on malformed/short data. */
    fun parse(data: ByteArray, atEpochMs: Long): HeartRateReading? {
        if (data.size < 2) return null
        val flags = data[0].toInt() and 0xFF
        var i = 1
        val bpm: Int
        if (flags and 0x01 != 0) { // UINT16 heart rate
            if (data.size < i + 2) return null
            bpm = u16le(data, i); i += 2
        } else {
            bpm = data[i].toInt() and 0xFF; i += 1
        }
        if (bpm <= 0 || bpm > 250) return null
        val contact = when ((flags shr 1) and 0x03) {
            2 -> false
            3 -> true
            else -> null // not supported / not detected
        }
        var energy: Int? = null
        if (flags and 0x08 != 0) {
            if (data.size < i + 2) return null
            energy = u16le(data, i); i += 2
        }
        val rr = mutableListOf<Double>()
        if (flags and 0x10 != 0) {
            while (i + 1 < data.size) {
                val raw = u16le(data, i); i += 2
                rr += raw * 1000.0 / 1024.0
            }
        }
        return HeartRateReading(bpm, contact, energy, rr, atEpochMs)
    }

    private fun u16le(d: ByteArray, i: Int): Int =
        (d[i].toInt() and 0xFF) or ((d[i + 1].toInt() and 0xFF) shl 8)
}

data class RscReading(
    val speedMps: Double,
    val cadenceSpm: Int,
    val strideLengthM: Double?,
    val totalDistanceM: Double?,
    val walking: Boolean?,
)

/** Parse 0x2A53 RSC Measurement. Cumulative fields are optional per flags. */
object RscParser {
    fun parse(data: ByteArray): RscReading? {
        if (data.size < 4) return null
        val flags = data[0].toInt() and 0xFF
        var i = 1
        val speedRaw = (data[i].toInt() and 0xFF) or ((data[i + 1].toInt() and 0xFF) shl 8)
        i += 2
        val cadence = data[i].toInt() and 0xFF; i += 1
        var stride: Double? = null
        var distance: Double? = null
        if (flags and 0x01 != 0) {
            if (data.size < i + 2) return null
            stride = ((data[i].toInt() and 0xFF) or ((data[i + 1].toInt() and 0xFF) shl 8)) / 100.0
            i += 2
        }
        if (flags and 0x02 != 0) {
            if (data.size < i + 4) return null
            var v = 0L
            for (k in 0 until 4) v = v or ((data[i + k].toLong() and 0xFF) shl (8 * k))
            distance = v / 10.0
            i += 4
        }
        val walking = if (flags and 0x04 != 0) null else true
        return RscReading(speedRaw / 256.0, cadence, stride, distance, walking)
    }
}

enum class WatchLinkState {
    IDLE, SCANNING, FOUND, BONDING, CONNECTING, DISCOVERING,
    STREAMING,           // HR notifications flowing
    CONNECTED_NO_HR,     // connected but no 0x180D: proprietary only
    DISCONNECTED, FAILED, BLUETOOTH_OFF, PERMISSION_DENIED,
}

enum class StepSource { RSC_CUMULATIVE, PROPRIETARY_CANDIDATE, IMPORT, MANUAL, UNKNOWN }

data class CharacteristicInfo(
    val serviceUuid: UUID,
    val uuid: UUID,
    val canRead: Boolean,
    val canNotify: Boolean,
    val canWrite: Boolean,
)

data class StepCandidate(
    val info: CharacteristicInfo,
    val score: Int,
    val reasonAr: String,
)

/**
 * Score characteristics as possible step sources during inspection.
 * A candidate is NEVER auto-trusted: the UI shows its raw value next to
 * "الرقم اللي على الساعة دلوقتي؟" and only a user-confirmed match is saved
 * as the step characteristic for this watch.
 */
object StepInspector {
    fun candidates(chars: List<CharacteristicInfo>): List<StepCandidate> =
        chars.mapNotNull { c ->
            var score = 0
            val reasons = mutableListOf<String>()
            if (c.uuid == BleUuids.RSC_MEASUREMENT) {
                score += 50; reasons += "RSC قياسي قد يحمل مسافة/خطوات تراكمية"
            }
            if (c.canNotify) { score += 10; reasons += "notify" }
            if (c.canRead) { score += 10; reasons += "read" }
            val short = shortUuid(c.uuid)
            if (short in 0xFE00..0xFEFF || isHuaweiVendor(c.uuid)) {
                score += 20; reasons += "vendor/Huawei proprietary"
            }
            if (c.uuid == BleUuids.HEART_RATE_MEASUREMENT ||
                c.uuid == BleUuids.BATTERY_LEVEL
            ) return@mapNotNull null
            if (score == 0) null
            else StepCandidate(c, score, reasons.joinToString("، "))
        }.sortedByDescending { it.score }

    fun shortUuid(u: UUID): Int =
        ((u.mostSignificantBits ushr 32) and 0xFFFF).toInt()

    /** Huawei vendor base UUIDs seen in the wild use non-SIG bases. */
    fun isHuaweiVendor(u: UUID): Boolean =
        u.toString().lowercase().contains("fe86") ||
            u.toString().lowercase().startsWith("0000fe")

    /**
     * Decode a candidate payload as little-endian uint16/uint32 step count.
     * Returns null unless the value is a plausible daily step count and
     * the user confirms it matches the watch.
     */
    fun decodeSteps(data: ByteArray): Long? {
        if (data.size < 2) return null
        val v: Long = when {
            data.size >= 4 -> {
                var x = 0L
                for (k in 0 until 4) x = x or ((data[k].toLong() and 0xFF) shl (8 * k))
                x
            }
            else -> ((data[0].toLong() and 0xFF) or ((data[1].toLong() and 0xFF) shl 8))
        }
        return if (v in 0..200_000) v else null
    }
}

data class WatchSessionSummary(
    val samples: Int,
    val avgBpm: Int?,
    val minBpm: Int?,
    val maxBpm: Int?,
)

object HeartRateSession {
    fun summarize(readings: List<HeartRateReading>): WatchSessionSummary {
        val valid = readings.filter { it.sensorContact != false }
        if (valid.isEmpty()) return WatchSessionSummary(0, null, null, null)
        val bpms = valid.map { it.bpm }
        return WatchSessionSummary(
            samples = valid.size,
            avgBpm = bpms.average().toInt(),
            minBpm = bpms.min(),
            maxBpm = bpms.max(),
        )
    }
}

/** Name matching for scan results; address is saved after first pairing. */
object WatchMatcher {
    private val hints = listOf("watch fit", "huawei watch", "fit 4", "huawei")
    fun looksLikeWatch(deviceName: String?): Boolean {
        val n = deviceName?.lowercase()?.trim().orEmpty()
        return n.isNotEmpty() && hints.any { it in n }
    }
}
