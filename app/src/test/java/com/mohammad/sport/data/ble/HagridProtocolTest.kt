package com.mohammad.sport.data.ble

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبارات بروتوكول Hagrid على ميزان محاكى.
 *
 * الميزان هنا مش سطر واحد بيكمّل: هو الطرف التاني في المصافحة. بيولّد تحدي،
 * بيتحقق من توكن التطبيق، بيشتق مفتاح الجذر بنفسه، بيفك مفتاح الشغل من
 * الإطارات المشفّرة، وبعدها بيبعت قياس مشفّر. الاختبار بيمشي المسار كله:
 * إطارات ← HMAC ← مفتاح جذر ← AES-CTR ← قياس ← أرقام.
 *
 * الثوابت المتوقعة (توكن، مفتاح جذر، شفرة AES) محسوبة من بروتوكول Hagrid
 * بمشروع مرجعي مستقل، فلو الحساب هنا اتغيّر الاختبار هيسقط.
 */
class HagridProtocolTest {

    private val address = "C8:3F:26:12:34:56"
    private val randA = ByteArray(16) { it.toByte() }
    private val randB = ByteArray(16) { (it + 0x10).toByte() }

    // توكن المصافحة المتوقع للمفتاح CAK وللـrand الثابتين فوق.
    private val expectedTokenToScale = "E2C2C283C9545D4D67BCE6E302AE0C0F274571455D92148746D037FE100DEF58"
    private val expectedTokenFromScale = "7D1C75CA91EF42B547EA1738B98B2EC2C853D53873FE617666E9A06839B7D052"
    private val expectedRootKey = "2EE1AF017C106F5B7464FCD1294B640F"

    // AES-128-CTR، مفتاح = مفتاح الجذر فوق، IV = AABB…8899، نص = 00..0F.
    private val expectedAesCtr = "9D2D7AE09DC971E0EF9896EBE18B9F3B"

    // ------------------------------------------------------------------ CRC

    @Test
    fun crc16MatchesTheStandardCheckValue() {
        // قيمة الاختبار القياسية لـ"123456789" في الترميزين.
        val data = "123456789".toByteArray(Charsets.US_ASCII)
        assertEquals(0x31C3, HagridFrames.crcXmodem(data))
        assertEquals(0x4B37, HagridFrames.crcModbus(data))
    }

    // ------------------------------------------------------------- framing

    @Test
    fun aWritePayloadIsSplitIntoFifteenByteFrames() {
        val payload = ByteArray(HagridPayloads.USER_INFO_BYTES) { it.toByte() }
        val frames = HagridFrames.buildWriteFrames(payload, encrypted = false)

        assertEquals(5, frames.size) // 69 = 15+15+15+15+9
        assertEquals(20, frames[0].size) // 15 حمولة + 3 هيدر + 2 CRC
        assertEquals(HagridFrames.PREFIX_WRITE_PLAIN, frames[0][0].toInt() and 0xFF)
        assertEquals(18, frames[0][1].toInt() and 0xFF) // الطول + 3
        assertEquals(0x40, frames[0][2].toInt() and 0xFF) // 5 إطارات، الترتيب 0
        assertEquals(0x44, frames[4][2].toInt() and 0xFF)
        assertEquals(14, frames[4].size) // 9 حمولة + 5
        assertEquals(HagridFrames.PREFIX_WRITE_ENCRYPTED, HagridFrames.buildWriteFrames(payload, true)[0][0].toInt() and 0xFF)

        // البايتات بتوصل زي ما هي، بترتيبها.
        val joined = frames.fold(ByteArray(0)) { acc, frame ->
            acc + frame.copyOfRange(3, frame.size - 2)
        }
        assertArrayEquals(payload, joined)
    }

    @Test
    fun anEmptyPayloadStillMakesOneFrame() {
        // طلب القياس هو كتابة فاضية، لازم تطلع إطار صحيح مش صفر بايت.
        val frames = HagridFrames.buildWriteFrames(ByteArray(0), encrypted = false)
        assertEquals(1, frames.size)
        assertEquals(5, frames[0].size)
        assertEquals(3, frames[0][1].toInt() and 0xFF)
    }

