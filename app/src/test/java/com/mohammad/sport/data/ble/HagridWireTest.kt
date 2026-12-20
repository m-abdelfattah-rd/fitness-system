package com.mohammad.sport.data.ble

import java.time.ZoneId
import java.time.ZonedDateTime
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبارات بروتوكول Hagrid.
 *
 * المهم هنا إن الاختبار مش بيسأل الكود بتاعنا يتأكد من نفسه: كل حاجة ليها طرف
 * تاني مكتوب جوه الاختبار بمكتبات جافا مباشرة (`javax.crypto` و`MessageDigest`)،
 * ومفيش أي استدعاء لـ[HagridCrypto] ولا [HagridPacket] في الطرف التاني.
 * التوكنات ومفتاح الجلسة وشفرة AES-CTR كمان متوقعين كأرقام ثابتة محسوبة برّه.
 *
 * وفيه قياس حقيقي متسجّل من ميزان Scale 3 (من بيانات اختبار مشروع openScale،
 * اللي نشرها كدليل على البروتوكول): ثلاث قطع فيها مفتاح الشغل مقفول، وثلاث
 * قطع فيها قياس مقفول. الاختبار بيفكهم ويقارن الأرقام اللي الميزان بعتها.
 */
class HagridWireTest {

    private val address = "C8:3F:26:12:34:56"
    private val randA = ByteArray(16) { it.toByte() }
    private val randB = ByteArray(16) { (it + 0x10).toByte() }

    // محسوبة برّه من وصف البروتوكول: توكن التطبيق، توكن الميزان، ومفتاح الجلسة
    // لنفس الـrand وعنوان البلوتوث فوق.
    private val expectedAppProof = "E2C2C283C9545D4D67BCE6E302AE0C0F274571455D92148746D037FE100DEF58"
    private val expectedScaleProof = "7D1C75CA91EF42B547EA1738B98B2EC2C853D53873FE617666E9A06839B7D052"
    private val expectedSessionKey = "2EE1AF017C106F5B7464FCD1294B640F"

    // AES-128-CTR من OpenSSL: المفتاح فوق، IV = AABB…8899، النص = 00..0F.
    private val expectedCtr = "9D2D7AE09DC971E0EF9896EBE18B9F3B"

    // قياس حقيقي متسجّل: مفتاح الشغل مقفول (قطع كتابة DC)، وبعده القياس مقفول
    // (قطع إشعار CD). عنوان البلوتوث في التسجيل 38:1E:C7:66:08:D3.
    private val captureAddress = "38:1E:C7:66:08:D3"
    private val captureWorkKeyFrames = listOf(
        "dc12203b033efce70954e24a3a06ac75603b418e",
        "dc12218a68cb34e5250a6c185813b62e6958c13f",
        "dc0522a49ddc06",
    )
    private val captureMeasurementFrames = listOf(
        "cd1220ddae5ad500d352ad002d9ab60055a313f1",
        "cd12216d4c5b1e4fa529d8fc4225d8db8b3726b3",
        "cd0f222285c5b012308c6ee4a7829efa52",
    )
    private val captureWorkKey = "36697370363671706D64386733696B62"
    private val capturePlain = "B1212D01EA07080917271DA0EA13000000000000000000006100"

    // ------------------------------------------------------------------ CRC

    @Test
    fun checksumsMatchTheStandardCheckValue() {
        val sample = "123456789".toByteArray(Charsets.US_ASCII)
        assertEquals(0x31C3, HagridPacket.checksumOutbound(sample))
        assertEquals(0x4B37, HagridPacket.checksumInbound(sample))
    }

    // ------------------------------------------------------------- framing

    @Test
    fun aLongBodyIsSplitIntoFifteenBytePieces() {
        val body = ByteArray(ScaleEnrolment.USER_RECORD_BYTES) { it.toByte() }
        val pieces = HagridPacket.encode(body, sealed = false)

        assertEquals(5, pieces.size) // 69 = 15+15+15+15+9
        assertEquals(20, pieces[0].size) // 15 حمولة + 3 رأس + 2 رقم
        assertEquals(0xDB, pieces[0][0].toInt() and 0xFF)
        assertEquals(18, pieces[0][1].toInt() and 0xFF)
        assertEquals(0x40, pieces[0][2].toInt() and 0xFF) // 5 قطع، الترتيب 0
        assertEquals(0x44, pieces[4][2].toInt() and 0xFF)
        assertEquals(14, pieces[4].size) // 9 حمولة + 5
        assertEquals(0xDC, HagridPacket.encode(body, sealed = true)[0][0].toInt() and 0xFF)

        var joined = ByteArray(0)
        for (piece in pieces) joined += piece.copyOfRange(3, piece.size - 2)
        assertArrayEquals(body, joined)
    }

