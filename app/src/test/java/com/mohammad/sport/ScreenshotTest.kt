package com.mohammad.sport

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import com.github.takahirom.roborazzi.captureRoboImage
import com.mohammad.sport.data.FoodCatalog
import com.mohammad.sport.data.repo.WaterEntryUi
import com.mohammad.sport.ui.AddFoodContent
import com.mohammad.sport.ui.AddFoodForm
import com.mohammad.sport.ui.AddFoodState
import com.mohammad.sport.domain.AssistantSnapshot
import com.mohammad.sport.ui.AppNavBar
import com.mohammad.sport.ui.AssistantScreen
import com.mohammad.sport.ui.screens.DashboardScreen
import com.mohammad.sport.ui.BackupContent
import com.mohammad.sport.ui.BackupState
import com.mohammad.sport.ui.CandidateUi
import com.mohammad.sport.ui.MealRowUi
import com.mohammad.sport.domain.OneRmSummary
import com.mohammad.sport.domain.TrendDirection
import com.mohammad.sport.ui.OneRmCard
import com.mohammad.sport.ui.OnboardingContent
import com.mohammad.sport.ui.OnboardingState
import com.mohammad.sport.ui.ProfileGate
import com.mohammad.sport.ui.ProfileLoadState
import com.mohammad.sport.ui.SelectedFoodUi
import com.mohammad.sport.ui.SportTheme
import com.mohammad.sport.ui.TodayContent
import com.mohammad.sport.ui.TodayState
import com.mohammad.sport.ui.WeightContent
import com.mohammad.sport.ui.WeightState
import com.mohammad.sport.ui.WaterTrackerContent
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
class ScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun shot(name: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent { SportTheme { content() } }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    @Test
    fun onboarding() = shot("01-onboarding") {
        OnboardingContent(
            state = OnboardingState(),
            onSex = {}, onYear = {}, onHeight = {}, onActivity = {}, onGoal = {}, onStart = {}
        )
    }

    @Test
    fun today() = shot("02-today") {
        TodayContent(
            state = TodayState(
                dateLabel = "2026-12-17",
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
                    MealRowUi("2", "رز ابيض مطبوخ", 150, "غدا", 195),
                    MealRowUi("3", "زبادي", 170, "فطار", 104)
                ),
                currentWeightKg = 92.4
            ),
            onDelete = {}
        )
    }

    @Test
    fun addFoodSearch() = shot("03-add-food-search") {
        AddFoodContent(
            state = AddFoodState(
                query = "200 جرام فراخ",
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
    fun addFoodConfirm() = shot("04-add-food-confirm") {
        AddFoodContent(
            state = AddFoodState(
                query = "200 جرام فراخ",
                candidates = emptyList(),
                selected = SelectedFoodUi("فراخ مشوية", 165, "200", "LUNCH", 330)
            ),
            onQuery = {}, onPick = {}, onGrams = {}, onMeal = {}, onSave = {}, onBack = {}
        )
    }

    private fun setAddFood(state: AddFoodState) {
        compose.setContent {
            SportTheme {
                AddFoodContent(
                    state = state,
                    onQuery = {}, onPick = {}, onGrams = {}, onMeal = {}, onSave = {}, onBack = {}
                )
            }
        }
    }

    @Test
    fun addFoodEmptyQueryShowsStartHintOnSearchSurface() {
        setAddFood(AddFoodState(query = "", candidates = emptyList(), selected = null))
        compose.onNodeWithTag("food-search-empty").assertIsDisplayed()
        compose.onNodeWithText("اكتب حاجة تبدأ بيها").assertIsDisplayed()
        compose.onNodeWithText("مفيش نتايج للبحث ده").assertDoesNotExist()
        compose.onNodeWithTag("food-search-surface").assertExists()
        compose.onNodeWithTag("food-confirm-surface").assertDoesNotExist()
    }

    @Test
    fun addFoodNoResultsShowsNoResultsOnSearchSurface() {
        setAddFood(AddFoodState(query = "حاجة مش موجودة", candidates = emptyList(), selected = null))
        compose.onNodeWithTag("food-search-empty").assertIsDisplayed()
        compose.onNodeWithText("مفيش نتايج للبحث ده").assertIsDisplayed()
        compose.onNodeWithText("اكتب حاجة تبدأ بيها").assertDoesNotExist()
        compose.onNodeWithTag("food-search-surface").assertExists()
        compose.onNodeWithTag("food-confirm-surface").assertDoesNotExist()
    }

    @Test
    fun addFoodConfirmSurfaceHasItsOwnTagAndNoEmptyState() {
        setAddFood(
            AddFoodState(
                query = "200 جرام فراخ",
                candidates = emptyList(),
                selected = SelectedFoodUi("فراخ مشوية", 165, "200", "LUNCH", 330)
            )
        )
        compose.onNodeWithTag("food-confirm-surface").assertIsDisplayed()
        compose.onNodeWithTag("food-search-surface").assertDoesNotExist()
        compose.onNodeWithTag("food-search-empty").assertDoesNotExist()
    }

    @Test
    fun weight() = shot("05-weight") {
        WeightContent(
            state = WeightState(
                weight = "92.4",
                fat = "31.2",
                muscle = "28.4",
                water = "47.5",
                bone = "3.1",
                bmr = "1820",
                note = "كل رقم بيتأكد قبل الحفظ.",
                history = listOf(
                    "2026-12-17 · 92.4 كجم · دهون 31.2% · HUAWEI_IMAGE",
                    "2026-12-10 · 93.1 كجم · دهون 31.8% · MANUAL"
                )
            ),
            onWeight = {}, onFat = {}, onMuscle = {}, onWater = {}, onBone = {}, onBmr = {},
            onPickImage = {}, onSave = {}
        )
    }

    @Test
    fun todayNumbersAreExplicit() {
        compose.setContent {
            SportTheme {
                TodayContent(
                    state = TodayState(
                        dateLabel = "2026-12-17",
                        consumedKcal = 1240,
                        targetKcal = 1950,
                        proteinG = 96, carbsG = 118, fatG = 42,
                        targetProteinG = 160, targetCarbsG = 206, targetFatG = 54,
                        meals = emptyList(),
                        currentWeightKg = 92.4
                    ),
                    onDelete = {}
                )
            }
        }
        compose.onNodeWithText("اتستهلك 1240").assertIsDisplayed()
        compose.onNodeWithText("الهدف 1950 سعرة · فاضل 710").assertIsDisplayed()
    }

    @Test
    fun backupTextHasNoTrailingLatinWord() {
        compose.setContent {
            SportTheme { BackupContent(state = BackupState(""), onExport = {}, onImport = {}) }
        }
        compose.onNodeWithText("كل بياناتك على الموبايل بس. صدّر نسخة كل أسبوع واحفظها على اللابتوب أو جوجل درايف.").assertIsDisplayed()
    }

    @Test
    fun foodNamesUseCorrectHamza() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val text = ctx.assets.open("foods_ar.json").bufferedReader().use { it.readText() }
        org.junit.Assert.assertFalse("لازم مفيش همزة ناقصة", text.contains("رز ابيض"))
        org.junit.Assert.assertTrue("الاسم لازم يكون بالهمزة", text.contains("رز أبيض مطبوخ"))
        org.junit.Assert.assertFalse(text.contains("كبدة اسكندراني"))
    }

    @Test
    fun backup() = shot("06-backup") {
        BackupContent(
            state = BackupState("اتعمل نسخة احتياطية (18240 حرف)."),
            onExport = {}, onImport = {}
        )
    }
    @Test
    fun backupExportError() = shot("07-backup-export-error") {
        BackupContent(
            state = BackupState("فشل التصدير: فتح ملف الحفظ رجع فاضي", isError = true),
            onExport = {}, onImport = {}
        )
    }
    @Test
    fun waterTracker() = shot("18-water-tracker") {
        val today = LocalDate.of(2026, 12, 18)
        WaterTrackerContent(
            date = today,
            today = today,
            entries = listOf(
                WaterEntryUi(1L, today.toString(), 10_000L, 250, "quick"),
                WaterEntryUi(2L, today.toString(), 20_000L, 500, "quick")
            ),
            goalMl = 2_800,
            isComputedGoal = true,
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

    @Test
    fun neutralStartup() = shot("08-neutral-startup") {
        ProfileGate(ProfileLoadState.Loading, onboarding = {}, home = {})
    }
    @Test fun catalogAliasAndSourceScreens() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val catalog = ctx.assets.open("egypt-food-offline.json").bufferedReader().use { FoodCatalog.read(it.readText()) }
        compose.setContent { SportTheme { AddFoodForm(catalog.foods, datasetVersion = catalog.version, onSaveFood = { _, _, _ -> }) } }
        compose.onNodeWithText("إصدار قاعدة الأكل: \u20662026-12-19.1\u2069").assertIsDisplayed()
        compose.onNodeWithTag("food-query").performTextReplacement("خبز بلدي")
        compose.onNodeWithTag("food-candidate-eg:baladi-brown").assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/09-food-v2-alias.png")
        compose.onNodeWithTag("food-candidate-eg:baladi-brown").performClick()
        compose.onNodeWithTag("food-value-type").assertIsDisplayed()
        compose.onNodeWithText("المصدر: \u2066FAO/USDA Near East Table I\u2069").assertIsDisplayed()
        compose.onNodeWithText("244 سعرة لكل 100 جم").assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/10-food-v2-confirm.png")
        compose.onNodeWithTag("food-value-type").performClick()
        compose.onNodeWithTag("food-source-note").assertIsDisplayed()
        compose.onNodeWithTag("food-source-note").assertTextContains("FAO noncommercial terms", substring = true)
    }

    // ── لقطات الثيم: نفس الشاشات الحقيقية، من الفرع، قبل/بعد الرموز الجديدة ──

    private fun demoTodayState() = TodayState(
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

    @Test
    fun dashboardTheme() = shot("20-dashboard") {
        DashboardScreen(state = demoTodayState())
    }

    @Test
    fun assistantTheme() = shot("21-assistant") {
        AssistantScreen(
            snapshot = AssistantSnapshot(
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
        )
    }

    @Test
    fun fiveTabBarTheme() = shot("22-five-tab-bar") {
        AppNavBar(selectedTab = "today", onSelect = {})
    }

    @Test
    fun oneRmCardWithNumbers() = shot("one-rm-card") {
        OneRmCard(
            listOf(
                OneRmSummary("بنش", bestKg = 116.7, latestKg = 120.0, direction = TrendDirection.UP),
                OneRmSummary("سكوات", bestKg = 140.0, latestKg = 135.0, direction = TrendDirection.DOWN),
                OneRmSummary("ديدليفت", bestKg = 180.0, latestKg = 180.0, direction = TrendDirection.FLAT)
            )
        )
    }

}
