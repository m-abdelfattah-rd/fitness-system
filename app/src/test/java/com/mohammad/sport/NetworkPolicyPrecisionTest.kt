package com.mohammad.sport

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * #245: الحراسة تفشل على بناء اتصال، مش على أي نص فيه رابط. القاعدة نفسها
 * ([NetworkPolicyScan]) اللي [NetworkPolicyTest] بيستخدمها على السورس الحقيقي.
 */
class NetworkPolicyPrecisionTest {

    @Test
    fun everyMarkerIsAConnectionConstruct() {
        assertFalse(
            "علامة \"URL(\" خام بتفشل أي نص فيه رابط من غير أي اتصال: ${NetworkPolicyScan.markers}",
            NetworkPolicyScan.markers.contains("URL(")
        )
        assertTrue(
            "لازم تفضل فيه علامة بتلقط النداء العادي: ${NetworkPolicyScan.markers}",
            NetworkPolicyScan.markers.any { it == "openConnection(" }
        )
    }

    @Test
    fun aUrlInsideAStringIsNotAConnection() {
        val files = listOf(
            "com/mohammad/sport/Docs.kt" to """
                package com.mohammad.sport

                object Docs {
                    const val DOCS = "https://example.com/URL("
                    const val NOTE = "افتح الرابط من الإعدادات"
                }
            """.trimIndent()
        )
        assertEquals(
            "ملف فيه رابط جوه نص مش المفروض يفشل الحراسة",
            emptyList<String>(),
            NetworkPolicyScan.filesWithConnectionMarkers(files)
        )
    }

    @Test
    fun aRealConnectionCallFailsAndNamesTheFile() {
        val files = listOf(
            "com/mohammad/sport/Quiet.kt" to "package com.mohammad.sport\nobject Quiet { val x = 1 }",
            "com/mohammad/sport/Leaky.kt" to """
                package com.mohammad.sport

                import java.net.URL

                object Leaky {
                    fun go() = URL("https://example.com").openConnection()
                }
            """.trimIndent()
        )
        assertEquals(
            "الفحص لازم يسمّي الملف اللي بيفتح الاتصال",
            listOf("com/mohammad/sport/Leaky.kt"),
            NetworkPolicyScan.filesWithConnectionMarkers(files)
        )
    }
}
