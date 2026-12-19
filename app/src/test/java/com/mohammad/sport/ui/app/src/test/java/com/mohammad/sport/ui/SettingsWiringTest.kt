package com.mohammad.sport.ui

import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNode
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import com.mohammad.sport.data.AppSettings
import com.mohammad.sport.data.AppSettingsSerializer
import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.ui.screens.SettingsScreen
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * شاشة الإعدادات: بتوصل من الشل، ومفتاح الأسماء العربية بيتحفظ في SettingsStore
 * مش في حالة الشاشة، والاسم المعروض في البحث بيتبع الإعداد.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
class SettingsWiringTest {

    @get:Rule
    val compose = createComposeRule()

    private fun screen(showArabicNames: Boolean, onChange: (Boolean) -> Unit = {}) {
        compose.setContent {
            SportTheme {
                SettingsScreen(
                    showArabicNames = showArabicNames,
                    onShowArabicNamesChange = onChange,
                    onExportBackup = {},
                    onImportBackup = {},
                    appVersion = "0.1.0"
                )
            }
        }
    }

    @Test
    fun theArabicNamesSwitchReportsTheNewValueAndTheScreenRenders() {
        var reported: Boolean? = null
        screen(showArabicNames = true) { reported = it }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/render-tab-settings.png")
        compose.onNode(isToggleable()).performClick()
        compose.waitForIdle()
        assertEquals("المفتاح لازم يبلّغ القيمة الجديدة false، مش القيمة القديمة", false, reported)
    }

    @Test
    fun theArabicNamesChoiceIsWrittenAndReadBackByTheStoreSerializer() = runBlocking {
        val out = ByteArrayOutputStream()
        AppSettingsSerializer.writeTo(AppSettings(showArabicNames = false), out)
        val read = AppSettingsSerializer.readFrom(ByteArrayInputStream(out.toByteArray()))
        assertFalse("اختيار الأسماء لازم يفضل مقفول بعد إعادة القراءة من الملف", read.showArabicNames)
        assertTrue("الافتراضي عربي", AppSettings().showArabicNames)
    }

    @Test
    fun theDisplayedNameFollowsTheSettingAndFallsBackToArabic() {
        val withEnglish = FoodEntity(
            id = "f001",
            nameAr = "فراخ مشوية",
            nameEn = "grilled chicken",
            kcal100 = 165.0,
            protein100 = 31.0,
            carbs100 = 0.0,
            fat100 = 3.6
        )
        val withoutEnglish = FoodEntity(
            id = "f002",
            nameAr = "كشري",
            kcal100 = 180.0,
            protein100 = 6.0,
            carbs100 = 34.0,
            fat100 = 2.5
        )
        assertEquals("فراخ مشوية", foodDisplayName(withEnglish, showArabicNames = true))
        assertEquals("grilled chicken", foodDisplayName(withEnglish, showArabicNames = false))
        assertEquals("كشري", foodDisplayName(withoutEnglish, showArabicNames = false))
    }
}