    @Test
    fun anEmptyBodyStillMakesOneValidPiece() {
        // طلب القياس هو كتابة فاضية، لازم تطلع قطعة صحيحة مش صفر بايت.
        val pieces = HagridPacket.encode(ByteArray(0), sealed = false)
        assertEquals(1, pieces.size)
        assertEquals(5, pieces[0].size)
        assertEquals(3, pieces[0][1].toInt() and 0xFF)
    }

    @Test
    fun theAssemblerRebuildsABodyFromItsPieces() {
        val body = ByteArray(40) { (it * 3).toByte() }
        val pieces = notifyPieces(body)
        assertEquals(3, pieces.size)

        val assembler = HagridAssembler()
        assertNull(assembler.push(pieces[0]))
        assertNull(assembler.push(pieces[1]))
        assertArrayEquals(body, assembler.push(pieces[2]))
        assertFalse(assembler.lastWasSealed)
    }

    @Test
    fun aPieceWithABadChecksumIsRejected() {
        val pieces = notifyPieces(ByteArray(20) { it.toByte() })
        val corrupted = pieces[0].copyOf()
        corrupted[4] = (corrupted[4].toInt() xor 0xFF).toByte()
        assertNull(HagridPacket.decode(corrupted))
        assertNull(HagridAssembler().push(corrupted))
    }

    @Test
    fun aTruncatedPieceIsRejected() {
        val pieces = notifyPieces(ByteArray(30) { it.toByte() })
        assertNull(HagridPacket.decode(pieces[0].copyOfRange(0, 6)))
    }

    @Test
    fun aContinuationPieceWithoutAStartIsDropped() {
        val bodyA = ByteArray(30) { (it + 1).toByte() }
        val bodyB = ByteArray(30) { (it + 101).toByte() }
        val piecesA = notifyPieces(bodyA)
        val piecesB = notifyPieces(bodyB)

        val assembler = HagridAssembler()
        assertNull(assembler.push(piecesA[1])) // استكمال من غير بداية
        assertNull(assembler.push(piecesB[0]))
        assertArrayEquals(bodyB, assembler.push(piecesB[1]))
    }

    @Test
    fun aNewStartDiscardsTheOldBody() {
        val bodyA = ByteArray(30) { (it + 11).toByte() }
        val bodyB = ByteArray(30) { (it + 41).toByte() }
        val piecesA = notifyPieces(bodyA)
        val piecesB = notifyPieces(bodyB)

        val assembler = HagridAssembler()
        assertNull(assembler.push(piecesA[0]))
        assertNull(assembler.push(piecesB[0]))
        assertArrayEquals(bodyB, assembler.push(piecesB[1]))
    }

    // ------------------------------------------------------------- handshake

    @Test
    fun theProofsMatchTheIndependentComputation() {
        // نفس الحساب بمكتبات جافا مباشرة، من غير ما نستدعي HagridCrypto.
        assertEquals(expectedAppProof, hex(ownProof(randA, randB, HagridKeys.CAK, "1123")))
        assertEquals(expectedScaleProof, hex(ownProof(randA, randB, HagridKeys.CAK, "9856")))

        assertEquals(
            expectedAppProof,
            hex(HagridCrypto.proof(randA, randB, HagridKeys.CAK, Direction.APP_TO_SCALE)),
        )
        assertEquals(
            expectedScaleProof,
            hex(HagridCrypto.proof(randA, randB, HagridKeys.CAK, Direction.SCALE_TO_APP)),
        )
    }

    @Test
    fun theChallengeAnswerIsOurRandomNumberThenTheProof() {
        val answer = HagridCrypto.challengeAnswer(randA, randB, HagridKeys.CAK)
        assertEquals(48, answer.size)
        assertArrayEquals(randB, answer.copyOfRange(0, 16))
        assertEquals(expectedAppProof, hex(answer.copyOfRange(16, 48)))
    }

    @Test
    fun theScaleAnswerVerifiesAndAWrongKeyDoesNot() {
        val fromScale = HagridCrypto.proof(randA, randB, HagridKeys.CAK, Direction.SCALE_TO_APP)
        assertTrue(HagridCrypto.matchesProof(fromScale, randA, randB, HagridKeys.CAK))
        // بعض النسخ بتحط بايت حالة بعد الإثبات.
        assertTrue(HagridCrypto.matchesProof(fromScale + byteArrayOf(0), randA, randB, HagridKeys.CAK))
        assertFalse(HagridCrypto.matchesProof(fromScale, randA, randB, ByteArray(16) { 0x11 }))
        assertFalse(HagridCrypto.matchesProof(fromScale.copyOfRange(0, 20), randA, randB, HagridKeys.CAK))
    }

