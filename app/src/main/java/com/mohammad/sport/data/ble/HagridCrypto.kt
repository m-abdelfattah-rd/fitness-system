package com.mohammad.sport.data.ble

import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/** اتجاه الرسالة في حساب الإثبات: التطبيق بيبعته، ولا الميزان هو اللي بعته. */
enum class Direction(val tag: ByteArray) {
    APP_TO_SCALE(byteArrayOf(0x31, 0x31, 0x32, 0x33)),
    SCALE_TO_APP(byteArrayOf(0x39, 0x38, 0x35, 0x36)),
}

/**
 * التشفير والإثبات في مصافحة ميزان هواوي.
 *
 * الميزان بيبعت رقم عشوائي، وإحنا بنرد برقم عشوائي تاني ومعاه إثبات محسوب
 * بمفتاح مشترك، والميزان بيرد بإثبات معاكس. بعدها بنبني مفتاح جلسة من ثابتين
 * وعنوان البلوتوث، وبنبعت مفتاح شغل مقفول بيه. اللي بعده كله مقفول بمفتاح الشغل.
 *
 * كله من `javax.crypto` و`java.security`: مفيش مكتبة تانية، ومفيش أي تسجيل
 * لمفتاح أو إثبات في اللوج.
 *
 * خطوات الحساب نفسها من وصف بروتوكول Hagrid في oliexdev/openScale و
 * Peter-Maguire/hacs-huawei-scale (الاتنين GPL-3.0). الكود هنا مكتوب من الوصف،
 * والأرقام الثابتة في [HagridKeys] حقائق بروتوكول مش كود حد.
 */
object HagridCrypto {

    const val BLOCK_BYTES = 16

    /** HMAC-SHA256، وهو الأساس اللي كل الإثباتات مبنية عليه. */
    fun mac(key: ByteArray, message: ByteArray): ByteArray {
        val hmac = Mac.getInstance("HmacSHA256")
        hmac.init(SecretKeySpec(key, "HmacSHA256"))
        return hmac.doFinal(message)
    }

    /**
     * الإثبات = HMAC(HMAC(CAK + اتجاه, randA + randB), randA + randB).
     * الاتجاه بيفرّق إثبات التطبيق عن إثبات الميزان، عشان رد واحد ما ينفعش
     * يتعاد في الاتجاه التاني.
     */
    fun proof(randA: ByteArray, randB: ByteArray, cak: ByteArray, direction: Direction): ByteArray {
        require(randA.size == BLOCK_BYTES) { "randA must be $BLOCK_BYTES bytes" }
        require(randB.size == BLOCK_BYTES) { "randB must be $BLOCK_BYTES bytes" }
        require(cak.size == BLOCK_BYTES) { "CAK must be $BLOCK_BYTES bytes" }
        val both = randA + randB
        return mac(mac(cak + direction.tag, both), both)
    }

    /** اللي بنبعته للميزان: رقمنا العشوائي وبعده الإثبات. 48 بايت = 4 قطع. */
    fun challengeAnswer(randA: ByteArray, randB: ByteArray, cak: ByteArray): ByteArray =
        randB + proof(randA, randB, cak, Direction.APP_TO_SCALE)

    /**
     * التحقق من إثبات الميزان. بعض النسخ بتحط بايت حالة بعد الإثبات، فبنقارن
     * البداية بس، وبمقارنة ما بتقفش عند أول بايت مختلف.
     */
    fun matchesProof(answer: ByteArray, randA: ByteArray, randB: ByteArray, cak: ByteArray): Boolean {
        val expected = proof(randA, randB, cak, Direction.SCALE_TO_APP)
        if (answer.size < expected.size) return false
        var difference = 0
        for (index in expected.indices) {
            difference = difference or (expected[index].toInt() xor answer[index].toInt())
        }
        return difference == 0
    }

    /** عنوان البلوتوث زي ما بيدخل في الحساب: 12 حرف كبير من غير فواصل + "0000". */
    fun addressSalt(address: String): ByteArray {
        val plain = address.replace(":", "").replace("-", "").uppercase()
        require(plain.length == 12 && plain.all { it in "0123456789ABCDEF" }) {
            "Bluetooth address must be 12 hex digits"
        }
        return (plain + "0000").toByteArray(Charsets.US_ASCII)
    }

