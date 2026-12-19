package com.mohammad.sport

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.mohammad.sport.data.FoodCatalog
import com.mohammad.sport.data.repo.WaterEntryUi
import com.mohammad.sport.domain.AssistantSnapshot
import com.mohammad.sport.ui.AddFoodContent
import com.mohammad.sport.ui.AddFoodForm
import com.mohammad.sport.ui.AddFoodState
import com.mohammad.sport.ui.AppViewModel
import com.mohammad.sport.ui.AssistantScreen
import com.mohammad.sport.ui.BackupContent
import com.mohammad.sport.ui.BackupState
import com.mohammad.sport.ui.CandidateUi
import com.mohammad.sport.ui.ExerciseLibraryScreen
import com.mohammad.sport.ui.FastingScreen
import com.mohammad.sport.ui.MealRowUi
import com.mohammad.sport.ui.OnboardingContent
import com.mohammad.sport.ui.OnboardingState
import com.mohammad.sport.ui.SelectedFoodUi
import com.mohammad.sport.ui.SportTheme
import com.mohammad.sport.ui.TodayContent
import com.mohammad.sport.ui.TodayState
import com.mohammad.sport.ui.WaterTrackerContent
import com.mohammad.sport.ui.WeightContent
import com.mohammad.sport.ui.WeightState
import com.mohammad.sport.ui.screens.DashboardScreen
import com.mohammad.sport.ui.screens.DiaryScreen
import com.mohammad.sport.ui.screens.GoalsScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * Renders every screen and dialog that can be drawn from fake state alone, one PNG per screen,
 * named render-<screen>.png so the index can pair each render with the device capture of the same
 * screen. Screens that only exist behind an AppViewModel (fasting and its dialogs) have no entry
 * point here on purpose; the index marks those as device-only.
 *
 * This file is separate from ScreenshotTest.kt so that the capture set can grow without touching
 * the assertions that guard the UI copy.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
class ScreenRendersTest {

    @get:Rule
    val compose = createComposeRule()

