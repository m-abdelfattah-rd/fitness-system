package com.mohammad.sport

import android.content.pm.ApplicationInfo
import android.database.sqlite.SQLiteException
import android.graphics.Bitmap
import android.os.Build
import android.view.inputmethod.InputMethodManager
import android.util.Log
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mohammad.sport.data.APP_DB_SCHEMA_VERSION
import com.mohammad.sport.data.AppDb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import java.io.File
import java.security.MessageDigest

/**
 * إثبات على الجهاز (محاكي CI بنظام أندرويد 34) إن التلات إصلاحات في
 * fix/silent-inputs-and-migration شغالة من برة الكود: تنصيبة جديدة، بيانات ممسوحة،
 * والشاشات الحقيقية — مش تيست وحدة.
 *
 * الترتيب: (a) تنصيبة نضيفة، وبعدها (d) الأونبوردينج الفاضي، وبعدها (b) و(c) شاشة
 * تسجيل التمرين، وبعدها (e) تريجرز الصيام. لازم (d) تسبق (b) و(c) لأن التطبيق
 * مش بيوصل للشاشات غير بعد ما البروفايل يتحفظ.
 *
 * كل خطوة بتتسجل PASS/FAIL لوحدها، والاختبار بيفشل في الآخر لو أي خطوة فشلت،
 * عشان تقرير التشغيل يقول بالظبط إيه اللي عدّى على الجهاز وإيه اللي لأ.
 */
@RunWith(AndroidJUnit4::class)
class FixDeviceProofTest {

    private val witness = FreshInstallWitness()
    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(witness).around(composeRule)

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private val results = LinkedHashMap<String, String>()

