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

    /**
     * البوابة: كل شاشة في القايمة دي لازم تخلص PASS ومعاها صورة على الجهاز.
     * الجولة بترجع صفر بس لما الـ22 كلهم يتصوّروا؛ أي شاشة ناقصة = فشل الاختبار.
     * الشاشات اللي فتحت من «المزيد» بعد #226 مالهاش تاب في الشريط السفلي،
     * فالجولة بتفتح الـhub الأول (more-tab) وبعدها بتضغط مفتاح الشاشة جواه.
     */
    private val expectedScreens = linkedMapOf(
        "onboarding" to "onboarding",
        "weight" to "weight",
        "ble_device_picker" to "ble-device-picker",
        "today" to "today",
        "more_hub" to "more",
        "dashboard" to "dashboard",
        "diary" to "diary",
        "goals" to "goals",
        "assistant" to "assistant",
        "settings" to "settings",
        "backup" to "backup",
        "huawei_import" to "huawei-import",
        "add_food" to "add-food",
        "exercises" to "exercises",
        "exercise_detail" to "exercise-detail",
        "exercise_credits" to "exercise-credits",
        "log_workout" to "log-workout",
        "gym_session" to "gym-session",
        "progress" to "progress",
        "water" to "water",
        "fasting" to "fasting",
        "recipes" to "recipes"
    )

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
            // الكيبورد بيفضل مفتوح بعد الحفظ ويغطي الأزرار اللي تحت، والصورة كانت
            // بتطلع نصها كيبورد. بنقفله (BACK بيقفل الكيبورد الأول) وبنزوّح لصف
            // الأزرار عشان الصورة تورّي شاشة الوزن كاملة — ده إثبات #263.
            instrumentation.uiAutomation.executeShellCommand("input keyevent 4").close()
            settle()
            runCatching { composeRule.onNodeWithTag("open-ble-devices").performScrollTo() }
            composeRule.waitForIdle()
            shot("weight")
        }

        // ---------- 3b. الميزان والساعة (اختيار جهاز البلوتوث) ----------
        screen("ble_device_picker") {
            revealTag("open-ble-devices")
            composeRule.onNodeWithTag("open-ble-devices").performScrollTo()
            composeRule.waitForIdle()
            // الزرار ده رابع زرار في Row مش بيلف، فمركزه بيطلع بره نافذة 900x1700
            // والضغط بالإحداثيات بيروح في الفراغ. بنجرب اللمس الأول (زي المستخدم)،
            // ولو الشاشة ما فتحتش بنستدعي onClick نفسه ونسجّل الخلل في التقرير
            // بدل ما نخبّيه — الشاشة موجودة وموصولة، بس الزرار نفسه مش مستوصَل.
            // الزرار ده رابع زرار في Row مش بيلف: على نافذة 900x1700 مركزه بيطلع
            // على الحرف أو بره، فالضغط في النص بيضيع. بنجرب النص زي المستخدم، وبعده
            // نقط جوّه الجزء الظاهر منه — كله لمس حقيقي، مفيش نداء مباشر للـonClick.
            var touched = false
            for (fraction in listOf(0.5f, 0.8f, 0.2f, 0.65f, 0.35f)) {
                runCatching {
                    composeRule.onNodeWithTag("open-ble-devices")
                        .performTouchInput { click(percentOffset(fraction, 0.5f)) }
                }
                if (awaited("ble-scan-button", 5_000)) { touched = true; break }
            }
            if (!touched) {
                results["ble_device_picker_entry"] = "NOTE - no tap inside the button opened the picker; the button is the fourth in an unwrapped Row in WeightContent and may fall outside the window."
            }
            awaitTag("ble-scan-button", 40_000)
            composeRule.onNodeWithText("الميزان والساعة").assertIsDisplayed()
            // زرار الحفظ مثبّت تحت بره المنطقة اللي بتتزحلق، فلازم يبان من غير أي تمرير.
            composeRule.onNodeWithTag("ble-save-button").assertIsDisplayed()
            shot("ble-device-picker")
            // وزرار البحث جوه المحتوى اللي بيتزحلق: بنزوّح له ونتأكد إنه معروض فعلًا،
            // يعني المستخدم يقدر يوصله (وجود العنصر في الشجرة لوحده مش دليل).
            composeRule.onNodeWithTag("ble-scan-button").performScrollTo()
            composeRule.onNodeWithTag("ble-scan-button").assertIsDisplayed()
            results["ble_device_picker_actions_reachable"] = "YES - save button is pinned at the bottom and visible without scrolling; scan button is reached by scrolling the picker column"
            shot("ble-device-picker-scrolled")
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

        // ---------- 5. «المزيد»: الـhub نفسه ----------
        screen("more_hub") {
            openMore()
            composeRule.onNodeWithTag("dashboard-tab").assertIsDisplayed()
            composeRule.onNodeWithTag("diary-tab").assertExists()
            composeRule.onNodeWithTag("goals-tab").assertExists()
            composeRule.onNodeWithTag("assistant-tab").assertExists()
            composeRule.onNodeWithTag("settings-tab").assertExists()
            shot("more")
        }

        // ---------- 6. اللوحة (من «المزيد») ----------
        screen("dashboard") {
            openMore()
            composeRule.onNodeWithTag("dashboard-tab").performClick()
            awaitTag("dashboard-screen")
            composeRule.onNodeWithTag("dashboard-screen").assertIsDisplayed()
            shot("dashboard")
        }

        // ---------- 7. اليوميات (من «المزيد») ----------
        screen("diary") {
            openMore()
            composeRule.onNodeWithTag("diary-tab").performClick()
            awaitTag("diary-screen")
            composeRule.onNodeWithTag("diary-screen").assertIsDisplayed()
            composeRule.onNodeWithTag("diary-total").assertExists()
            shot("diary")
        }

        // ---------- 8. الأهداف (من «المزيد») ----------
        screen("goals") {
            openMore()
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

        // ---------- 9b. تفاصيل تمرين (الفيديو جوه الشاشة نفسها) ----------
        screen("exercise_detail") {
            composeRule.onNodeWithTag("exercise-list")
                .performScrollToNode(hasTestTag("exercise-barbell-back-squat"))
            composeRule.onNodeWithTag("exercise-barbell-back-squat").performClick()
            awaitTag("exercise-detail", 25_000)
            composeRule.onNodeWithTag("exercise-detail").assertIsDisplayed()
            shot("exercise-detail")
        }

        // ---------- 9c. المصادر والتراخيص (من تفاصيل التمرين) ----------
        screen("exercise_credits") {
            composeRule.onNodeWithTag("exercise-detail")
                .performScrollToNode(hasTestTag("exercise-detail-credits"))
            composeRule.onNodeWithTag("exercise-detail-credits").performClick()
            awaitTag("exercise-credits", 25_000)
            composeRule.onNodeWithTag("exercise-credits").assertIsDisplayed()
            composeRule.onNodeWithTag("credits-wger").assertExists()
            shot("exercise-credits")
            composeRule.onNodeWithTag("exercise-credits-back").performClick()
            awaitTag("exercise-detail", 20_000)
            composeRule.onNodeWithTag("exercise-detail")
                .performScrollToNode(hasText("رجوع للتمارين"))
            composeRule.onNodeWithText("رجوع للتمارين").performClick()
            awaitTag("exercise-list", 20_000)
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

        // ---------- 10b. سجل الجيم بالمجموعات ----------
        screen("gym_session") {
            awaitTag("exercise-list", 25_000)
            composeRule.onNodeWithTag("exercise-gym-button").performScrollTo().performClick()
            awaitTag("gym-start", 25_000)
            composeRule.onNodeWithText("سجل الجيم").assertIsDisplayed()
            composeRule.onNodeWithTag("gym-session-name").assertExists()
            composeRule.onNodeWithTag("gym-start").assertExists()
            shot("gym-session")
            composeRule.onNodeWithText("رجوع للتمارين").performClick()
            awaitTag("exercise-list", 20_000)
        }

        // ---------- 10c. النوم والإنجازات (من «اليوم») ----------
        screen("progress") {
            clickTab("اليوم")
            awaitToday()
            revealTag("open-progress")
            composeRule.onNodeWithTag("open-progress").performClick()
            awaitTag("progress-sleep-hours", 25_000)
            composeRule.onNodeWithTag("progress-selected-date").assertIsDisplayed()
            composeRule.onNodeWithTag("progress-calendar").assertExists()
            shot("progress")
            // كارت 1RM في آخر الشاشة: بنسكرول ليه وب نصوّره، عشان الإيفيدنس يبان فيه الرقم.
            revealTag("progress-one-rm")
            composeRule.onNodeWithTag("progress-one-rm").assertExists()
            shot("progress-one-rm")
            clickTab("اليوم")
            awaitToday()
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

        // ---------- 9. المساعد (من «المزيد») ----------
        screen("assistant") {
            openMore()
            composeRule.onNodeWithTag("assistant-tab").performClick()
            awaitText("مساعدك", 20_000)
            composeRule.onNodeWithText("مساعدك").assertIsDisplayed()
            shot("assistant")
        }

        // ---------- 10. الخيارات (من «المزيد») ----------
        screen("settings") {
            openSettings()
            composeRule.onNodeWithTag("settings-screen").assertIsDisplayed()
            shot("settings")
        }

        // ---------- 15b. سويتش الأسماء العربية: بنقيس إن القائمة نفسها بتتغير ----------
        // مفتاح بيتحفظ في DataStore مش دليل: الدليل إن البحث في «أكل» بيرجع الاسم التاني.
        screen("settings_arabic_names_switch") {
            composeRule.onNodeWithTag("settings-arabic-names-switch").assertIsDisplayed()
            composeRule.onNodeWithTag("settings-arabic-names-switch").assertIsOn()
            composeRule.onNodeWithTag("settings-arabic-names-switch").performClick()
            settle()
            composeRule.onNodeWithTag("settings-arabic-names-switch").assertIsOff()

            // الاسم الإنجليزي المفروض يظهر في البحث لما السويتش مقفول.
            clickTab("أكل")
            awaitTag("food-query")
            composeRule.onNodeWithTag("food-query").performTextInput("طعمية")
            awaitTag("food-candidate-eg:taameya-fried", 20_000)
            composeRule.onNodeWithText("Egyptian fava bean taameya, deep-fried").assertExists()
            composeRule.onNodeWithText("طعمية مصرية مقلية (فول)").assertDoesNotExist()
            shot("add-food-english-names")

            // ونرجّعه تاني ونتأكد إن العربي رجع.
            openSettings()
            composeRule.onNodeWithTag("settings-arabic-names-switch").assertIsOff()
            composeRule.onNodeWithTag("settings-arabic-names-switch").performClick()
            settle()
            composeRule.onNodeWithTag("settings-arabic-names-switch").assertIsOn()

            clickTab("أكل")
            awaitTag("food-query")
            composeRule.onNodeWithTag("food-query").performTextInput("طعمية")
            awaitTag("food-candidate-eg:taameya-fried", 20_000)
            composeRule.onNodeWithText("طعمية مصرية مقلية (فول)").assertExists()
            composeRule.onNodeWithText("Egyptian fava bean taameya, deep-fried").assertDoesNotExist()
            shot("add-food-arabic-names")

            openSettings()
        }

        // ---------- 16. النسخ الاحتياطي (من الإعدادات زي المستخدم) ----------
        screen("backup") {
            composeRule.onNodeWithTag("settings-export").performScrollTo().performClick()
            awaitText("النسخ الاحتياطي")
            composeRule.onNodeWithText("تصدير نسخة").assertIsDisplayed()
            shot("backup")
        }

        // ---------- 16b. صف الاستيراد في الإعدادات ----------
        screen("settings_import_opens_backup") {
            openSettings()
            composeRule.onNodeWithTag("settings-import").performScrollTo().performClick()
            awaitText("النسخ الاحتياطي")
            composeRule.onNodeWithText("استيراد نسخة").assertIsDisplayed()
            shot("settings-import-backup")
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

        val report = writeReport()
        val failed = results.filterValues { it.startsWith("FAIL") }
        val notPassed = expectedScreens.keys.filter { results[it] != "PASS" }
        val missingShots = expectedScreens.values.filter { shotMissing(it) }
        val captured = expectedScreens.count { results[it.key] == "PASS" && !shotMissing(it.value) }
        assertTrue(
            "جولة الشاشات: ${expectedScreens.size} شاشة متوقعة، اتصرّف منهم $captured. " +
                "فشل=${failed.keys} مش PASS=${notPassed} صور ناقصة=${missingShots}\n$report",
            failed.isEmpty() && notPassed.isEmpty() && missingShots.isEmpty()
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

    /** زي awaitTag بس بيرجع false بدل ما يرمي، عشان نجرب طريق تاني من غير ما نفشل الشاشة. */
    private fun awaited(tag: String, timeoutMs: Long): Boolean =
        runCatching { composeRule.waitUntil(timeoutMs) { exists(tag) } }.isSuccess

    /** الكتابة في DataStore مش فورية: بنسيب الـflow يوصّل القيمة قبل ما نأكد الحالة. */
    private fun settle() {
        composeRule.waitForIdle()
        Thread.sleep(700)
        composeRule.waitForIdle()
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

    /**
     * «المزيد» هو المدخل الوحيد للوحة/اليوميات/الأهداف/المساعد/الخيارات بعد #226.
     * الضغط على more-tab من أي شاشة جوه الـhub بيرجّع للـhub نفسه.
     */
    private fun openMore() {
        composeRule.onNodeWithTag("more-tab").performClick()
        awaitTag("dashboard-tab")
    }

    private fun openSettings() {
        openMore()
        composeRule.onNodeWithTag("settings-tab").performClick()
        awaitTag("settings-screen")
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
        // الملف نفسه هو الدليل: صورة مش مكتوبة = الشاشة مش متصوّرة.
        assertTrue("ملف صورة $name.png مش موجود أو فاضي", !shotMissing(name))
    }

    private fun shotMissing(name: String): Boolean {
        val file = File(artifacts(), "$name.png")
        return !file.isFile || file.length() == 0L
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
            appendLine("screens expected: ${expectedScreens.size}")
            appendLine("screens captured: ${expectedScreens.count { results[it.key] == "PASS" && !shotMissing(it.value) }}")
            for ((screenName, shotName) in expectedScreens) {
                if (results[screenName] != "PASS" || shotMissing(shotName)) appendLine("MISSING $screenName ($shotName.png)")
            }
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
