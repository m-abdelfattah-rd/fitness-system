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

    /** علامات إنشاء اتصال شبكة. أي واحدة منهم خارج الملف المسموح = فشل. */
    private val networkMarkers = listOf(
        "HttpURLConnection",
        "openConnection(",
        "OkHttpClient",
        "java.net.Socket",
        "URL(",
        "HttpClient",
    )

    @Test
    fun onlyTheOneTransportOpensConnections() {
        val root = sourceRoot()
        val offenders = root.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filter { file ->
                val text = file.readText()
                networkMarkers.any { marker -> text.contains(marker) }
            }
            .map { it.relativeTo(root).invariantSeparatorsPath }
            .toList()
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
