package com.mohammad.sport

import android.content.ContentValues
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mohammad.sport.domain.WeightReportValues
import com.mohammad.sport.domain.parseWeightReportText
import com.mohammad.sport.ui.SportTheme
import com.mohammad.sport.ui.WeightContent
import com.mohammad.sport.ui.WeightState
import com.mohammad.sport.ui.recognizeReportText
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Acceptance على المحاكي بصورة التقرير الحقيقية. الـworkflow بيحط الصورة مؤقتًا
 * في /data/local/tmp من secrets، والتيست بينقلها للمعرض (MediaStore) ويقراها
 * بنفس مسار Uri اللي زرار «صورة تقرير هواوي» بيستلمه من منتقي المعرض، وبعدين
 * يمسح نسخة المعرض. الصورة نفسها عمرها ما بتتكتب في artifacts؛ اللي بيطلع
 * جدول مقارنة وسكرين شوت للفورم بعد التعبئة بس.
 */
@RunWith(AndroidJUnit4::class)
class HuaweiReportOcrDeviceTest {

    @get:Rule
    val compose = createComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext

    @Test
    fun realHuaweiReportOcrMatchesReferenceAndPrefillsForm() {
        val source = File(REPORT_DEVICE_PATH)
        assertTrue("report image was not pushed to emulator", source.isFile && source.length() > 0)

        var galleryUri: Uri? = null
        try {
            galleryUri = insertIntoGallery(source)
            val text = runBlocking { recognizeReportText(context, galleryUri) }
            val values = parseWeightReportText(text)
            val table = comparisonTable(values)
            writeEvidence(table)
            table.lines().forEach { Log.i(TAG, it) }

            compose.setContent {
                SportTheme {
                    WeightContent(
                        state = WeightState(
                            weight = values.weightKg?.toString().orEmpty(),
                            fat = values.bodyFatPct?.toString().orEmpty(),
                            muscle = values.musclePct?.toString().orEmpty(),
                            water = values.waterPct?.toString().orEmpty(),
                            bone = values.boneKg?.toString().orEmpty(),
                            bmr = values.bmrKcal?.toString().orEmpty(),
                            note = "الأرقام اتقرت من الصورة واتملت تحت. راجعها وعدّل أي رقم قبل التأكيد والحفظ.",
                        ),
                        onWeight = {}, onFat = {}, onMuscle = {}, onWater = {},
                        onBone = {}, onBmr = {}, onPickImage = {}, onSave = {},
                    )
                }
            }
            compose.onNodeWithTag("weight-kg").assertExists()
            compose.waitForIdle()
            Thread.sleep(500)
            screenshotForm()

            val mismatches = rows(values).filter { !it.matches }
            if (mismatches.isNotEmpty()) {
                fail("OCR values differ from reference:\n$table")
            }
            compose.onNodeWithTag("weight-kg").assertTextContains("141.4", substring = true)
            compose.onNodeWithTag("weight-fat").assertTextContains("45.1", substring = true)
            compose.onNodeWithTag("weight-water").assertTextContains("40.0", substring = true)
            compose.onNodeWithTag("weight-bone").assertTextContains("4.09", substring = true)
            compose.onNodeWithTag("weight-bmr").assertTextContains("2047", substring = true)
        } finally {
            galleryUri?.let { runCatching { context.contentResolver.delete(it, null, null) } }
            runCatching { source.delete() }
        }
    }

    private fun insertIntoGallery(source: File): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "huawei-report-acceptance.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FitnessAcceptance")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("could not insert report image into gallery")
        try {
            resolver.openOutputStream(uri)?.use { out ->
                source.inputStream().use { it.copyTo(out) }
            } ?: error("could not write report image into gallery")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                resolver.update(
                    uri,
                    ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) },
                    null,
                    null,
                )
            }
            return uri
        } catch (t: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            throw t
        }
    }

    private data class Row(val field: String, val actual: String, val expected: String) {
        val matches get() = actual == expected
    }

    private fun rows(v: WeightReportValues): List<Row> = listOf(
        Row("الوزن kg", fmt(v.weightKg), "141.4"),
        Row("BMI", fmt(v.bmi), "46.1"),
        Row("دهون %", fmt(v.bodyFatPct), "45.1"),
        Row("دهون kg", fmt(v.bodyFatKg), "63.8"),
        Row("عضل هيكلي kg", fmt(v.skeletalMuscleKg), "41.6"),
        Row("دهون حشوية", fmt(v.visceralFat), "30.0"),
        Row("طرفي هيكلي kg/m²", fmt(v.limbSkeletalKgM2), "11.6"),
        Row("BMR kcal", v.bmrKcal?.toString() ?: "—", "2047"),
        Row("ماء %", fmt(v.waterPct), "40.0"),
        Row("معدن عظم kg", fmt(v.boneKg), "4.09"),
        Row("بروتين %", fmt(v.proteinPct), "12.0"),
        Row("كتلة خالية من الدهن kg", fmt(v.fatFreeMassKg), "77.6"),
        Row("نبض bpm", v.heartRateBpm?.toString() ?: "—", "98"),
    )

    private fun fmt(value: Double?): String =
        value?.let { if (it == it.toLong().toDouble()) "%.1f".format(it) else it.toString() } ?: "—"

    private fun comparisonTable(values: WeightReportValues): String = buildString {
        appendLine("الحقل | اللي التطبيق طلّعه | المرجع | مطابق/مختلف")
        rows(values).forEach { row ->
            appendLine("${row.field} | ${row.actual} | ${row.expected} | ${if (row.matches) "مطابق" else "مختلف"}")
        }
    }.trimEnd()

    private fun artifacts(): File = File(context.filesDir, "android-test-artifacts").apply { mkdirs() }

    private fun writeEvidence(table: String) {
        File(artifacts(), "huawei-report-ocr-comparison.txt").writeText(table + "\n")
    }

    private fun screenshotForm() {
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
            ?: error("emulator returned no form screenshot")
        File(artifacts(), "huawei-report-ocr-form.png").outputStream().use { out ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
    }

    private companion object {
        const val TAG = "HUAWEI_OCR_TABLE"
        const val REPORT_DEVICE_PATH = "/data/local/tmp/huawei-report.jpg"
    }
}
