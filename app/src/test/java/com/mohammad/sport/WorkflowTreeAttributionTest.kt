package com.mohammad.sport

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * #285: `android` بيختبر نتيجة الدمج (refs/pull/<n>/merge) لأن actions/checkout بتختارها افتراضياً
 * على pull_request. اللي كان ناقص إن الرن يقول أي شجرة اتجرّبت، عشان فشل الدمج ما يتلبسش على رأس الـPR.
 * الاختبار ده بيفشل لو حد شال خطوة التسمية أو نسّى يذكر مرجع الدمج.
 */
class WorkflowTreeAttributionTest {

    private fun workflow(): File =
        listOf(File("../.github/workflows/android.yml"), File(".github/workflows/android.yml"))
            .firstOrNull { it.isFile }
            ?: error("مش لاقي android.yml من ${File(".").absolutePath}")

    @Test
    fun androidSaysWhichTreeItTested() {
        val text = workflow().readText()
        assertTrue(
            "android.yml لازم يبقى فيه خطوة «Say which tree is under test» تكتب الشجرة في ملخص الرن",
            text.contains("Say which tree is under test"),
        )
        assertTrue(
            "خطوة التسمية لازم تذكر مرجع الدمج refs/pull/ صريح",
            text.contains("refs/pull/"),
        )
    }
}