    private fun shot(name: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent { SportTheme { content() } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/render-$name.png")
    }

    private fun note(name: String, reason: String) {
        val dir = java.io.File("build/outputs/roborazzi/notes")
        dir.mkdirs()
        java.io.File(dir, "$name.miss.txt").writeText(reason)
    }

    /**
     * Draws the screen, clicks one control, then captures the state that click produces.
     * A click that cannot be made is written to notes/<name>.miss.txt and the base screen is
     * captured instead, so one unclickable control never fails the whole suite; the index then
     * says honestly that this row is the base screen.
     */
    private fun shotAfter(
        name: String,
        click: () -> Unit,
        content: @androidx.compose.runtime.Composable () -> Unit
    ) {
        compose.setContent { SportTheme { content() } }
        compose.waitForIdle()
        runCatching { click() }.onFailure { note(name, "click failed: ${it.message}") }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/render-$name.png")
    }

    private fun demoToday() = TodayState(
        dateLabel = "2026-12-19",
        consumedKcal = 1240,
        targetKcal = 1950,
        proteinG = 96,
        carbsG = 118,
        fatG = 42,
        targetProteinG = 160,
        targetCarbsG = 206,
        targetFatG = 54,
        meals = listOf(
            MealRowUi("1", "فراخ مشوية", 200, "غدا", 330),
            MealRowUi("2", "رز أبيض مطبوخ", 150, "غدا", 195),
            MealRowUi("3", "زبادي", 170, "فطار", 104)
        ),
        currentWeightKg = 92.4
    )

    private fun emptyToday() = TodayState(
        dateLabel = "2026-12-19",
        consumedKcal = 0,
        targetKcal = 1950,
        proteinG = 0,
        carbsG = 0,
        fatG = 0,
        targetProteinG = 160,
        targetCarbsG = 206,
        targetFatG = 54,
        meals = emptyList(),
        currentWeightKg = 92.4
    )

    private fun demoAssistant() = AssistantSnapshot(
        consumedKcal = 1240,
        targetKcal = 1950,
        proteinG = 96,
        carbsG = 118,
        fatG = 42,
        targetProteinG = 160,
        waterMl = 1750,
        waterGoalMl = 2800,
        weightHistoryKg = listOf(93.1, 92.4),
        lastWorkoutLabel = "صدر وتراي",
        lastWorkoutDaysAgo = 1
    )

    private fun water(today: LocalDate, entries: List<WaterEntryUi>, goal: Int?): @androidx.compose.runtime.Composable () -> Unit = {
        WaterTrackerContent(
            date = today,
            today = today,
            entries = entries,
            goalMl = goal,
            isComputedGoal = false,
            error = null,
            showHistory = false,
            historyPeriod = "week",
            history = emptyList(),
            onBack = {},
            onToggleHistory = {},
            onHistoryPeriod = {},
            onSelectDate = {},
            onAdd = { _, _ -> 3L },
            onUndo = {},
            onDelete = {},
            onSetGoal = {}
        )
    }

    private val waterEntries = listOf(
        WaterEntryUi(1L, "2026-12-19", 10_000L, 250, "quick"),
        WaterEntryUi(2L, "2026-12-19", 20_000L, 500, "quick")
    )

    // ── screens ──

    @Test
    fun tabLaunch() = shot("tab-launch") {
        OnboardingContent(
            state = OnboardingState(),
            onSex = {}, onYear = {}, onHeight = {}, onActivity = {}, onGoal = {}, onStart = {}
        )
    }

    @Test
    fun tabTodayEmpty() = shot("tab-today-empty") {
        TodayContent(state = emptyToday(), onDelete = {})
    }

    @Test
    fun tabToday() = shot("tab-today") {
        TodayContent(state = demoToday(), onDelete = {})
    }

    @Test
    fun tabDashboardEmpty() = shot("tab-dashboard-empty") {
        DashboardScreen(state = emptyToday())
    }

    @Test
    fun tabDashboard() = shot("tab-dashboard") {
        DashboardScreen(state = demoToday())
    }

    @Test
    fun tabDiary() = shot("tab-diary") {
        DiaryScreen(state = demoToday())
    }

    @Test
    fun tabGoals() = shot("tab-goals") {
        GoalsScreen(state = demoToday())
    }

    @Test
    fun tabFood() = shot("tab-food") {
        AddFoodContent(
            state = AddFoodState(query = "", candidates = emptyList(), selected = null),
            onQuery = {}, onPick = {}, onGrams = {}, onMeal = {}, onSave = {}, onBack = {}
        )
    }

    @Test
    fun tabFoodSearchFilled() = shot("tab-food-search-filled") {
        AddFoodContent(
            state = AddFoodState(
                query = "chicken",
                candidates = listOf(
                    CandidateUi("f001", "فراخ مشوية", 165, 200),
                    CandidateUi("f002", "صدور فراخ", 165, 200)
                ),
                selected = null
            ),
            onQuery = {}, onPick = {}, onGrams = {}, onMeal = {}, onSave = {}, onBack = {}
        )
    }

    @Test
    fun tabFoodConfirm() = shot("tab-food-confirm") {
        AddFoodContent(
            state = AddFoodState(
                query = "200 جرام فراخ",
                candidates = emptyList(),
                selected = SelectedFoodUi("فراخ مشوية", 165, "200", "LUNCH", 330)
            ),
            onQuery = {}, onPick = {}, onGrams = {}, onMeal = {}, onSave = {}, onBack = {}
        )
    }

    @Test
    fun tabBody() = shot("tab-body") {
        WeightContent(
            state = WeightState(
                weight = "", fat = "", muscle = "", water = "", bone = "", bmr = "",
                note = "كل رقم بيتأكد قبل الحفظ.",
                history = emptyList()
            ),
            onWeight = {}, onFat = {}, onMuscle = {}, onWater = {}, onBone = {}, onBmr = {},
            onPickImage = {}, onSave = {}
        )
    }

    @Test
    fun tabBodyAfterWeight() = shot("tab-body-after-weight") {
        WeightContent(
            state = WeightState(
                weight = "92.4", fat = "31.2", muscle = "28.4", water = "47.5", bone = "3.1", bmr = "1820",
                note = "اتحفظ الوزن النهارده.",
                history = listOf(
                    "2026-12-19 · 92.4 كجم · دهون 31.2% · MANUAL",
                    "2026-12-10 · 93.1 كجم · دهون 31.8% · HUAWEI_IMAGE"
                )
            ),
            onWeight = {}, onFat = {}, onMuscle = {}, onWater = {}, onBone = {}, onBmr = {},
            onPickImage = {}, onSave = {}
        )
    }

    @Test
    fun tabAssistant() = shot("tab-assistant") {
        AssistantScreen(snapshot = demoAssistant())
    }

    @Test
    fun tabAssistantCalories() = shotAfter(
        name = "tab-assistant-calories",
        click = { compose.onNodeWithText("سعراتي النهارده؟").performClick() }
    ) {
        AssistantScreen(snapshot = demoAssistant())
    }

    @Test
    fun tabAssistantWeight() = shotAfter(
        name = "tab-assistant-weight",
        click = { compose.onNodeWithText("وزني رايح فين؟").performClick() }
    ) {
        AssistantScreen(snapshot = demoAssistant())
    }

    @Test
    fun tabBackup() = shot("tab-backup") {
        BackupContent(state = BackupState("اتعمل نسخة احتياطية (18240 حرف)."), onExport = {}, onImport = {})
    }

    // ── exercise library ──

    private val firstExerciseCard = SemanticsMatcher("first exercise card") { node ->
        val tag = node.config.getOrNull(SemanticsProperties.TestTag) ?: return@SemanticsMatcher false
        tag.startsWith("exercise-") &&
            !tag.contains("list") &&
            !tag.contains("credits") &&
            !tag.contains("video") &&
            !tag.contains("detail")
    }

    @Test
    fun tabExercises() = shot("tab-exercises") {
        ExerciseLibraryScreen()
    }

    @Test
    fun tabExerciseDetail() = shotAfter(
        name = "tab-exercise-detail",
        click = { compose.onAllNodes(firstExerciseCard)[0].performClick() }
    ) {
        ExerciseLibraryScreen()
    }

    @Test
    fun tabExerciseCredits() = shotAfter(
        name = "tab-exercise-credits",
        click = { compose.onNodeWithTag("exercise-credits-button").performClick() }
    ) {
        ExerciseLibraryScreen()
    }

    @Test
    fun tabFoodDatasetForm() = shot("tab-food-dataset") {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val catalog = ctx.assets.open("egypt-food-offline.json").bufferedReader()
            .use { FoodCatalog.read(it.readText()) }
        AddFoodForm(catalog.foods, datasetVersion = catalog.version, onSaveFood = { _, _, _ -> })
    }

    // ── water and its dialogs ──

    @Test
    fun tabWater() = shot("tab-water", water(LocalDate.of(2026, 12, 19), waterEntries, 2800))

    @Test
    fun tabWaterAfterAdd() = shot(
        "tab-water-after-add",
        water(
            LocalDate.of(2026, 12, 19),
            waterEntries + WaterEntryUi(3L, "2026-12-19", 30_000L, 250, "quick"),
            2800
        )
    )

    @Test
    fun dialogWaterAmount() = shotAfter(
        name = "dialog-water-amount",
        click = { compose.onNodeWithText("كمية أخرى").performClick() }
    ) {
        water(LocalDate.of(2026, 12, 19), waterEntries, 2800).invoke()
    }

    @Test
    fun dialogWaterGoal() = shotAfter(
        name = "dialog-water-goal",
        click = {
            val clicked = runCatching { compose.onNodeWithText("تغيير الهدف").performClick() }.isSuccess ||
                runCatching { compose.onNodeWithText("تحديد الهدف").performClick() }.isSuccess
            if (!clicked) throw IllegalStateException("no goal button found")
        }
    ) {
        water(LocalDate.of(2026, 12, 19), waterEntries, 2800).invoke()
    }

    @Test
    fun dialogWaterDelete() = shotAfter(
        name = "dialog-water-delete",
        click = {
            val entryRow = SemanticsMatcher("water entry row") { node ->
                node.config.getOrNull(SemanticsProperties.Text)
                    ?.any { it.text.contains("مل ·") } == true
            }
            compose.onAllNodes(entryRow)[0].performClick()
        }
    ) {
        water(LocalDate.of(2026, 12, 19), waterEntries, 2800).invoke()
    }

    // ── fasting: real ViewModel, because the screen has no state-only entry point ──

    private fun fastingViewModel() =
        AppViewModel(ApplicationProvider.getApplicationContext<android.app.Application>())

    @Test
    fun tabFasting() {
        val vm = fastingViewModel()
        compose.setContent { SportTheme { FastingScreen(vm, onBack = {}) } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/render-tab-fasting.png")
    }

    @Test
    fun tabFastingActive() {
        val vm = fastingViewModel()
        compose.setContent { SportTheme { FastingScreen(vm, onBack = {}) } }
        compose.waitForIdle()
        runCatching {
            compose.onNodeWithTag("fast-start").performClick()
            compose.waitUntil(10_000) {
                compose.onAllNodesWithText("أنت صائم").fetchSemanticsNodes().isNotEmpty()
            }
        }.onFailure { note("tab-fasting-active", "session did not start: ${it.message}") }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/render-tab-fasting-active.png")
    }
}
