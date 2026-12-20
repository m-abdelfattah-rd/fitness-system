package com.mohammad.sport.data.ble

/**
 * تأطير WSP بتاع موازين هواوي (Hagrid): كل كتابة وكل إشعار على خصائص الميزان
 * بيلفّوا في إطار صغير، والقياس نفسه جوه الإطار ده.
 *
 * ```
 * +--------+--------+-----------+----------------+-----------+
 * | prefix | length | total/idx | payload (≤15)  | CRC16 LE  |
 * +--------+--------+-----------+----------------+-----------+
 * ```
 *
 * - prefix: `DB` كتابة ساذجة، `DC` كتابة مشفّرة، `BD` إشعار ساذج، `CD` إشعار مشفّر.
 * - length: طول الحمولة + 3.
 * - total/idx: النصف الأعلى = عدد الإطارات ناقص واحد، النصف الأسفل = ترتيب الإطار.
 * - CRC: XMODEM على إطار الكتابة (بايتات الـCRC نفسها أصفار وقت الحساب)،
 *   وMODBUS على إطار الإشعار من غير بايتات الـCRC.
 *
 * الحمولة الطويلة بتتقسّم إطارات كل واحد 15 بايت. الرقم ده مش اختيار: الميزان
 * بيبعت الإشعارات على 15 بايت حمولة كحد أقصى، والقراءة بتجمعهم بالترتيب.
 *
 * كل الدوال هنا خالصة من أندرويد (بايتات ورياضة) عشان تتّست على الـJVM من غير جهاز.
 */
object HagridFrames {

    const val PREFIX_WRITE_PLAIN = 0xDB
    const val PREFIX_WRITE_ENCRYPTED = 0xDC
    const val PREFIX_NOTIFY_PLAIN = 0xBD
    const val PREFIX_NOTIFY_ENCRYPTED = 0xCD

    /** أقصى حمولة في الإطار الواحد، وهي اللي الميزان بيبعت بيها. */
    const val CHUNK_BYTES = 15

    /** سقف الحمولة قبل التقسيم؛ مش بنقرب منه في البروتوكول ده (أطول رسالة 69 بايت). */
    const val MAX_PAYLOAD_BYTES = 238

    private const val HEADER_BYTES = 3
    private const val CRC_BYTES = 2

    /** إشعار واحد بعد فك الإطار، أو إطار ناقص من رسالة مقسومة. */
    data class Notification(
        val encrypted: Boolean,
        val totalFrames: Int,
        val frameIndex: Int,
        val payload: ByteArray,
        val crcValid: Boolean,
    ) {
        override fun equals(other: Any?): Boolean =
            other is Notification &&
                encrypted == other.encrypted &&
                totalFrames == other.totalFrames &&
                frameIndex == other.frameIndex &&
                crcValid == other.crcValid &&
                payload.contentEquals(other.payload)

        override fun hashCode(): Int {
            var result = encrypted.hashCode()
            result = 31 * result + totalFrames
            result = 31 * result + frameIndex
            result = 31 * result + crcValid.hashCode()
            result = 31 * result + payload.contentHashCode()
            return result
        }
    }

    fun isNotificationFrame(raw: ByteArray): Boolean =
        raw.isNotEmpty() && when (raw[0].toInt() and 0xFF) {
            PREFIX_NOTIFY_PLAIN, PREFIX_NOTIFY_ENCRYPTED -> true
            else -> false
        }