    @Test
    fun theThreeFixesHoldOnAFreshInstall() {
        runStep("a_fresh_install_no_app_data") {
            assertFalse(
                "الاختبار ده لازم يشتغل على تنصيبة نضيفة: لقيت قاعدة بيانات قبل أول تشغيل",
                witness.dbExistedAtStart
            )
            assertTrue("مسار الـAPK المتنصّب فاضي", witness.apkPath.isNotEmpty())
            assertEquals("الإصدار المتنصّب مش نسخة التطبيق المتوقعة", "0.1.0", witness.versionName)
            assertTrue(
                "الـAPK المتنصّب مش debug (ساعتها run-as مش هيقدر يطلّع الأدلة)",
                (witness.debuggable)
            )
        }

        runStep("d1_onboarding_opens_on_a_fresh_install") {
            composeRule.waitUntil(20_000) {
                composeRule.onAllNodesWithTag("onboarding-year").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("onboarding-year").assertIsDisplayed()
            composeRule.onNodeWithTag("onboarding-height").assertIsDisplayed()
        }

        runStep("d2_empty_onboarding_form_does_not_advance") {
            composeRule.onNodeWithTag("onboarding-year").performTextClearance()
            composeRule.onNodeWithTag("onboarding-height").performTextClearance()
            composeRule.onNodeWithText("يلا نبدأ").performScrollTo().performClick()
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithTag("onboarding-error").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("onboarding-error").assertIsDisplayed()
            assertTrue(
                "فورم فاضي دخّل التطبيق — لازم يفضل على الأونبوردينج",
                composeRule.onAllNodesWithTag("exercise-tab").fetchSemanticsNodes().isEmpty()
            )
            Thread.sleep(400)
            assertEquals(
                "فورم فاضي حفظ بروفايل (2003/175 من غير ما حد يكتبهم)",
                0,
                profileCount()
            )
            // الصورة لازم تورّي الرسالة والزرار: بنقفل الكيبورد ونزوّح للرسالة قبل التصوير.
            composeRule.activityRule.scenario.onActivity { activity ->
                activity.getSystemService(InputMethodManager::class.java)
                    ?.hideSoftInputFromWindow(activity.window.decorView.windowToken, 0)
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("onboarding-error").performScrollTo()
            capture("17-onboarding-empty-form-refused")
        }

        runStep("d3_typed_values_are_what_gets_saved") {
            composeRule.onNodeWithTag("onboarding-year").performTextReplacement("1999")
            composeRule.onNodeWithTag("onboarding-height").performTextReplacement("180")
            composeRule.onNodeWithText("يلا نبدأ").performScrollTo().performClick()
            composeRule.waitUntil(20_000) {
                composeRule.onAllNodesWithTag("exercise-tab").fetchSemanticsNodes().isNotEmpty()
            }
            val profile = profileRow()
            assertNotNull("مفيش بروفايل اتحفظ بعد ما كتبت الأرقام", profile)
            val saved = profile!!
            assertEquals("سنة الميلاد المحفوظة مش اللي كتبتها", 1999, saved.first)
            assertEquals("الطول المحفوظ مش اللي كتبته", 180.0, saved.second, 0.01)
        }

        runStep("b_arabic_minutes_45_enable_the_save_button") {
            composeRule.onNodeWithTag("exercise-tab").performClick()
            composeRule.waitUntil(20_000) {
                composeRule.onAllNodesWithTag("exercise-log-button").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("exercise-log-button").performClick()
            composeRule.waitUntil(20_000) {
                composeRule.onAllNodesWithTag("log-workout-minutes").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("log-workout-save").assertIsNotEnabled()
            composeRule.onNodeWithTag("log-workout-list")
                .performScrollToNode(hasTestTag("log-workout-exercise-barbell-back-squat"))
            composeRule.onNodeWithTag("log-workout-exercise-barbell-back-squat").performClick()
            composeRule.onNodeWithTag("log-workout-save").assertIsNotEnabled()
            composeRule.onNodeWithTag("log-workout-minutes").performTextInput("٤٥")
            composeRule.onNodeWithTag("log-workout-save").assertIsEnabled()
            composeRule.onNodeWithTag("log-workout-minutes-error").assertDoesNotExist()
            capture("18-log-workout-arabic-minutes-save-enabled")
        }

        runStep("c_unreadable_minutes_say_why_and_keep_the_button_closed") {
            composeRule.onNodeWithTag("log-workout-minutes").performTextReplacement("نص ساعة")
            composeRule.onNodeWithTag("log-workout-minutes-error").assertIsDisplayed()
            composeRule.onNodeWithTag("log-workout-save").assertIsNotEnabled()
            capture("19-log-workout-unreadable-minutes-refused")
        }

        runStep("e_second_active_fasting_session_is_refused_by_the_database") {
            val db = AppDb.get(context)
            val sqlite = db.openHelper.writableDatabase
            assertEquals("قاعدة البيانات مش على إصدار المخطط الحالي", APP_DB_SCHEMA_VERSION, sqlite.version)
            val triggers = mutableListOf<String>()
            sqlite.query(
                "SELECT name FROM sqlite_master WHERE type = 'trigger' AND name LIKE 'fast_session_single_active%'"
            ).use { cursor ->
                while (cursor.moveToNext()) triggers.add(cursor.getString(0))
            }
            assertEquals(
                "التنصيبة الجديدة مفيهاش تريجرز الجلسة النشطة الواحدة: $triggers",
                2,
                triggers.size
            )
            val now = System.currentTimeMillis()
            sqlite.execSQL(
                "INSERT INTO fast_session (protocol_id, started_at, expected_end, ended_at, status, end_reason, local_date) " +
                    "VALUES (NULL, ?, ?, NULL, 'active', NULL, ?)",
                arrayOf(now, now + 16L * 60 * 60 * 1000, "2026-12-20")
            )
            assertEquals("أول جلسة نشطة لازم تتحفظ", 1, activeFastingSessions(sqlite))
            var refusal: SQLiteException? = null
            try {
                sqlite.execSQL(
                    "INSERT INTO fast_session (protocol_id, started_at, expected_end, ended_at, status, end_reason, local_date) " +
                        "VALUES (NULL, ?, ?, NULL, 'active', NULL, ?)",
                    arrayOf(now + 1000, now + 1000 + 16L * 60 * 60 * 1000, "2026-12-20")
                )
            } catch (e: SQLiteException) {
                refusal = e
            }
            assertNotNull("قاعدة البيانات قبلت جلسة صيام نشطة تانية", refusal)
            assertTrue(
                "الرفض مش من تريجر الجلسة النشطة الواحدة: ${refusal!!.message}",
                refusal.message?.contains("Only one fasting session may be active") == true
            )
            assertEquals("الجلسة التانية اتكتبت بالرغم من الرفض", 1, activeFastingSessions(sqlite))
        }

        val report = writeReport()
        assertTrue(
            "إثبات الجهاز فشل في: ${results.filterValues { it.startsWith("FAIL") }.keys}\n$report",
            results.values.none { it.startsWith("FAIL") }
        )
    }

    // ---------- helpers ----------

    private fun runStep(name: String, block: () -> Unit) {
        val started = System.currentTimeMillis()
        try {
            block()
            results[name] = "PASS"
            note("PASS $name (${System.currentTimeMillis() - started} ms)")
        } catch (t: Throwable) {
            results[name] = "FAIL ${t.javaClass.simpleName}: ${t.message}"
            note("FAIL $name -> ${t.javaClass.simpleName}: ${t.message}")
        }
    }

    private fun note(line: String) {
        Log.i(TAG, line)
        println("$TAG $line")
    }

    private fun profileCount(): Int =
        AppDb.get(context).openHelper.readableDatabase
            .query("SELECT COUNT(*) FROM profile").use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else -1
            }

    private fun profileRow(): Pair<Int, Double>? =
        AppDb.get(context).openHelper.readableDatabase
            .query("SELECT birthYear, heightCm FROM profile WHERE id = 1").use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) to cursor.getDouble(1) else null
            }

    private fun activeFastingSessions(db: androidx.sqlite.db.SupportSQLiteDatabase): Int =
        db.query("SELECT COUNT(*) FROM fast_session WHERE status = 'active'").use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else -1
        }

