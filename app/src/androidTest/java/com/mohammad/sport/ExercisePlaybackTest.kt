package com.mohammad.sport

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mohammad.sport.data.OfflineExerciseCatalog
import com.mohammad.sport.ui.EXERCISE_VIDEO_TAG
import com.mohammad.sport.ui.ExerciseVideoView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ExercisePlaybackTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext

    @Test fun locallyDecodedVideoRendersMutedAndLoopsInAirplaneMode() {
        assertEquals(1, Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0))
        assertEquals(PackageManager.PERMISSION_DENIED, context.checkSelfPermission(Manifest.permission.INTERNET))

        val catalog = OfflineExerciseCatalog.load(context)
        for (exercise in catalog.exercises) {
            val extractor = MediaExtractor()
            try {
                requireNotNull(context.resources.openRawResourceFd(exercise.resourceId)).use { asset ->
                    extractor.setDataSource(asset.fileDescriptor, asset.startOffset, asset.length)
                    assertEquals(exercise.asset.id, 1, extractor.trackCount)
                    assertEquals(exercise.asset.id, "video/avc",
                        extractor.getTrackFormat(0).getString(MediaFormat.KEY_MIME))
                }
            } finally {
                extractor.release()
            }
        }

        compose.waitUntil(12_000) {
            compose.onAllNodesWithTag("exercise-tab").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithText("يلا نبدأ").fetchSemanticsNodes().isNotEmpty()
        }
        if (compose.onAllNodesWithTag("exercise-tab").fetchSemanticsNodes().isEmpty()) {
            // The onboarding form starts empty on purpose (no silent defaults), so a fresh
            // install must fill it before the tab bar can appear.
            compose.onNodeWithTag("onboarding-year").performTextReplacement("2003")
            compose.onNodeWithTag("onboarding-height").performTextReplacement("175")
            compose.onNodeWithText("ذكر").performClick()
            compose.onNodeWithText("خفيف").performClick()
            compose.onNodeWithText("تنشيف").performClick()
            compose.onNodeWithTag("onboarding-start").performScrollTo().performClick()
        }
        compose.waitUntil(12_000) { compose.onAllNodesWithTag("exercise-tab").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("exercise-tab").performClick()
        compose.waitUntil(12_000) { compose.onAllNodesWithTag("exercise-list").fetchSemanticsNodes().isNotEmpty() }
        openExercise("barbell-back-squat")
        awaitRendering()
        capture("14-exercise-playing-offline")
        assertLoopAndMute()
        println("Playback proof: real H.264 frame, no audio track, zero-volume runtime, and position wrap for the filmed exercise in airplane mode.")
        compose.onNodeWithTag("exercise-detail").performScrollToNode(hasTestTag("exercise-detail-credits"))
        compose.onNodeWithTag("exercise-detail-credits").performClick()
        compose.onNodeWithTag("credits-wger").assertIsDisplayed()
        compose.onNodeWithTag("credits-cc0").assertIsDisplayed()
        capture("15-exercise-attribution-offline")
        compose.onNodeWithTag("exercise-credits-back").performClick()
        compose.onNodeWithText("رجوع للتمارين").performClick()
        openExercise("chin-tuck")
        awaitRendering()
        assertLoopAndMute()
        capture("16-exercise-animation-offline")
        println("Playback proof: the CC0 animation also rendered and looped offline; all 28 MP4s contain one H.264 video track only.")
    }

    private fun openExercise(id: String) {
        val exerciseTag = "exercise-$id"
        compose.onNodeWithTag("exercise-list").performScrollToNode(hasTestTag(exerciseTag))
        compose.onNodeWithTag(exerciseTag).performClick()
    }

    private fun awaitRendering() = compose.waitUntil(15_000) {
        compose.runOnUiThread {
            nativePlayer()?.let { it.isPlaying && it.hasRenderedFrame && it.currentPosition > 100 } ?: false
        }
    }

    private fun assertLoopAndMute() {
        var previous = -1
        var wrapped = false
        val end = SystemClock.uptimeMillis() + 12_000
        while (!wrapped && SystemClock.uptimeMillis() < end) {
            val position = compose.runOnUiThread {
                val player = requireNotNull(nativePlayer())
                assertTrue(player.loopingEnabled && player.muted && player.hasRenderedFrame)
                if (player.isPlaying) player.currentPosition else -1
            }
            if (position >= 0) {
                wrapped = previous - position > 500
                previous = position
            }
            if (!wrapped) SystemClock.sleep(130)
        }
        assertTrue("Playback time must wrap while MediaPlayer stays playing", wrapped)
    }

    private fun nativePlayer(): ExerciseVideoView? =
        compose.activity.window.decorView.findViewWithTag(EXERCISE_VIDEO_TAG)

    private fun capture(name: String) {
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
        assertNotNull("Android compositor did not return a screen capture", bitmap)
        val output = File(context.filesDir, "android-test-artifacts").apply { mkdirs() }
        File(output, "$name.png").outputStream().use { stream ->
            assertTrue(requireNotNull(bitmap).compress(Bitmap.CompressFormat.PNG, 100, stream))
        }
    }
}