    @Test
    fun aNotificationFrameRoundTripsThroughTheAccumulator() {
        val payload = ByteArray(40) { (it * 3).toByte() }
        val frames = notificationFrames(payload)
        assertEquals(3, frames.size)

        val accumulator = HagridFrames.Accumulator()
        assertNull(accumulator.feed(frames[0]))
        assertNull(accumulator.feed(frames[1]))
        assertArrayEquals(payload, accumulator.feed(frames[2]))
        assertFalse(accumulator.lastCompletedEncrypted)
    }

    @Test
    fun aFrameWithABadCrcIsRejected() {
        val frames = notificationFrames(ByteArray(20) { it.toByte() })
        val corrupted = frames[0].copyOf()
        corrupted[4] = (corrupted[4].toInt() xor 0xFF).toByte()
        assertNull(HagridFrames.parseNotification(corrupted))
        assertNull(HagridFrames.Accumulator().feed(corrupted))
    }

    @Test
    fun aTruncatedFrameIsRejected() {
        val frames = notificationFrames(ByteArray(30) { it.toByte() })
        assertNull(HagridFrames.parseNotification(frames[0].copyOfRange(0, 6)))
    }

    // ------------------------------------------------------------- handshake

    @Test
    fun theAuthTokenMatchesTheReferenceComputation() {
        assertEquals(
            expectedTokenToScale,
            HagridAuth.bytesToHex(HagridAuth.token(randA, randB, HagridSecrets.CAK, byteArrayOf(0x31, 0x31, 0x32, 0x33))),
        )
        assertEquals(
            expectedTokenFromScale,
            HagridAuth.bytesToHex(HagridAuth.token(randA, randB, HagridSecrets.CAK, byteArrayOf(0x39, 0x38, 0x35, 0x36))),
        )
    }

    @Test
    fun theAuthPayloadIsRandBFollowedByTheToken() {
        val payload = HagridAuth.authTokenPayload(randA, randB, HagridSecrets.CAK)
        assertEquals(48, payload.size)
        assertArrayEquals(randB, payload.copyOfRange(0, 16))
        assertEquals(expectedTokenToScale, HagridAuth.bytesToHex(payload.copyOfRange(16, 48)))
    }

    @Test
    fun theScaleAnswerVerifiesAndAWrongCakDoesNot() {
        val fromScale = HagridAuth.expectedScaleToken(randA, randB, HagridSecrets.CAK)
        assertTrue(HagridAuth.verifyScaleToken(fromScale, randA, randB, HagridSecrets.CAK))

        // بعض النسخ بتضيف بايت حالة بعد التوكن: البداية بس هي اللي تتحقق.
        assertTrue(HagridAuth.verifyScaleToken(fromScale + byteArrayOf(0), randA, randB, HagridSecrets.CAK))

        val wrongCak = ByteArray(16) { 0x11 }
        assertFalse(HagridAuth.verifyScaleToken(fromScale, randA, randB, wrongCak))
        assertFalse(HagridAuth.verifyScaleToken(fromScale.copyOfRange(0, 20), randA, randB, HagridSecrets.CAK))
    }

    @Test
    fun theRootKeyMatchesTheReferenceComputation() {
        val root = HagridAuth.rootKeyForAddress(HagridSecrets.C1, HagridSecrets.C2, address)
        assertEquals(expectedRootKey, HagridAuth.bytesToHex(root))
    }

    @Test
    fun aesCtrMatchesTheReferenceVector() {
        val plain = ByteArray(16) { it.toByte() }
        val key = HagridAuth.hexToBytes(expectedRootKey)
        val iv = HagridAuth.hexToBytes("AABBCCDDEEFF00112233445566778899")
        assertEquals(expectedAesCtr, HagridAuth.bytesToHex(HagridAuth.aesCtr(plain, key, iv)))
    }

    @Test
    fun theScaleRecoversTheWorkKeyFromTheEncryptedFrames() {
        val scale = FakeScale()
        val root = HagridAuth.rootKeyForAddress(HagridSecrets.C1, HagridSecrets.C2, address)
        val workKey = ByteArray(16) { (0x40 + it).toByte() }
        val iv = ByteArray(16) { (0xA0 + it).toByte() }

        val frames = HagridFrames.buildWriteFrames(HagridAuth.encryptWorkKey(workKey, root, iv), encrypted = true)
        val recovered = scale.openWorkKey(frames, root)
        assertNotNull(recovered)
        assertArrayEquals(workKey, recovered)
    }

