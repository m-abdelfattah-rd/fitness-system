package com.mohammad.sport

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.mohammad.sport.data.OfflineExerciseCatalog
import com.mohammad.sport.ui.ExerciseLibraryContent
import com.mohammad.sport.ui.SportTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
class ExerciseCatalogTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test fun allTwentyEightPackagedResourcesMatchTheirSourceHashesAndCredits() {
        val gallery = OfflineExerciseCatalog.load(context)
        assertEquals("1.0.0", gallery.version)
        assertEquals(28, gallery.exercises.size)
        assertEquals(7_387_016, gallery.exercises.sumOf { it.asset.video.bytes })
        assertEquals(mapOf("CC-BY-SA-4.0" to 21, "CC0-1.0" to 7),
            gallery.exercises.groupingBy { it.asset.credit.licenseId }.eachCount())
        gallery.exercises.forEach { exercise ->
            val mp4 = context.resources.openRawResource(exercise.resourceId).use { it.readBytes() }
            val digest = MessageDigest.getInstance("SHA-256").digest(mp4)
                .joinToString("") { (it.toInt() and 255).toString(16).padStart(2, '0') }
            val manifest = exercise.asset.video
            val credit = exercise.asset.credit
            assertEquals(manifest.path, manifest.bytes, mp4.size)
            assertEquals(manifest.path, manifest.sha256, digest)
            assertFalse(manifest.audio)
            assertTrue(credit.licenseUrl.startsWith("https://creativecommons.org/"))
            if (credit.licenseId == "CC-BY-SA-4.0") {
                assertEquals("wger", credit.publisher)
                assertTrue(credit.sourceUrl?.startsWith("https://wger.de/") == true)
                assertTrue(credit.metadataUrl?.startsWith("https://wger.de/api/") == true)
                assertFalse(credit.changesAr.isNullOrBlank())
            }
        }
    }

    @Test fun listAndAttributionScreensShowBothVideoLicensesAndFoodTerms() {
        val gallery = OfflineExerciseCatalog.load(context)
        compose.setContent { SportTheme { ExerciseLibraryContent(gallery) } }
        compose.onNodeWithTag("exercise-list").assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/11-exercise-list.png")
        compose.onNodeWithTag("exercise-credits-button").performClick()
        compose.onNodeWithTag("credits-wger").assertIsDisplayed()
        compose.onNodeWithTag("credits-cc0").assertIsDisplayed()
        compose.onNodeWithText("مصادر قاعدة الأكل").assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/12-exercise-attribution.png")
        compose.onNodeWithTag("exercise-credits").performScrollToNode(hasTestTag("exercise-credit-barbell-back-squat"))
        compose.onNode(hasText("Goulart | wger") and hasAnyAncestor(hasTestTag("exercise-credit-barbell-back-squat")))
            .assertExists()
        // بنصور كارت الفيديو نفسه، مش الجذر — الجذر كان بيطلع نفس صورة 12 بالحرف.
        compose.onNode(hasTestTag("exercise-credit-barbell-back-squat"))
            .captureRoboImage("build/outputs/roborazzi/13-exercise-clip-credit.png")
    }
}