    @Test
    fun theSessionKeyMatchesTheIndependentComputation() {
        assertEquals(expectedSessionKey, hex(ownSessionKey(address)))
        assertEquals(expectedSessionKey, hex(HagridCrypto.sessionKeyFor(HagridKeys.C1, HagridKeys.C2, address)))
    }

    @Test
    fun aesCtrMatchesTheOpenSslVector() {
        val plain = ByteArray(16) { it.toByte() }
        val key = HagridCrypto.fromHex(expectedSessionKey)
        val iv = HagridCrypto.fromHex("AABBCCDDEEFF00112233445566778899")
        assertEquals(expectedCtr, hex(HagridCrypto.xorStream(plain, key, iv)))
        assertEquals(expectedCtr, hex(ownCtr(plain, key, iv)))
    }

    // -------------------------------------------------------- قياس حقيقي

    @Test
    fun aCapturedWeighInDecodesToTheNumbersTheScaleSent() {
        val sessionKey = ownSessionKey(captureAddress)
        assertEquals("D680F0F3B50576A74C8815653E8B7243", hex(sessionKey))

        // قطع مفتاح الشغل متسجّلة ككتابة (DC). الاختبار بيغيّر بايت النوع بس
        // لـCD ويعيد حساب رقم التحقق، والعدّاد والحمولة زي ما اتسجلوا بالظبط،
        // فالجمع بيمشي على الترتيب الحقيقي اللي الميزان بعته.
        val workKeyAssembler = HagridAssembler()
        var sealedWorkKey: ByteArray? = null
        for (frame in captureWorkKeyFrames) {
            sealedWorkKey = workKeyAssembler.push(asNotify(unhex(frame))) ?: sealedWorkKey
        }
        val workKey = ownOpen(sealedWorkKey!!, sessionKey)!!
        assertEquals(captureWorkKey, hex(workKey))

        // قطع القياس متسجّلة كإشعار فعلاً: بتمشي زي ما هي في الجامع، وده بيختبر
        // رقم التحقق كمان، لأن أي بايت غلط كان هيترمي.
        val assembler = HagridAssembler()
        var sealedReading: ByteArray? = null
        for (frame in captureMeasurementFrames) {
            sealedReading = assembler.push(unhex(frame)) ?: sealedReading
        }
        assertTrue(assembler.lastWasSealed)
        val plain = ownOpen(sealedReading!!, workKey)!!
        assertEquals(capturePlain, hex(plain))

        val reading = ScaleReadingCodec.live(plain)
        assertNotNull(reading)
        assertEquals(86.25, reading!!.weightKg, 0.0001)
        assertEquals(30.1, reading.bodyFatPercent!!, 0.0001)
        assertEquals(97, reading.heartRateBpm)
        assertEquals(509.8, reading.impedanceOhm!!, 0.0001)
        assertFalse(reading.fromHistory)
        val at = reading.measuredAt!!.atZone(ZoneId.systemDefault())
        assertEquals(2026, at.year)
        assertEquals(8, at.monthValue)
        assertEquals(9, at.dayOfMonth)
        assertEquals(23, at.hour)
        assertEquals(39, at.minute)
        assertEquals(29, at.second)
    }

    // ------------------------------------------------------------- readings

    @Test
    fun aWeightOnlyReadingReportsNoBodyFatInsteadOfZero() {
        val body = readingBody(weightHundredths = 8120, fatTenths = 0, pulse = 0, impedance = 0, length = 26)
        val reading = ScaleReadingCodec.live(body)
        assertNotNull(reading)
        assertEquals(81.2, reading!!.weightKg, 0.0001)
        assertNull(reading.bodyFatPercent)
        assertNull(reading.heartRateBpm)
        assertNull(reading.impedanceOhm)
    }

    @Test
    fun aPoundReadingIsConvertedToKilograms() {
        val body = readingBody(weightHundredths = 17000, fatTenths = 200, pulse = 60, impedance = 0, length = 26)
        val reading = ScaleReadingCodec.live(body, pounds = true)
        assertEquals(77.11, reading!!.weightKg, 0.01)
    }