    // ------------------------------------------------------------ measurement

    @Test
    fun aLiveWeighInDecodesThroughTheWholePath() {
        val scale = FakeScale()
        val workKey = scale.completeHandshake()

        val payload = measurementPayload(
            weightHundredths = 7835, // 78.35 كجم
            fatTenths = 224, // 22.4%
            year = 2026,
            month = 12,
            day = 20,
            hour = 7,
            minute = 15,
            second = 0,
            heartRate = 68,
            lowImpedance = 3500, // 350.0 أوم
            highImpedance = 0,
            length = 38,
        )
        val reading = decodeNotification(payload, workKey, encrypted = true)

        assertNotNull(reading)
        assertEquals(78.35, reading!!.weightKg, 0.0001)
        assertEquals(22.4, reading.bodyFatPercent!!, 0.0001)
        assertEquals(68, reading.heartRateBpm)
        assertEquals(350.0, reading.impedanceOhm!!, 0.0001)
        assertFalse(reading.fromHistory)
        val at = reading.measuredAt!!.atZone(ZoneId.systemDefault())
        assertEquals(2026, at.year)
        assertEquals(12, at.monthValue)
        assertEquals(20, at.dayOfMonth)
        assertEquals(7, at.hour)
        assertEquals(15, at.minute)
    }

    @Test
    fun aWeightOnlyReadingReportsNoBodyFatInsteadOfZero() {
        val payload = measurementPayload(
            weightHundredths = 8120,
            fatTenths = 0, // الميزان بيبعت صفر لما الحساب ما يتمّش
            year = 2026,
            month = 12,
            day = 20,
            hour = 7,
            minute = 16,
            second = 0,
            heartRate = 0,
            lowImpedance = 0,
            highImpedance = 0,
            length = 26,
        )
        val reading = HagridMeasurements.parseRealtime(payload)
        assertNotNull(reading)
        assertEquals(81.2, reading!!.weightKg, 0.0001)
        assertNull(reading.bodyFatPercent)
        assertNull(reading.heartRateBpm)
        assertNull(reading.impedanceOhm)
    }

    @Test
    fun aPoundReadingIsConvertedToKilograms() {
        val payload = measurementPayload(
            weightHundredths = 17000, // 170.00 رطل
            fatTenths = 200,
            year = 2026,
            month = 12,
            day = 20,
            hour = 7,
            minute = 0,
            second = 0,
            heartRate = 60,
            lowImpedance = 0,
            highImpedance = 0,
            length = 26,
        )
        val reading = HagridMeasurements.parseRealtime(payload, weightIsPounds = true)
        assertEquals(77.11, reading!!.weightKg, 0.01)
    }

    @Test
    fun aHistoryRecordNeedsARealTimestamp() {
        val valid = measurementPayload(
            weightHundredths = 7900,
            fatTenths = 231,
            year = 2026,
            month = 12,
            day = 18,
            hour = 6,
            minute = 40,
            second = 0,
            heartRate = 61,
            lowImpedance = 3520,
            highImpedance = 0,
            length = 40,
        )
        val record = HagridMeasurements.parseHistory(valid)
        assertNotNull(record)
        assertTrue(record!!.fromHistory)
        assertEquals(79.0, record.weightKg, 0.0001)
        assertEquals(23.1, record.bodyFatPercent!!, 0.0001)
        // آخر بايتين في الحزمة: علم الشك وعلم الاكتمال (0 = خلص).
        assertTrue(record.historyComplete)

        val broken = valid.copyOf()
        broken[4] = 0
        broken[5] = 0 // سنة 0
        assertNull(HagridMeasurements.parseHistory(broken))
        // نفس الحزمة مش مسموحة كقياس حي، ولا العكس.
        assertNull(HagridMeasurements.parseRealtime(valid))
    }

