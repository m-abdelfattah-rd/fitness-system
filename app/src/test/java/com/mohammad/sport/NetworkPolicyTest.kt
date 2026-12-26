package com.mohammad.sport

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * الحراسة اللي خلت قرار #125 قابلاً للتنفيذ: التطبيق بيعلن `INTERNET` في المانيفست،
 * فالسؤال مش «هل فيه صلاحية» بل «مين بيستخدمها». الاختبار ده بيفشل أول ما حد يفتح
 * اتصال شبكة من ملف تاني غير النقل الوحيد المسموح.
 */
class NetworkPolicyTest {

    private fun sourceRoot(): File {
        val candidates = listOf("src/main/java", "app/src/main/java")
        return candidates.map(::File).firstOrNull { it.isDirectory }
            ?: error("مش لاقي مجلد السورس من ${File(".").absolutePath}")
    }

    @Test
    fun onlyTheOneTransportOpensConnections() {
        val root = sourceRoot()
        val files = root.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .map { it.relativeTo(root).invariantSeparatorsPath to it.readText() }
            .toList()
        val offenders = NetworkPolicyScan.filesWithConnectionMarkers(files)
        assertEquals(
            "المسموح ملف واحد بس بيفتح اتصال شبكة. اللي ظهر: $offenders",
            listOf("com/mohammad/sport/data/HttpUrlTransport.kt"),
            offenders,
        )
    }

    @Test
    fun theManifestKeepsInternetAndSaysWhy() {
        val manifest = listOf(File("src/main/AndroidManifest.xml"), File("app/src/main/AndroidManifest.xml"))
            .firstOrNull { it.isFile }
            ?: error("مش لاقي المانيفست")
        val text = manifest.readText()
        assertTrue("INTERNET مش معلنة", text.contains("android.permission.INTERNET"))
        assertTrue("مفيش سطر بيقول ليه الصلاحية موجودة", text.contains("#125"))
    }
}

/**
 * قاعدة واحدة للحراسة، بيستخدمها [NetworkPolicyTest] على السورس الحقيقي
 * و[NetworkPolicyPrecisionTest] على ملفات اصطناعية (#245).
 */
internal object NetworkPolicyScan {

    /** علامات بناء اتصال شبكة. أي واحدة منهم خارج الملف المسموح = فشل. */
    val markers = listOf(
        "= URL(",
        "openConnection(",
        "HttpURLConnection",
        "OkHttpClient",
        "java.net.Socket",
        "HttpClient",
    )

    /** مسارات الملفات اللي فيها علامة اتصال، مرتبة. */
    fun filesWithConnectionMarkers(files: List<Pair<String, String>>): List<String> =
        files.filter { (_, text) -> markers.any { marker -> text.contains(marker) } }
            .map { it.first }
            .sorted()
}
