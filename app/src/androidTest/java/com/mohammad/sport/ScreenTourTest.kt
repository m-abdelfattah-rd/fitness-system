package com.mohammad.sport

import android.graphics.Bitmap
import android.os.Build
import android.util.Log
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mohammad.sport.data.AppDb
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.MessageDigest

/**
 * جولة الشاشات: بتزور كل شاشة التطبيق زي المستخدم بالظبط، وبتأكد إن عنصر ثابت
 * ظاهر على الشاشة، وبتصوّرها. لو شاشة مش موصولة أو بتطلع فاضية، الاختبار بيفشل
 * باسمها — أو بيسجلها UNREACHABLE مع السبب لو مفيش طريق ليها في الكود أصلًا.
 *
 * القاعدة: مفيش أي تعديل على كود التطبيق. الملف ده تيست بس.
 *
 * الترتيب مهم: الأونبوردينج الأول (تنصيبة نضيفة)، وبعده لازم يتسجل وزن — لأن
 * شاشات اليوم/اللوحة/اليوميات/الأهداف بتقول "سجّل وزنك الأول" من غيره.
 */
@RunWith(AndroidJUnit4::class)
class ScreenTourTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext

    /** كل شاشة: اسمها، وحالتها، وسببها لو مش ظاهرة. */
    private val results = LinkedHashMap<String, String>()

    @Test
    fun everyScreenIsReachableAndRenders() {
        // شاشة الميزان والساعة بتطلب إذن البلوتوث أول ما تفتح. بنمنحه من التيست
        // عشان الجولة تشوف الشاشة نفسها، مش نافذة إذن النظام.
        grantRuntimePermissions(
            "android.permission.BLUETOOTH_SCAN",
            "android.permission.BLUETOOTH_CONNECT",
            "android.permission.POST_NOTIFICATIONS"
        )

        // ---------- 1. الأونبوردينج ----------
        screen("onboarding") {
            awaitTag("onboarding-year")
            composeRule.onNodeWithTag("onboarding-year").assertIsDisplayed()
            composeRule.onNodeWithTag("onboarding-height").assertIsDisplayed()
            shot("onboarding")
        }

        // ---------- 2. دخول التطبيق (زي المستخدم: يكتب سنة وطول ويبدأ) ----------
        screen("onboarding_completes_into_home") {
            composeRule.onNodeWithTag("onboarding-year").performTextReplacement("1999")
            composeRule.onNodeWithTag("onboarding-height").performTextReplacement("180")
            composeRule.onNodeWithText("يلا نبدأ").performScrollTo().performClick()
            awaitTag("exercise-tab", 30_000)
        }

        // ---------- 3. الجسم والوزن (وبيتحفظ وزن حقيقي عشان باقي الشاشات تفتح) ----------
        screen("weight") {
            clickTab("الجسم")
            awaitText("الجسم والوزن")
            composeRule.onNodeWithText("الجسم والوزن").assertIsDisplayed()
            // أول حقل نص في الشاشة هو الوزن (الوزن، الدهون، العضلات، المياه، العظم، BMR).
            composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("80")
            composeRule.onNodeWithText("تأكيد وحفظ").performScrollTo().performClick()
            composeRule.waitUntil(20_000) { weightRows() > 0 }
            shot("weight")
        }

        // ---------- 3b. الميزان والساعة (اختيار جهاز البلوتوث) ----------
        screen("ble_device_picker") {
            revealTag("open-ble-devices")
            composeRule.onNodeWithTag("open-ble-devices").performScrollTo().performClick()
            awaitTag("ble-scan-button", 25_000)
            // العنوان فوق خالص، فده اللي بنأكد إنه معروض.
            composeRule.onNodeWithText("الميزان والساعة").assertIsDisplayed()
            composeRule.onNodeWithTag("ble-scan-button").assertExists()
            composeRule.onNodeWithTag("ble-save-button").assertExists()
            shot("ble-device-picker")
            // الشاشة عمود مش بيتزحلق: بنقيس هل الزراير جوّه الشاشة ولا تحت الطيّة.
            val actionsVisible = runCatching {
                composeRule.onNodeWithTag("ble-scan-button").assertIsDisplayed()
            }.isSuccess
            results["ble_device_picker_actions_visible"] = if (actionsVisible) {
                "YES"
            } else {
                "NO - the two actions exist in the tree but sit below the fold on a non-scrolling column (411x778dp)"
            }
            if (!actionsVisible) {
                note("LAYOUT ble_device_picker: ble-scan-button exists but is not displayed")
                File(artifacts(), "ble-device-picker-layout.txt").writeText(
                    "ble-scan-button and ble-save-button exist in the semantics tree but are not displayed on a " +
                        "411x778dp screen: the picker is a plain Column with no scroll, so its actions are below the fold."
                )
            }
            // مفيش زرار رجوع في الشاشة نفسها: بنخرج من الشريط السفلي زي أي تاب.
            clickTab("الجسم")
            awaitText("الجسم والوزن", 20_000)
        }

        // ---------- 4. اليوم ----------
        screen("today") {
            clickTab("اليوم")
            // عنوان "اليوم" جوه المحتوى + تسمية التاب في الشريط = 2 عناصر بنفس النص.
            awaitToday()
            shot("today")
        }

        // ---------- 5. اللوحة ----------
        screen("dashboard") {
            composeRule.onNodeWithTag("dashboard-tab").performClick()
            awaitTag("dashboard-screen")
            composeRule.onNodeWithTag("dashboard-screen").assertIsDisplayed()
            shot("dashboard")
        }

        // ---------- 6. اليوميات ----------
        screen("diary") {
            composeRule.onNodeWithTag("diary-tab").performClick()
            awaitTag("diary-screen")
            composeRule.onNodeWithTag("diary-screen").assertIsDisplayed()
            composeRule.onNodeWithTag("diary-total").assertExists()
            shot("diary")
        }

        // ---------- 7. الأهداف ----------
        screen("goals") {
            composeRule.onNodeWithTag("goals-tab").performClick()
            awaitTag("goals-screen")
            composeRule.onNodeWithTag("goals-screen").assertIsDisplayed()
            shot("goals")
        }

        // ---------- 8. إضافة أكل ----------
        screen("add_food") {
            clickTab("أكل")
            awaitTag("food-query")
            composeRule.onNodeWithTag("food-query").assertIsDisplayed()
            shot("add-food")
        }

        // ---------- 9. مكتبة التمارين ----------
        screen("exercises") {
            composeRule.onNodeWithTag("exercise-tab").performClick()
            awaitTag("exercise-list", 30_000)
            composeRule.onNodeWithTag("exercise-list").assertIsDisplayed()
            shot("exercises")
        }

        // ---------- 10. تسجيل تمرين ----------
        screen("log_workout") {
            composeRule.onNodeWithTag("exercise-log-button").performScrollTo().performClick()
            awaitTag("log-workout-minutes")
            composeRule.onNodeWithTag("log-workout-minutes").assertIsDisplayed()
            composeRule.onNodeWithTag("log-workout-list").assertExists()
            shot("log-workout")
            composeRule.onNodeWithTag("log-workout-back").performClick()
            awaitTag("exercise-list", 20_000)
        }

        // ---------- 11. الماء ----------
        screen("water") {
            clickTab("اليوم")
            awaitToday()
            revealTag("open-water")
            composeRule.onNodeWithTag("open-water").performClick()
            awaitTag("water-add-250")
            composeRule.onNodeWithTag("water-add-250").assertIsDisplayed()
            shot("water")
            composeRule.onNodeWithText("رجوع لليوم").performClick()
            awaitToday()
        }

        // ---------- 12. الصيام ----------
        screen("fasting") {
            revealTag("open-fasting")
            composeRule.onNodeWithTag("open-fasting").performClick()
            awaitTag("fast-start")
            composeRule.onNodeWithTag("fast-start").assertIsDisplayed()
            shot("fasting")
            composeRule.onNodeWithText("رجوع لليوم").performClick()
            awaitToday()
        }

        // ---------- 13. وصفاتي ----------
        screen("recipes") {
            revealTag("open-recipes")
            composeRule.onNodeWithTag("open-recipes").performClick()
            awaitTag("recipe-name", 30_000)
            composeRule.onNodeWithTag("recipe-name").assertIsDisplayed()
            shot("recipes")
            composeRule.onNodeWithText("رجوع لليوم").performClick()
            awaitToday()
        }

        // ---------- 14. المساعد ----------
        screen("assistant") {
            composeRule.onNodeWithTag("assistant-tab").performClick()
            awaitText("مساعدك", 20_000)
            composeRule.onNodeWithText("مساعدك").assertIsDisplayed()
            shot("assistant")
        }

        // ---------- 15. الإعدادات ----------
        screen("settings") {
            composeRule.onNodeWithTag("settings-tab").performClick()
            awaitTag("settings-screen")
            composeRule.onNodeWithTag("settings-screen").assertIsDisplayed()
            shot("settings")
        }

        // ---------- 16. النسخ الاحتياطي (من الإعدادات زي المستخدم) ----------
        screen("backup") {
            composeRule.onNodeWithTag("settings-export").performScrollTo().performClick()
            awaitText("النسخ الاحتياطي")
            composeRule.onNodeWithText("تصدير نسخة").assertIsDisplayed()
            shot("backup")
        }

        // ---------- 17. استيراد Huawei Health (من النسخ الاحتياطي) ----------
        screen("huawei_import") {
            // شاشة النسخ الاحتياطي عمود مش قابل للتمرير، فمفيش performScrollTo هنا.
            composeRule.onNodeWithText("استيراد \u2066Huawei Health\u2069").performClick()
            awaitText("استيراد Huawei Health يدويًا")
            composeRule.onNodeWithText("استيراد Huawei Health يدويًا").assertIsDisplayed()
            shot("huawei-import")
            composeRule.onNodeWithText("رجوع").performClick()
            awaitText("النسخ الاحتياطي", 20_000)
        }

        // ---------- 18. جلسة الجيم: الشاشة موجودة في الكود بس مفيش طريق ليها ----------
        // ActiveWorkoutScreen.kt فيه composable كامل، ومفيش أي فرع في AppHome بيروح له.
        // الاختبار ده بيثبت الغياب (مش بيفترضه): لو حد وصّلها بكرة، الشرط ده بيفشل
        // والاختبار بيقول إنها بقت موصولة.
        unreachable("gym_session", "active-workout-screen") {
            "الشاشة موجودة في ui/screens/ActiveWorkoutScreen.kt (composable + testTag active-workout-screen) " +
                "بس AppHome في ui/Screens.kt مفيهوش أي مسار ليها، ومفيش زرار في أي شاشة بيفتحها: " +
                "مش ظاهرة على أي تاب من التسعة."
        }

        val report = writeReport()
        val failed = results.filterValues { it.startsWith("FAIL") }
        assertTrue(
            "جولة الشاشات فشلت في: ${failed.keys}\n$report",
            failed.isEmpty()
        )
    }

    // ---------- helpers ----------

    private fun screen(name: String, block: () -> Unit) {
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

    private fun unreachable(name: String, tag: String, reason: () -> String) {
        try {
            // مش بنفترض الغياب: بنلف على كل التابات التسعة وندوّر على الـtag في كل واحدة.
            val seenOn = mutableListOf<String>()
            sweepTabs { tabLabel ->
                if (composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()) seenOn.add(tabLabel)
            }
            assertTrue(
                "الشاشة '$name' بقت موصولة (لقي $tag في: $seenOn) — حدّث الجولة بدل ما تسجلها غير موصولة",
                seenOn.isEmpty()
            )
            results[name] = "UNREACHABLE ${reason()}"
            File(artifacts(), "$name-unreachable.txt").writeText(reason())
            note("UNREACHABLE $name")
        } catch (t: Throwable) {
            results[name] = "FAIL ${t.javaClass.simpleName}: ${t.message}"
            note("FAIL $name -> ${t.javaClass.simpleName}: ${t.message}")
        }
    }

    /** بيلف على التابات التسعة كلها وبيشغّل الفحص في كل واحدة. */
    private fun sweepTabs(check: (String) -> Unit) {
        for ((label, tag) in TABS) {
            if (tag != null) composeRule.onNodeWithTag(tag).performClick() else clickTab(label)
            composeRule.waitForIdle()
            Thread.sleep(150)
            check(label)
        }
    }

    private fun grantRuntimePermissions(vararg permissions: String) {
        val pkg = context.packageName
        for (permission in permissions) {
            runCatching { instrumentation.uiAutomation.grantRuntimePermission(pkg, permission) }
                .onFailure { note("grant $permission failed: ${it.message}") }
        }
    }

    private fun note(line: String) {
        Log.i(TAG, line)
        println("$TAG $line")
    }

    private fun exists(tag: String): Boolean =
        composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun awaitTag(tag: String, timeoutMs: Long = 25_000) {
        composeRule.waitUntil(timeoutMs) { exists(tag) }
    }

    /** اليوم اتعرض فعلًا: العنوان جوه المحتوى + تسمية التاب. */
    private fun awaitToday(timeoutMs: Long = 20_000) {
        composeRule.waitUntil(timeoutMs) {
            composeRule.onAllNodesWithText("اليوم").fetchSemanticsNodes().size >= 2
        }
    }

    private fun awaitText(text: String, timeoutMs: Long = 25_000) {
        composeRule.waitUntil(timeoutMs) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** تاب الشريط السفلي بالنص (اليوم/أكل/الجسم مالهمش testTag). */
    private fun clickTab(label: String) {
        composeRule.onNode(hasText(label) and hasClickAction()).performClick()
        composeRule.waitForIdle()
    }

    /** بيلفّ لتحت لحد ما العنصر يتكوّن (Today LazyColumn) وبعدها يزوّح له. */
    private fun revealTag(tag: String) {
        repeat(6) {
            if (exists(tag)) {
                runCatching { composeRule.onNodeWithTag(tag).performScrollTo() }
                composeRule.waitForIdle()
                return
            }
            composeRule.onRoot().performTouchInput { swipeUp() }
            composeRule.waitForIdle()
        }
        if (exists(tag)) runCatching { composeRule.onNodeWithTag(tag).performScrollTo() }
        composeRule.waitForIdle()
    }

    private fun weightRows(): Int =
        AppDb.get(context).openHelper.readableDatabase
            .query("SELECT COUNT(*) FROM weight_entry").use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }

    private fun artifacts(): File = File(context.filesDir, "android-test-artifacts").apply { mkdirs() }

    private fun shot(name: String) {
        composeRule.waitForIdle()
        Thread.sleep(500)
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
        assertNotNull("الجهاز رجّع صورة فاضية لـ$name", bitmap)
        File(artifacts(), "$name.png").outputStream().use { stream ->
            assertTrue("كتابة صورة $name فشلت", requireNotNull(bitmap).compress(Bitmap.CompressFormat.PNG, 100, stream))
        }
    }

    private fun writeReport(): String {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        val apk = File(context.applicationInfo.sourceDir)
        val body = buildString {
            appendLine("جولة الشاشات — إثبات على جهاز أندرويد حقيقي (محاكي CI)")
            appendLine("device: ${Build.MANUFACTURER} ${Build.MODEL} / Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("app: ${context.packageName} versionName=${info.versionName} versionCode=${info.longVersionCode}")
            appendLine("installed apk: ${apk.path}")
            appendLine("installed apk sha256: ${sha256(apk)}")
            appendLine("installed apk bytes: ${apk.length()}")
            appendLine()
            results.forEach { (name, result) -> appendLine("$name: $result") }
            appendLine()
            appendLine("PASS: ${results.values.count { it == "PASS" }}")
            appendLine("UNREACHABLE: ${results.values.count { it.startsWith("UNREACHABLE") }}")
            appendLine("FAIL: ${results.values.count { it.startsWith("FAIL") }}")
        }
        File(artifacts(), "screen-tour-report.txt").writeText(body)
        note("REPORT\n$body")
        return body
    }
}

private const val TAG = "SPORT_SCREEN_TOUR"

/** التابات التسعة زي ما هي في AppNavBar: (التسمية، الـtestTag أو null). */
private val TABS = listOf(
    "اليوم" to null,
    "لوحة" to "dashboard-tab",
    "يوميات" to "diary-tab",
    "أهداف" to "goals-tab",
    "أكل" to null,
    "الجسم" to null,
    "تمارين" to "exercise-tab",
    "مساعد" to "assistant-tab",
    "خيارات" to "settings-tab"
)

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
