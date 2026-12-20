package com.mohammad.sport.data.ble

import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * المصافحة والتشفير بتاع ميزان هواوي (Hagrid).
 *
 * المصافحة، بالترتيب اللي الميزان بيمشيه:
 * 1. الميزان بيبعت تحدي `randA` (16 بايت، وبعض النسخ بتضيف بايت حالة بعده).
 * 2. إحنا بنبعت `randB` (16 عشوائي) + توكن HMAC محسوب بالمفتاح CAK.
 * 3. الميزان بيرد بتوكن HMAC تاني بنفس الـrand، ولازم نتحقق منه قبل أي حاجة تانية.
 * 4. بنشتق مفتاح جذر من C1 وC2 وعنوان البلوتوث بتاع الميزان.
 * 5. بنبعت مفتاح شغل عشوائي مشفّر AES-CTR بمفتاح الجذر، وكل اللي بعده مشفّر بمفتاح الشغل.
 *
 * كل الحساب هنا من `javax.crypto` (HMAC وAES) و`java.security` (SHA-256)،
 * من غير أي مكتبة خارجية. الكود مكتوب من وصف البروتوكول، مش منسوخ من مشروع تاني.
 */
object HagridAuth {

    const val KEY_BYTES = 16

    private val SUFFIX_TO_SCALE = byteArrayOf(0x31, 0x31, 0x32, 0x33) // "1123"
    private val SUFFIX_FROM_SCALE = byteArrayOf(0x39, 0x38, 0x35, 0x36) // "9856"

    /** HMAC-SHA256. */
    fun hmacSha256(key: ByteArray, message: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(message)
    }

    /**
     * التوكن = HMAC(HMAC(CAK + suffix, randA + randB), randA + randB).
     * الـsuffix بيفرّق اتجاه الرسالة: "1123" للتطبيق، "9856" للميزان.
     */
    fun token(randA: ByteArray, randB: ByteArray, cak: ByteArray, suffix: ByteArray): ByteArray {
        require(randA.size == KEY_BYTES) { "randA must be $KEY_BYTES bytes" }
        require(randB.size == KEY_BYTES) { "randB must be $KEY_BYTES bytes" }
        require(cak.size == KEY_BYTES) { "CAK must be $KEY_BYTES bytes" }
        val rand = randA + randB
        val inner = hmacSha256(cak + suffix, rand)
        return hmacSha256(inner, rand)
    }

    /** حمولة خاصية AUTH_TOKEN: randB بعدين التوكن. 48 بايت = 4 إطارات. */
    fun authTokenPayload(randA: ByteArray, randB: ByteArray, cak: ByteArray): ByteArray =
        randB + token(randA, randB, cak, SUFFIX_TO_SCALE)

    /** التوكن اللي المفروض الميزان يبعته. */
    fun expectedScaleToken(randA: ByteArray, randB: ByteArray, cak: ByteArray): ByteArray =
        token(randA, randB, cak, SUFFIX_FROM_SCALE)

    /**
     * التحقق من رد الميزان. بعض النسخ بتضيف بايت حالة بعد التوكن، فبنقارن
     * البداية بس، وبمقارنة ثابتة الزمن.
     */
    fun verifyScaleToken(
        response: ByteArray,
        randA: ByteArray,
        randB: ByteArray,
        cak: ByteArray,
    ): Boolean {
        val expected = expectedScaleToken(randA, randB, cak)
        if (response.size < expected.size) return false
        var difference = 0
        for (index in expected.indices) {
            difference = difference or (expected[index].toInt() xor response[index].toInt())
        }
        return difference == 0
    }

    /** C3 = حروف عنوان البلوتوث الكبيرة من غير فواصل + "0000". */
    fun c3FromBluetoothAddress(address: String): ByteArray {
        val compact = address.replace(":", "").replace("-", "").uppercase()
        require(compact.length == 12 && compact.all { it in "0123456789ABCDEF" }) {
            "Bluetooth address must be 12 hex digits"
        }
        return (compact + "0000").toByteArray(Charsets.US_ASCII)
    }