    /** CRC-16/XMODEM: بداية صفر، كثير الحدود 0x1021، من غير انعكاس. لإطارات الكتابة. */
    fun crcXmodem(data: ByteArray, length: Int = data.size): Int {
        var crc = 0
        for (index in 0 until length) {
            crc = crc xor ((data[index].toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if (crc and 0x8000 != 0) ((crc shl 1) xor 0x1021) and 0xFFFF else (crc shl 1) and 0xFFFF
            }
        }
        return crc and 0xFFFF
    }

    /** CRC-16/MODBUS: بداية 0xFFFF، كثير الحدود المنعكس 0xA001. لإطارات الإشعار. */
    fun crcModbus(data: ByteArray, length: Int = data.size): Int {
        var crc = 0xFFFF
        for (index in 0 until length) {
            crc = crc xor (data[index].toInt() and 0xFF)
            repeat(8) {
                crc = if (crc and 1 != 0) (crc shr 1) xor 0xA001 else crc shr 1
            }
        }
        return crc and 0xFFFF
    }

    /**
     * تقسيم حمولة لرسالة كتابة. الإطار الأول بيقول للميزان عدد الإطارات، وكل إطار
     * شايل ترتيبه، فالترتيب مش ضمني.
     */
    fun buildWriteFrames(payload: ByteArray, encrypted: Boolean): List<ByteArray> {
        require(payload.size <= MAX_PAYLOAD_BYTES) { "Hagrid payload too long: ${payload.size}" }
        val total = maxOf(1, (payload.size + CHUNK_BYTES - 1) / CHUNK_BYTES)
        val frames = ArrayList<ByteArray>(total)
        var offset = 0
        for (index in 0 until total) {
            val chunkLength = minOf(CHUNK_BYTES, payload.size - offset)
            val frame = ByteArray(chunkLength + HEADER_BYTES + CRC_BYTES)
            frame[0] = (if (encrypted) PREFIX_WRITE_ENCRYPTED else PREFIX_WRITE_PLAIN).toByte()
            frame[1] = (chunkLength + HEADER_BYTES).toByte()
            frame[2] = ((((total - 1) and 0x0F) shl 4) or (index and 0x0F)).toByte()
            payload.copyInto(frame, HEADER_BYTES, offset, offset + chunkLength)
            offset += chunkLength
            // بايتات الـCRC لسه أصفار، فالحساب على الإطار كامل صح.
            val crc = crcXmodem(frame, frame.size)
            frame[frame.size - 2] = (crc and 0xFF).toByte()
            frame[frame.size - 1] = ((crc shr 8) and 0xFF).toByte()
            frames.add(frame)
        }
        return frames
    }

    /** إطار إشعار واحد. بيرجع null لو الإطار مش إشعار أو أقصّر من اللي طوله بيقوله. */
    fun parseNotification(raw: ByteArray, requireValidCrc: Boolean = true): Notification? {
        if (raw.size < HEADER_BYTES + CRC_BYTES) return null
        val prefix = raw[0].toInt() and 0xFF
        if (prefix != PREFIX_NOTIFY_PLAIN && prefix != PREFIX_NOTIFY_ENCRYPTED) return null
        val payloadLength = (raw[1].toInt() and 0xFF) - HEADER_BYTES
        if (payloadLength < 0) return null
        if (raw.size < payloadLength + HEADER_BYTES + CRC_BYTES) return null

        val storedCrc = (raw[raw.size - 2].toInt() and 0xFF) or ((raw[raw.size - 1].toInt() and 0xFF) shl 8)
        val crcValid = crcModbus(raw, raw.size - CRC_BYTES) == storedCrc
        if (requireValidCrc && !crcValid) return null

        val total = ((raw[2].toInt() shr 4) and 0x0F) + 1
        val index = raw[2].toInt() and 0x0F
        if (index >= total) return null

        return Notification(
            encrypted = prefix == PREFIX_NOTIFY_ENCRYPTED,
            totalFrames = total,
            frameIndex = index,
            payload = raw.copyOfRange(HEADER_BYTES, HEADER_BYTES + payloadLength),
            crcValid = crcValid,
        )
    }

    /**
     * جمع رسالة مقسومة على إطارات. كل خاصية ليها جامعها الخاص، لأن رسالتين
     * على خاصيتين مختلفتين ممكن يتلاقوا في نفس اللحظة.
     *
     * الإطار اللي ترتيبه صفر بيفتح رسالة جديدة ويلغي أي جمع قديم، والإطار اللي
     * مش لاقي بداية صحيحة بيترمي بدل ما يتجمع في نص رسالة.
     */
    class Accumulator(private val requireValidCrc: Boolean = true) {

        private var expectedFrames = 0
        private var encrypted = false
        private val chunks = HashMap<Int, ByteArray>()

        /** هل آخر رسالة اكتملت كانت مشفّرة؟ بيتقرأ بعد ما [feed] ترجع حمولة. */
        var lastCompletedEncrypted: Boolean = false
            private set

        fun reset() {
            expectedFrames = 0
            encrypted = false
            chunks.clear()
        }

        /** بيرجع الحمولة كاملة لما آخر إطار يوصل، وغير كده null. */
        fun feed(raw: ByteArray): ByteArray? {
            val frame = parseNotification(raw, requireValidCrc) ?: return null
            if (frame.totalFrames <= 1) {
                lastCompletedEncrypted = frame.encrypted
                reset()
                return frame.payload
            }
            if (frame.frameIndex == 0) {
                reset()
                expectedFrames = frame.totalFrames
                encrypted = frame.encrypted
            } else {
                if (expectedFrames == 0) return null
                if (expectedFrames != frame.totalFrames || encrypted != frame.encrypted) {
                    reset()
                    return null
                }
            }
            chunks[frame.frameIndex] = frame.payload
            if (chunks.size < expectedFrames) return null
            val complete = ByteArray(0)
            var joined = complete
            for (index in 0 until expectedFrames) {
                val chunk = chunks[index]
                if (chunk == null) {
                    reset()
                    return null
                }
                joined += chunk
            }
            lastCompletedEncrypted = encrypted
            reset()
            return joined
        }
    }
}