    @Test
    fun aStoredRecordNeedsARealClock() {
        val valid = readingBody(weightHundredths = 7900, fatTenths = 231, pulse = 61, impedance = 3520, length = 40)
        val record = ScaleReadingCodec.stored(valid)
        assertNotNull(record)
        assertTrue(record!!.fromHistory)
        assertEquals(79.0, record.weightKg, 0.0001)
        assertEquals(23.1, record.bodyFatPercent!!, 0.0001)
        assertTrue(record.historyComplete) // علم الاكتمال صفر = خلصت الذاكرة

        val broken = valid.copyOf()
        broken[4] = 0
        broken[5] = 0 // سنة صفر
        assertNull(ScaleReadingCodec.stored(broken))
        // نفس الحزمة مش مسموحة كقياس حي، ولا العكس.
        assertNull(ScaleReadingCodec.live(valid))
    }

    @Test
    fun anUnfinishedStoredRecordSaysSo() {
        val body = readingBody(weightHundredths = 7850, fatTenths = 220, pulse = 64, impedance = 3480, length = 40)
        body[39] = 1 // علم الاكتمال مش صفر
        assertFalse(ScaleReadingCodec.stored(body)!!.historyComplete)
    }

    // -------------------------------------------------------------- payloads

    @Test
    fun theUserRecordHasTheDocumentedLayout() {
        val user = ScaleUser(male = true, ageYears = 23, heightCm = 178, weightKg = 78.35)
        val record = ScaleEnrolment.userRecord("SYNC83F26123456", "u:SPORT01", user)
        assertEquals(69, record.size)
        assertEquals("SYNC83F26123456", String(record.copyOfRange(0, 15), Charsets.US_ASCII))
        assertEquals("u:SPORT01", String(record.copyOfRange(30, 39), Charsets.US_ASCII))
        assertEquals(1, record[62].toInt()) // ذكر = 1 على Scale 3
        assertEquals(23, record[63].toInt())
        assertEquals(178, (record[64].toInt() and 0xFF) or ((record[65].toInt() and 0xFF) shl 8))
        assertEquals(7835, (record[66].toInt() and 0xFF) or ((record[67].toInt() and 0xFF) shl 8))

        val female = ScaleEnrolment.userRecord("H", "u:X", ScaleUser(false, 30, 160, 60.0))
        assertEquals(0, female[62].toInt())
    }

    @Test
    fun theClockPayloadIsEightBytesLittleEndian() {
        val now = ZonedDateTime.of(2026, 12, 20, 7, 15, 42, 0, ZoneId.of("Africa/Cairo"))
        val body = ScaleEnrolment.clock(now)
        assertEquals(8, body.size)
        assertEquals(2026, (body[0].toInt() and 0xFF) or ((body[1].toInt() and 0xFF) shl 8))
        assertEquals(12, body[2].toInt())
        assertEquals(20, body[3].toInt())
        assertEquals(7, body[4].toInt())
        assertEquals(15, body[5].toInt())
        assertEquals(42, body[6].toInt())
        assertEquals(7, body[7].toInt()) // الأحد = 7 حسب ISO
    }

    @Test
    fun theAdvertisedNameSelectsTheHagridPath() {
        assertTrue(HagridModels.isHagrid("Hagrid-B29"))
        assertTrue(HagridModels.isHagrid("HUAWEI Scale 3 Pro-977"))
        assertTrue(HagridModels.isHagrid("HUAWEI Scale 3-abc"))
        assertFalse(HagridModels.isHagrid("MI Scale 2"))
        // موازين Hagrid التانية ليها تخطيط تكوين جسم مختلف: لازم تفضل على
        // المسار القياسي بدل ما تتحوّل لمسار Scale 3 وتفشل.
        assertFalse(HagridModels.isHagrid("HONOR Scale 2"))
        assertFalse(HagridModels.isHagrid("HUAWEI Scale 2 Pro"))
        assertFalse(HagridModels.isHagrid("LUP-B19"))
        assertFalse(HagridModels.isHagrid("DOBBY-B19"))
        assertFalse(HagridModels.isHagrid(null))
        assertFalse(HagridModels.isHagrid(""))
    }

    // --------------------------------------------------- طرف تاني مستقل

    /** HMAC-SHA256 بمكتبات جافا مباشرة. */
    private fun ownMac(key: ByteArray, message: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(message)
    }

    /** إثبات المصافحة بالوصف، من غير HagridCrypto. */
    private fun ownProof(randA: ByteArray, randB: ByteArray, cak: ByteArray, tag: String): ByteArray {
        val both = randA + randB
        val inner = ownMac(cak + tag.toByteArray(Charsets.US_ASCII), both)
        return ownMac(inner, both)
    }