    /**
     * مفتاح الجذر من C1 وC2 وC3:
     * خلط، SHA-256 وأول 16 بايت، قلب بـC3، SHA-256 تاني وأول 16 بايت.
     */
    fun rootKey(c1: ByteArray, c2: ByteArray, c3: ByteArray): ByteArray {
        require(c1.size == c2.size && c1.size == c3.size && c1.isNotEmpty()) {
            "C1, C2 and C3 must be non-empty and the same length"
        }
        val mixed = ByteArray(c1.size)
        for (index in c1.indices) {
            mixed[index] = ((((c1[index].toInt() and 0xFF) shl 4) xor (c2[index].toInt() and 0xFF)) and 0xFF).toByte()
        }
        val keyData = sha256(mixed).copyOfRange(0, KEY_BYTES)
        val folded = ByteArray(keyData.size)
        for (index in keyData.indices) {
            folded[index] = ((((keyData[index].toInt() and 0xFF) shr 6) xor (c3[index].toInt() and 0xFF)) and 0xFF).toByte()
        }
        return sha256(folded).copyOfRange(0, KEY_BYTES)
    }

    fun rootKeyForAddress(c1: ByteArray, c2: ByteArray, bluetoothAddress: String): ByteArray =
        rootKey(c1, c2, c3FromBluetoothAddress(bluetoothAddress))

    /** AES-128-CTR. التشفير وفك التشفير نفس العملية. */
    fun aesCtr(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray {
        require(key.size == KEY_BYTES) { "AES key must be $KEY_BYTES bytes" }
        require(iv.size == KEY_BYTES) { "AES IV must be $KEY_BYTES bytes" }
        val cipher = Cipher.getInstance("AES/CTR/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
        return cipher.doFinal(data)
    }

    /** مفتاح الشغل بيتلف في IV + الشفرة، عشان الميزان يعرف يفكّه. */
    fun encryptWorkKey(workKey: ByteArray, rootKey: ByteArray, iv: ByteArray): ByteArray =
        iv + aesCtr(workKey, rootKey, iv)

    /** فك حمولة مشفّرة: أول 16 بايت IV، والباقي شفرة. */
    fun decrypt(blob: ByteArray, key: ByteArray): ByteArray? {
        if (blob.size < KEY_BYTES) return null
        val iv = blob.copyOfRange(0, KEY_BYTES)
        val body = blob.copyOfRange(KEY_BYTES, blob.size)
        return try {
            aesCtr(body, key, iv)
        } catch (error: Exception) {
            null
        }
    }

    fun sha256(data: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(data)

    fun hexToBytes(text: String): ByteArray {
        val clean = text.trim()
        require(clean.length % 2 == 0) { "hex text must have an even length" }
        return ByteArray(clean.length / 2) { index ->
            clean.substring(index * 2, index * 2 + 2).toInt(16).toByte()
        }
    }

    fun bytesToHex(bytes: ByteArray): String {
        val builder = StringBuilder(bytes.size * 2)
        for (byte in bytes) {
            val value = byte.toInt() and 0xFF
            if (value < 0x10) builder.append('0')
            builder.append(value.toString(16).uppercase())
        }
        return builder.toString()
    }
}

/**
 * المفاتيح الثابتة اللي بروتوكول Hagrid مبني عليها.
 *
 * دي **مش** بيانات حساب ولا كلمة سر مستخدم: دي ثوابت البروتوكول اللي تطبيق
 * Huawei Health نفسه بيستخدمها مع كل ميزان من العيلة دي، ومنشورة في مشروعين
 * مرجعيين (openScale وhacs-huawei-scale). الميزان بيرفض المصافحة من غيرها،
 * ومفيش نسخة "أمان أعلى" منها: أي حد عنده الميزان عنده نفس الثوابت.
 *
 * عشان كده هي مكتوبة هنا كأرقام ثابتة بدل ما تتخزن في الـvault: التطبيق لازم
 * يشتغل أوفلاين على تليفون واحد، ومفيش سيرفر يوزّع المفاتيح. اللي بيتخزن في
 * الـvault هو حساب GitHub بتاع البناء، مش ده.
 */
object HagridSecrets {
    val CAK: ByteArray = HagridAuth.hexToBytes("90B96ECA297EF78717E66E491084D3F8")
    val C1: ByteArray = HagridAuth.hexToBytes("CA4946D061C9FE534F6044F930EBB69B")
    val C2: ByteArray = HagridAuth.hexToBytes("FBCE6E2B4BAF80ED969BA26B4A4B9325")
}
