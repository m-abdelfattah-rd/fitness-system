package com.mohammad.sport

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * الحراسة اللي بتقفل بند #93 رقم 4 نهائيًا: كل رقم التطبيق بيرسمه بأرقام غربية، والأرقام
 * المشريقية مقبولة كإدخال بس. الاختبار بيمسح حرفيًا كل نص في `app/src/main/java` وبيفشل لو
 * لقى رقم مشرقي في نص بيتعرض، إلا الاستثناء المكتوب تحت: سطر بيوري للمستخدم إن الاتنين
 * مقبولين في خانة الإدخال.
 *
 * الطبقة التانية اللي كانت بتفلت: `formatArabicInteger` اتشال من زمان، فمسح الدوال مش
 * كفاية — الأرقام كانت مكتوبة حرفيًا جوه النصوص (تلميحات هدف الماء كانت "من ١٠ إلى ٢٬٠٠٠").
 * المسح ده بيمسك الحرف نفسه، مش الدالة.
 */
class WesternDigitsRenderedTest {

    private fun sourceRoot(): File {
        val candidates = listOf("src/main/java", "app/src/main/java")
        return candidates.map(::File).firstOrNull { it.isDirectory }
            ?: error("مش لاقي مجلد السورس من ${File(".").absolutePath}")
    }

    /**
     * الاستثناء الوحيد، بنصه الكامل: رسالة خانة المدة في تسجيل التمرين بتوري إن الإدخال
     * العربي والأرقام الغربية مقبولين، فوجود الرقم المشرقي فيها هو المعنى نفسه مش عيب.
     */
    private val acceptedInputExample = "اكتب المدة بأرقام، مثال: 45 أو ٤٥"

    private val stringLiteral = Regex("\"((?:[^\"\\\\]|\\\\.)*)\"")

    @Test
    fun noRenderedStringCarriesArabicIndicDigits() {
        val root = sourceRoot()
        val offenders = mutableListOf<String>()
        root.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .sortedBy { it.path }
            .forEach { file ->
                val lines = file.readLines()
                lines.forEachIndexed { index, line ->
                    val trimmed = line.trimStart()
                    // التعليقات مش نصوص بتتعرض؛ أمثلتها فيها أرقام مشرقية بشكل طبيعي.
                    if (trimmed.startsWith("//") || trimmed.startsWith("*") || trimmed.startsWith("/*")) return@forEachIndexed
                    stringLiteral.findAll(line).forEach { match ->
                        val literal = match.groupValues[1]
                        val hasArabicIndic = literal.any { it in '\u0660'..'\u0669' || it in '\u06F0'..'\u06F9' }
                        if (hasArabicIndic && literal != acceptedInputExample) {
                            val where = "${file.relativeTo(root).invariantSeparatorsPath}:${index + 1}"
                            offenders += "$where → $literal"
                        }
                    }
                }
            }
        assertEquals(
            "أرقام مشرقية في نص بيتعرض. الأرقام الغربية بس، والمشرقي إدخال:\n" +
                offenders.joinToString("\n"),
            emptyList<String>(),
            offenders,
        )
    }

    @Test
    fun theGuardSeesTheLiteralsItIsSupposedToSee() {
        // لو المسح نفسه اتعطل (مسار غلط أو regex غلط) الاختبار اللي فوق هينجح وهو مش شايف حاجة.
        val root = sourceRoot()
        val literals = root.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .sumOf { file ->
                file.readLines()
                    .filterNot { it.trimStart().let { t -> t.startsWith("//") || t.startsWith("*") || t.startsWith("/*") } }
                    .sumOf { line -> stringLiteral.findAll(line).count() }
            }
        assertTrue("المسح لقى $literals نص بس، ده قليل على المشروع ده", literals > 1000)
    }
}