    private fun artifacts(): File = File(context.filesDir, "android-test-artifacts").apply { mkdirs() }

    private fun capture(name: String) {
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
        assertNotNull("الجهاز رجّع صورة فاضية", bitmap)
        File(artifacts(), "$name.png").outputStream().use { stream ->
            assertTrue("كتابة الصورة فشلت", requireNotNull(bitmap).compress(Bitmap.CompressFormat.PNG, 100, stream))
        }
    }

    private fun writeReport(): String {
        val body = buildString {
            appendLine("fix/silent-inputs-and-migration — إثبات على الجهاز")
            appendLine("device: ${witness.device}")
            appendLine("app: ${witness.packageName} versionName=${witness.versionName} versionCode=${witness.versionCode} debuggable=${witness.debuggable}")
            appendLine("installed apk: ${witness.apkPath}")
            appendLine("installed apk sha256: ${witness.apkSha256}")
            appendLine("database file existed before the first app start: ${witness.dbExistedAtStart}")
            appendLine("sdk: ${Build.VERSION.SDK_INT} (${Build.VERSION.RELEASE})")
            appendLine()
            results.forEach { (name, result) -> appendLine("$name: $result") }
        }
        File(artifacts(), "device-proof-report.txt").writeText(body)
        try {
            val proc = Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-v", "threadtime"))
            val raw = proc.inputStream.bufferedReader().readText()
            val mine = raw.lineSequence()
                .filter { it.contains(TAG) || it.contains("com.mohammad.sport") }
                .joinToString("\n")
            File(artifacts(), "device-proof-logcat.txt").writeText(mine)
        } catch (t: Throwable) {
            note("logcat capture failed: ${t.message}")
        }
        return body
    }

}

private const val TAG = "SPORT_DEVICE_PROOF"

/** بصمة الـAPK المتنصّب: رقم البيلد اللي إحنا بنتكلم عنه. */
private fun sha256(file: File): String {
    if (!file.exists()) return "missing:${file.path}"
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { stream ->
        val buffer = ByteArray(1 shl 16)
        while (true) {
            val read = stream.read(buffer)
            if (read <= 0) break
            digest.update(buffer, 0, read)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

/**
 * بيسجّل حالة التطبيق قبل ما أي Activity تتفتح: هل في قاعدة بيانات من تشغيل قديم؟
 * ده اللي بيخلي "تنصيبة جديدة" حقيقة مقاسة مش افتراض.
 */
private class FreshInstallWitness : TestRule {
    var dbExistedAtStart: Boolean = true
        private set
    var apkPath: String = ""
        private set
    var apkSha256: String = ""
        private set
    var versionName: String = ""
        private set
    var versionCode: Long = 0
        private set
    var debuggable: Boolean = false
        private set
    var packageName: String = ""
        private set
    var device: String = ""
        private set

    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val dbFile = context.getDatabasePath("sport.db")
            dbExistedAtStart = dbFile.exists() ||
                File("${dbFile.path}-wal").exists() ||
                File("${dbFile.path}-shm").exists()
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            versionName = info.versionName ?: ""
            versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION") info.versionCode.toLong()
            }
            packageName = context.packageName
            apkPath = context.applicationInfo.sourceDir
            apkSha256 = sha256(File(apkPath))
            debuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            device = "${Build.MANUFACTURER} ${Build.MODEL} / Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
            base.evaluate()
        }
    }
}