    @Test
    fun aMeasurementThatIsNotCompleteSaysSo() {
        val payload = measurementPayload(
            weightHundredths = 7850,
            fatTenths = 220,
            year = 2026,
            month = 12,
            day = 19,
            hour = 6,
            minute = 30,
            second = 0,
            heartRate = 64,
            lowImpedance = 3480,
            highImpedance = 0,
            length = 40,
        )
        payload[39] = 1 // علم الاكتمال مش صفر
        val record = HagridMeasurements.parseHistory(payload)
        assertFalse(record!!.historyComplete)
    }

    // --------------------------------------------------------------- payloads

    @Test
    fun theUserInfoPayloadHasTheDocumentedLayout() {
        val payload = HagridPayloads.userInfo(
            huid = "SYNC83F26123456",
            uid = "u:SPORT01",
            male = true,
            ageYears = 23,
            heightCm = 178,
            weightKg = 78.35,
        )
        assertEquals(69, payload.size)
        assertEquals("SYNC83F26123456", String(payload.copyOfRange(0, 15), Charsets.US_ASCII))
        assertEquals("u:SPORT01", String(payload.copyOfRange(30, 39), Charsets.US_ASCII))
        assertEquals(1, payload[62].toInt()) // male = 1 على Scale 3
        assertEquals(23, payload[63].toInt())
        assertEquals(178, (payload[64].toInt() and 0xFF) or ((payload[65].toInt() and 0xFF) shl 8))
        assertEquals(7835, (payload[66].toInt() and 0xFF) or ((payload[67].toInt() and 0xFF) shl 8))

        val female = HagridPayloads.userInfo("H", "u:X", male = false, ageYears = 30, heightCm = 160, weightKg = 60.0)
        assertEquals(0, female[62].toInt())
    }

    @Test
    fun theCurrentTimePayloadIsEightBytesLittleEndian() {
        val now = ZonedDateTime.of(2026, 12, 20, 7, 15, 42, 0, ZoneId.of("Africa/Cairo"))
        val payload = HagridPayloads.currentTime(now)
        assertEquals(8, payload.size)
        assertEquals(2026, (payload[0].toInt() and 0xFF) or ((payload[1].toInt() and 0xFF) shl 8))
        assertEquals(12, payload[2].toInt())
        assertEquals(20, payload[3].toInt())
        assertEquals(7, payload[4].toInt())
        assertEquals(15, payload[5].toInt())
        assertEquals(42, payload[6].toInt())
        assertEquals(7, payload[7].toInt()) // الأحد = 7 حسب ISO
    }

    @Test
    fun theAdvertisedNameSelectsTheHagridHandler() {
        assertTrue(HagridScaleNames.looksLikeHagrid("Hagrid-B29"))
        assertTrue(HagridScaleNames.looksLikeHagrid("HUAWEI Scale 3 Pro-977"))
        assertTrue(HagridScaleNames.looksLikeHagrid("HUAWEI Scale 3-abc"))
        assertFalse(HagridScaleNames.looksLikeHagrid("MI Scale 2"))
        assertFalse(HagridScaleNames.looksLikeHagrid(null))
        assertFalse(HagridScaleNames.looksLikeHagrid(""))
    }

    // ---------------------------------------------------------------- helpers

    /** ميزان محاكى: بيشتق المفاتيح بنفسه ويفك اللي التطبيق بيبعته. */
    private inner class FakeScale {

        fun completeHandshake(): ByteArray {
            // التطبيق بيحسب التوكن من التحدي، والميزان بيتحقق منه.
            val token = HagridAuth.authTokenPayload(randA, randB, HagridSecrets.CAK)
            assertArrayEquals(randB, token.copyOfRange(0, 16))
            assertEquals(expectedTokenToScale, HagridAuth.bytesToHex(token.copyOfRange(16, 48)))

            val root = HagridAuth.rootKeyForAddress(HagridSecrets.C1, HagridSecrets.C2, address)
            val workKey = ByteArray(16) { (0x40 + it).toByte() }
            val iv = ByteArray(16) { (0xA0 + it).toByte() }
            val frames = HagridFrames.buildWriteFrames(HagridAuth.encryptWorkKey(workKey, root, iv), encrypted = true)
            assertArrayEquals(workKey, openWorkKey(frames, root))
            return workKey
        }

        /** الميزان بيستقبل إطارات DC ويفكّها بمفتاح الجذر. */
        fun openWorkKey(frames: List<ByteArray>, root: ByteArray): ByteArray? {
            val blob = frames.fold(ByteArray(0)) { acc, frame ->
                acc + frame.copyOfRange(3, frame.size - 2)
            }
            return HagridAuth.decrypt(blob, root)
        }
    }

