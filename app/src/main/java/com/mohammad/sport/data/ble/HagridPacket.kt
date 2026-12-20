package com.mohammad.sport.data.ble

/**
 * شكل الرسالة على خصائص ميزان هواوي، وتقطيعها وجمعها.
 *
 * الميزان بيبعت ويستقبل رسايل صغيرة على الخصائص المخصصة، وكل رسالة ليها رأس
 * من ثلاث بايتات: نوع الرسالة، وطول الحمولة زايد تلاتة، وبايت فيه عدد القطع
 * الكلي في نصفه الأعلى وترتيب القطعة دي في نصفه الأسفل. بعد الرأس حمولة مش
 * بتزيد عن 15 بايت، وفي آخر الرسالة رقم تحقق من بايتين.
 *
 * نوع الرسالة أربع قيم: كتابة ساذجة وإشعار ساذج، وكتابة مقفولة وإشعار مقفول.
 * المقفول معناه إن الحمولة متشفّرة بمفتاح الشغل. رقم التحقق في اتجاه الكتابة
 * CRC-16/XMODEM (وبايتَي الرقم نفسهم أصفار وقت الحساب)، وفي اتجاه الإشعار
 * CRC-16/MODBUS على الرسالة من غير بايتَي الرقم.
 *
 * الحقائق دي من وصف بروتوكول Hagrid كما هو موثّق في oliexdev/openScale
 * (HuaweiHagridWspLib.kt) وPeter-Maguire/hacs-huawei-scale (protocol.py)،
 * والاتنين GPL-3.0: التخطيط حقيقة، والكود هنا مكتوب من التخطيط مش مترجم منهم.
 *
 * الملف ده بايتات ورياضة بس، عشان يتّست على الـJVM من غير جهاز ولا أندرويد.
 */

/** نوع القطعة على السلك. المقفول معناه إن الحمولة متشفّرة بمفتاح الشغل. */
enum class WireKind(val header: Int, val sealed: Boolean) {
    WRITE_PLAIN(0xDB, false),
    WRITE_SEALED(0xDC, true),
    NOTIFY_PLAIN(0xBD, false),
    NOTIFY_SEALED(0xCD, true),
    ;

    companion object {
        fun ofHeader(value: Int): WireKind? = entries.firstOrNull { it.header == value }
    }
}

/** قطعة واحدة بعد فك رأسها. */
class WirePiece(
    val kind: WireKind,
    val pieceCount: Int,
    val pieceIndex: Int,
    val body: ByteArray,
    val checksumOk: Boolean,
)

object HagridPacket {

    /** أقصى حمولة في القطعة الواحدة: ده اللي الميزان بيبعته، مش اختيار مننا. */
    const val PIECE_BODY_BYTES = 15

    private const val HEADER_BYTES = 3
    private const val CHECKSUM_BYTES = 2

    /** CRC-16/XMODEM، لقطع الكتابة: بداية صفر، كثير الحدود 0x1021، من غير انعكاس. */
    fun checksumOutbound(bytes: ByteArray, length: Int = bytes.size): Int {
        var crc = 0
        for (index in 0 until length) {
            crc = crc xor ((bytes[index].toInt() and 0xFF) shl 8)
            for (bit in 0 until 8) {
                crc = if (crc and 0x8000 != 0) ((crc shl 1) xor 0x1021) and 0xFFFF else (crc shl 1) and 0xFFFF
            }
        }
        return crc and 0xFFFF
    }

    /** CRC-16/MODBUS، لقطع الإشعار: بداية 0xFFFF، كثير الحدود المنعكس 0xA001. */
    fun checksumInbound(bytes: ByteArray, length: Int = bytes.size): Int {
        var crc = 0xFFFF
        for (index in 0 until length) {
            crc = crc xor (bytes[index].toInt() and 0xFF)
            for (bit in 0 until 8) {
                crc = if (crc and 1 != 0) (crc shr 1) xor 0xA001 else crc shr 1
            }
        }
        return crc and 0xFFFF
    }