    /** مفتاح الجلسة بالوصف، من غير HagridCrypto. */
    private fun ownSessionKey(bluetoothAddress: String): ByteArray {
        val salt = (bluetoothAddress.replace(":", "").uppercase() + "0000").toByteArray(Charsets.US_ASCII)
        val mixed = ByteArray(16) { i ->
            ((((HagridKeys.C1[i].toInt() and 0xFF) shl 4) xor (HagridKeys.C2[i].toInt() and 0xFF)) and 0xFF).toByte()
        }
        val first = java.security.MessageDigest.getInstance("SHA-256").digest(mixed).copyOfRange(0, 16)
        val folded = ByteArray(16) { i ->
            ((((first[i].toInt() and 0xFF) shr 6) xor (salt[i].toInt() and 0xFF)) and 0xFF).toByte()
        }
        return java.security.MessageDigest.getInstance("SHA-256").digest(folded).copyOfRange(0, 16)
    }

    private fun ownCtr(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/CTR/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
        return cipher.doFinal(data)
    }

    private fun ownOpen(sealed: ByteArray, key: ByteArray): ByteArray? {
        if (sealed.size < 16) return null
        return ownCtr(sealed.copyOfRange(16, sealed.size), key, sealed.copyOfRange(0, 16))
    }

    /** تأطير إشعار (BD/CD) برقم تحقق MODBUS، مكتوب هنا مش في الكود اللي بنختبره. */
    private fun notifyPieces(body: ByteArray, sealed: Boolean = false): List<ByteArray> {
        val count = maxOf(1, (body.size + 14) / 15)
        val pieces = ArrayList<ByteArray>(count)
        var at = 0
        for (index in 0 until count) {
            val take = minOf(15, body.size - at)
            val piece = ByteArray(take + 5)
            piece[0] = (if (sealed) 0xCD else 0xBD).toByte()
            piece[1] = (take + 3).toByte()
            piece[2] = ((((count - 1) and 0x0F) shl 4) or (index and 0x0F)).toByte()
            body.copyInto(piece, 3, at, at + take)
            at += take
            val crc = ownModbus(piece, piece.size - 2)
            piece[piece.size - 2] = (crc and 0xFF).toByte()
            piece[piece.size - 1] = ((crc shr 8) and 0xFF).toByte()
            pieces.add(piece)
        }
        return pieces
    }

    /** نفس القطعة المتسجّلة، ببايت نوع إشعار ورقم تحقق MODBUS. */
    private fun asNotify(raw: ByteArray): ByteArray {
        val piece = raw.copyOf()
        piece[0] = (if (raw[0].toInt() and 0xFF == 0xDC) 0xCD else 0xBD).toByte()
        val crc = ownModbus(piece, piece.size - 2)
        piece[piece.size - 2] = (crc and 0xFF).toByte()
        piece[piece.size - 1] = ((crc shr 8) and 0xFF).toByte()
        return piece
    }

    private fun ownModbus(bytes: ByteArray, length: Int): Int {
        var crc = 0xFFFF
        for (index in 0 until length) {
            crc = crc xor (bytes[index].toInt() and 0xFF)
            for (bit in 0 until 8) {
                crc = if (crc and 1 != 0) (crc shr 1) xor 0xA001 else crc shr 1
            }
        }
        return crc and 0xFFFF
    }

    /** حمولة قياس بالتخطيط الموثّق، للاختبارات اللي مش عندها تسجيل حقيقي. */
    private fun readingBody(
        weightHundredths: Int,
        fatTenths: Int,
        pulse: Int,
        impedance: Int,
        length: Int,
    ): ByteArray {
        val body = ByteArray(length)
        body[0] = (weightHundredths and 0xFF).toByte()
        body[1] = ((weightHundredths shr 8) and 0xFF).toByte()
        body[2] = (fatTenths and 0xFF).toByte()
        body[3] = ((fatTenths shr 8) and 0xFF).toByte()
        body[4] = (2026 and 0xFF).toByte()
        body[5] = ((2026 shr 8) and 0xFF).toByte()
        body[6] = 12
        body[7] = 20
        body[8] = 7
        body[9] = 15
        body[10] = 0
        body[12] = (impedance and 0xFF).toByte()
        body[13] = ((impedance shr 8) and 0xFF).toByte()
        body[24] = (pulse and 0xFF).toByte()
        body[25] = ((pulse shr 8) and 0xFF).toByte()
        if (length >= 40) {
            body[38] = 0
            body[39] = 0
        }
        return body
    }

    private fun hex(bytes: ByteArray): String = HagridCrypto.toHex(bytes)

    private fun unhex(text: String): ByteArray = HagridCrypto.fromHex(text)
}