    /** يبني حمولة قياس بالتخطيط الموثّق. */
    private fun measurementPayload(
        weightHundredths: Int,
        fatTenths: Int,
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int,
        heartRate: Int,
        lowImpedance: Int,
        highImpedance: Int,
        length: Int,
    ): ByteArray {
        val payload = ByteArray(length)
        payload[0] = (weightHundredths and 0xFF).toByte()
        payload[1] = ((weightHundredths shr 8) and 0xFF).toByte()
        payload[2] = (fatTenths and 0xFF).toByte()
        payload[3] = ((fatTenths shr 8) and 0xFF).toByte()
        payload[4] = (year and 0xFF).toByte()
        payload[5] = ((year shr 8) and 0xFF).toByte()
        payload[6] = month.toByte()
        payload[7] = day.toByte()
        payload[8] = hour.toByte()
        payload[9] = minute.toByte()
        payload[10] = second.toByte()
        payload[12] = (lowImpedance and 0xFF).toByte()
        payload[13] = ((lowImpedance shr 8) and 0xFF).toByte()
        payload[24] = (heartRate and 0xFF).toByte()
        payload[25] = ((heartRate shr 8) and 0xFF).toByte()
        if (length >= 38) {
            payload[26] = (highImpedance and 0xFF).toByte()
            payload[27] = ((highImpedance shr 8) and 0xFF).toByte()
        }
        if (length >= 40) {
            // علم الشك وعلم الاكتمال بعد المقاومة العالية: صفر = القياس خلص.
            payload[38] = 0
            payload[39] = 0
        }
        return payload
    }

    /** يلفّ حمولة في إشعارات زي ما الميزان بيبعتها (CD مشفّرة أو BD ساذجة). */
    private fun notificationFrames(payload: ByteArray, encrypted: Boolean = false): List<ByteArray> {
        val total = maxOf(1, (payload.size + 14) / 15)
        val frames = ArrayList<ByteArray>(total)
        var offset = 0
        for (index in 0 until total) {
            val chunk = minOf(15, payload.size - offset)
            val frame = ByteArray(chunk + 5)
            frame[0] = (if (encrypted) HagridFrames.PREFIX_NOTIFY_ENCRYPTED else HagridFrames.PREFIX_NOTIFY_PLAIN).toByte()
            frame[1] = (chunk + 3).toByte()
            frame[2] = ((((total - 1) and 0x0F) shl 4) or (index and 0x0F)).toByte()
            payload.copyInto(frame, 3, offset, offset + chunk)
            offset += chunk
            val crc = HagridFrames.crcModbus(frame, frame.size - 2)
            frame[frame.size - 2] = (crc and 0xFF).toByte()
            frame[frame.size - 1] = ((crc shr 8) and 0xFF).toByte()
            frames.add(frame)
        }
        return frames
    }

    /** يمشي نفس مسار الاستقبال في التطبيق: إطارات ← فك تشفير ← قراءة. */
    private fun decodeNotification(payload: ByteArray, workKey: ByteArray, encrypted: Boolean): HagridReading? {
        val blob = if (encrypted) {
            val iv = ByteArray(16) { (0x30 + it).toByte() }
            iv + HagridAuth.aesCtr(payload, workKey, iv)
        } else {
            payload
        }
        val frames = notificationFrames(blob, encrypted)
        val accumulator = HagridFrames.Accumulator()
        var joined: ByteArray? = null
        for (frame in frames) {
            joined = accumulator.feed(frame) ?: continue
        }
        val received = joined ?: return null
        assertEquals(encrypted, accumulator.lastCompletedEncrypted)
        val plain = if (encrypted) HagridAuth.decrypt(received, workKey) ?: return null else received
        return HagridMeasurements.parseRealtime(plain)
    }

    @Suppress("unused")
    private fun instant(year: Int, month: Int, day: Int): Instant =
        ZonedDateTime.of(year, month, day, 0, 0, 0, 0, ZoneId.of("Africa/Cairo")).toInstant()
}