    /**
     * تقطيع حمولة لقطع كتابة. القطعة الأولى بتعلن العدد الكلي، وكل قطعة شايلة
     * ترتيبها، فالجمع مش معتمد على الترتيب اللي بيوصل بيه.
     */
    fun encode(body: ByteArray, sealed: Boolean): List<ByteArray> {
        val kind = if (sealed) WireKind.WRITE_SEALED else WireKind.WRITE_PLAIN
        val count = maxOf(1, (body.size + PIECE_BODY_BYTES - 1) / PIECE_BODY_BYTES)
        val pieces = ArrayList<ByteArray>(count)
        var at = 0
        for (index in 0 until count) {
            val take = minOf(PIECE_BODY_BYTES, body.size - at)
            val piece = ByteArray(take + HEADER_BYTES + CHECKSUM_BYTES)
            piece[0] = kind.header.toByte()
            piece[1] = (take + HEADER_BYTES).toByte()
            piece[2] = ((((count - 1) and 0x0F) shl 4) or (index and 0x0F)).toByte()
            body.copyInto(piece, HEADER_BYTES, at, at + take)
            at += take
            // بايتا الرقم لسه صفرين، فالحساب على القطعة كلها صح.
            val crc = checksumOutbound(piece, piece.size)
            piece[piece.size - 2] = (crc and 0xFF).toByte()
            piece[piece.size - 1] = ((crc shr 8) and 0xFF).toByte()
            pieces.add(piece)
        }
        return pieces
    }

    /**
     * فك رأس قطعة إشعار. بيرجع null لو دي مش قطعة إشعار، أو أطول من اللي
     * بايت الطول بيقوله، أو رقم التحقق غلط (لما يكون مطلوباً).
     */
    fun decode(piece: ByteArray, checksumRequired: Boolean = true): WirePiece? {
        if (piece.size < HEADER_BYTES + CHECKSUM_BYTES) return null
        val kind = WireKind.ofHeader(piece[0].toInt() and 0xFF) ?: return null
        if (kind == WireKind.WRITE_PLAIN || kind == WireKind.WRITE_SEALED) return null
        val bodyLength = (piece[1].toInt() and 0xFF) - HEADER_BYTES
        if (bodyLength < 0) return null
        if (piece.size < bodyLength + HEADER_BYTES + CHECKSUM_BYTES) return null

        val declared = (piece[piece.size - 2].toInt() and 0xFF) or ((piece[piece.size - 1].toInt() and 0xFF) shl 8)
        val checksumOk = checksumInbound(piece, piece.size - CHECKSUM_BYTES) == declared
        if (checksumRequired && !checksumOk) return null

        val count = ((piece[2].toInt() shr 4) and 0x0F) + 1
        val index = piece[2].toInt() and 0x0F
        if (index >= count) return null

        return WirePiece(
            kind = kind,
            pieceCount = count,
            pieceIndex = index,
            body = piece.copyOfRange(HEADER_BYTES, HEADER_BYTES + bodyLength),
            checksumOk = checksumOk,
        )
    }

    /** هل البايتات دي قطعة إشعار Hagrid ولا حمولة عادية على خاصية قياسية؟ */
    fun looksLikePiece(bytes: ByteArray): Boolean {
        if (bytes.isEmpty()) return false
        val kind = WireKind.ofHeader(bytes[0].toInt() and 0xFF) ?: return false
        return kind == WireKind.NOTIFY_PLAIN || kind == WireKind.NOTIFY_SEALED
    }
}

/**
 * جمع حمولة مقسومة على قطع. كل خاصية ليها جامعها، لأن رسالتين على خاصيتين
 * ممكن يتلاقوا في نفس اللحظة.
 *
 * قطعة بترتيب صفر بتفتح رسالة جديدة وبتلغي أي جمع قديم، وقطعة استكمال من غير
 * بداية معروفة بتترمي بدل ما تتحسب في نص رسالة.
 */
class HagridAssembler(private val checksumRequired: Boolean = true) {

    private var expected = 0
    private var sealed = false
    private val parts = HashMap<Int, ByteArray>()

    /** هل آخر رسالة اكتملت كانت مقفولة؟ بيتقرأ بعد ما [push] ترجع حمولة. */
    var lastWasSealed: Boolean = false
        private set

    fun clear() {
        expected = 0
        sealed = false
        parts.clear()
    }

    fun push(piece: ByteArray): ByteArray? {
        val decoded = HagridPacket.decode(piece, checksumRequired) ?: return null
        if (decoded.pieceCount <= 1) {
            lastWasSealed = decoded.kind.sealed
            clear()
            return decoded.body
        }
        if (decoded.pieceIndex == 0) {
            clear()
            expected = decoded.pieceCount
            sealed = decoded.kind.sealed
        } else {
            if (expected == 0) return null
            if (expected != decoded.pieceCount || sealed != decoded.kind.sealed) {
                clear()
                return null
            }
        }
        parts[decoded.pieceIndex] = decoded.body
        if (parts.size < expected) return null

        var joined = ByteArray(0)
        for (index in 0 until expected) {
            val part = parts[index]
            if (part == null) {
                clear()
                return null
            }
            joined += part
        }
        lastWasSealed = sealed
        clear()
        return joined
    }
}