    /**
     * مفتاح الجلسة من C1 وC2 وملح العنوان: خلط الاثنين، أول 16 بايت من
     * SHA-256، قلب بالملح، وأول 16 بايت من SHA-256 تاني.
     */
    fun sessionKey(c1: ByteArray, c2: ByteArray, salt: ByteArray): ByteArray {
        require(c1.size == c2.size && c1.size == salt.size && c1.isNotEmpty()) {
            "C1, C2 and the address salt must be non-empty and the same length"
        }
        val mixed = ByteArray(c1.size) { index ->
            ((((c1[index].toInt() and 0xFF) shl 4) xor (c2[index].toInt() and 0xFF)) and 0xFF).toByte()
        }
        val first = digest(mixed).copyOfRange(0, BLOCK_BYTES)
        val folded = ByteArray(first.size) { index ->
            ((((first[index].toInt() and 0xFF) shr 6) xor (salt[index].toInt() and 0xFF)) and 0xFF).toByte()
        }
        return digest(folded).copyOfRange(0, BLOCK_BYTES)
    }

    fun sessionKeyFor(c1: ByteArray, c2: ByteArray, bluetoothAddress: String): ByteArray =
        sessionKey(c1, c2, addressSalt(bluetoothAddress))

    /** AES-128-CTR: نفس العملية بتقفل وبتفتح. */
    fun xorStream(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray {
        require(key.size == BLOCK_BYTES) { "AES key must be $BLOCK_BYTES bytes" }
        require(iv.size == BLOCK_BYTES) { "AES IV must be $BLOCK_BYTES bytes" }
        val cipher = Cipher.getInstance("AES/CTR/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
        return cipher.doFinal(data)
    }

    /** قفل حمولة: الـIV قدامها، عشان اللي بيفتح يعرف يبدأ منين. */
    fun seal(plain: ByteArray, key: ByteArray, iv: ByteArray): ByteArray = iv + xorStream(plain, key, iv)

    /** فتح حمولة مقفولة: أول 16 بايت الـIV، والباقي شفرة. */
    fun open(sealed: ByteArray, key: ByteArray): ByteArray? {
        if (sealed.size < BLOCK_BYTES) return null
        val iv = sealed.copyOfRange(0, BLOCK_BYTES)
        val body = sealed.copyOfRange(BLOCK_BYTES, sealed.size)
        return runCatching { xorStream(body, key, iv) }.getOrNull()
    }

    fun digest(data: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(data)

    fun fromHex(text: String): ByteArray {
        val clean = text.trim()
        require(clean.length % 2 == 0) { "hex text must have an even length" }
        return ByteArray(clean.length / 2) { index -> clean.substring(index * 2, index * 2 + 2).toInt(16).toByte() }
    }

    fun toHex(bytes: ByteArray): String = buildString(bytes.size * 2) {
        for (byte in bytes) {
            val value = byte.toInt() and 0xFF
            if (value < 0x10) append('0')
            append(value.toString(16).uppercase())
        }
    }
}

/**
 * الثوابت اللي مصافحة Hagrid مبنية عليها.
 *
 * دي مش بيانات حساب ولا كلمة سر مستخدم: دي أرقام ثابتة في بروتوكول هواوي
 * نفسه، والميزان بيرفض المصافحة من غيرها، ومنشورة في المشروعين المرجعيين.
 * التطبيق لازم يشتغل أوفلاين على تليفون واحد، فمكانها الكود مش الـvault.
 */
object HagridKeys {
    val CAK: ByteArray = HagridCrypto.fromHex("90B96ECA297EF78717E66E491084D3F8")
    val C1: ByteArray = HagridCrypto.fromHex("CA4946D061C9FE534F6044F930EBB69B")
    val C2: ByteArray = HagridCrypto.fromHex("FBCE6E2B4BAF80ED969BA26B4A4B9325")
}
