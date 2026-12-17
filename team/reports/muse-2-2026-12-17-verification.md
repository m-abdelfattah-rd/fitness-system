# muse-2 — Independent verification — 2026-12-17

Repo: m-abdelfattah-rd/fitness-system, main ref 77b1729a89258706452475d381fdf08258104b9d
Method: static hand-trace only. No APK build, no Gradle, no push.
Local runtime: `which java/kotlinc/gradle` — no java found. No Kotlin/JUnit installed locally, and none installed for this task. No test was executed; all PASS below are hand-trace verdicts, not run results.

## 1. File inventory (at ref 77b1729a)

Main .kt — 14 files:
- app/src/main/java/com/mohammad/sport/MainActivity.kt — 614
- app/src/main/java/com/mohammad/sport/data/AppDb.kt — 923
- app/src/main/java/com/mohammad/sport/data/Backup.kt — 3586
- app/src/main/java/com/mohammad/sport/data/Daos.kt — 1916
- app/src/main/java/com/mohammad/sport/data/Entities.kt — 1353
- app/src/main/java/com/mohammad/sport/data/Seed.kt — 1042
- app/src/main/java/com/mohammad/sport/domain/FoodParser.kt — 3865
- app/src/main/java/com/mohammad/sport/domain/Nutrition.kt — 2254
- app/src/main/java/com/mohammad/sport/ui/AppViewModel.kt — 4927
- app/src/main/java/com/mohammad/sport/ui/BackupIo.kt — 2196
- app/src/main/java/com/mohammad/sport/ui/Content.kt — 12554
- app/src/main/java/com/mohammad/sport/ui/Screens.kt — 13627
- app/src/main/java/com/mohammad/sport/ui/Theme.kt — 784
- app/src/main/java/com/mohammad/sport/ui/UiState.kt — 1598

Test .kt — 5 files, 35 @Test total:
- app/src/test/java/com/mohammad/sport/FoodParserTest.kt — 1774 — 6 @Test
- app/src/test/java/com/mohammad/sport/NutritionTest.kt — 1849 — 8 @Test
- app/src/test/java/com/mohammad/sport/BackupIoTest.kt — 2603 — 6 @Test
- app/src/test/java/com/mohammad/sport/ProfileGateTest.kt — 4599 — 4 @Test
- app/src/test/java/com/mohammad/sport/ScreenshotTest.kt — 6779 — 11 @Test (8 shot + 3 assertion-only)

## 2. Counts

| File | @Test | Hand-trace PASS | FAIL | UNCERTAIN |
|---|---|---|---|---|
| FoodParserTest.kt | 6 | 6 | 0 | 0 |
| NutritionTest.kt | 8 | 8 | 0 | 0 |
| BackupIoTest.kt | 6 | 6 | 0 | 0 |
| ProfileGateTest.kt | 4 | 4 | 0 | 0 |
| ScreenshotTest.kt | 11 | 3 | 0 | 8 |
| Total | 35 | 27 | 0 | 8 |

PASS = expected value reproduced by hand-tracing the source logic.
UNCERTAIN = the 8 shot tests in ScreenshotTest.kt: static symbol check passes, but no Robolectric/Compose run was possible here, no PNGs exist in the repo at this ref, and a passing shot proves composition did not crash, not visual correctness.

## 3. FoodParserTest — 6/6 PASS

- normalizeRemovesDiacriticsAndAlefVariants: "أرزٌ أبيض" -> "ارز ابيض" — diacritic U+064C removed, أ->ا. PASS.
- explicitGrams: "200 جرام فراخ" -> id "1", 200.0g (unit جرام=1.0, 200*1.0). PASS.
- defaultPortionWhenNoNumber: "رز" -> 150.0g (rice defaultPortionGrams 150). PASS.
- countTimesPortion: "2 بيض" -> 110.0g (2 * egg portion 55). PASS.
- countTimesPortionPicksTheRightFood: "2 بيض" -> first id "3" (egg). PASS.
- unrelatedTextGivesNothing: "قهوة بالحليب" -> empty. PASS.

Bug (a) — invalid char literal / escape in FoodParser: FIXED at this ref.
FoodParser.kt:7-9 use string literals Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]"), Regex("[\\u061F\\u060C,.!?;:\\-]"), Regex("\\s+"); lines 13-20 use string replacements s.replace("\u0623", "\u0627") etc. No invalid single-quote char literal with \u remains. The only char literals are split(' ') — valid.

Bug (b) — 'ابيض' contains 'بيض': FIXED at this ref.
FoodParser.kt:65-71: exact token match best=1.0 and break; substring match best=0.5 only. Hand-trace "2 بيض": egg token "بيض"== "بيض" -> hits 1.0, score 1.0/2=0.5; rice token "ابيض" contains "بيض" -> hits 0.5, score 0.5/2=0.25. Egg sorts first, 2*55=110g. PASS.

## 4. NutritionTest — 8/8 PASS

- mifflinMale: 10*80+6.25*175-5*23+5 = 1783.75. PASS.
- mifflinFemale: 600+1031.25-150-161 = 1320.25, matches else-branch -161. PASS.
- cutTargetBelowTdee: 1783.75*1.375=2452.65625, -500. PASS.
- macrosAddUpToTarget: macros(2000,80,CUT): protein 2.0*80=160.0; fat 500/9=55.56; carbs (2000-640-500)/4=215.0; kcal 640+860+500=2000.0, within 25. PASS.
- adjustmentNeedsTenDays: (-0.5,5) -> 0 (loggedDays<10). PASS.
- adjustmentIsCapped: (-1.5,30) -> 200; (1.5,30) -> -200. PASS.
- adjustmentInsideRange: (0.2,20): 0.2*7700/7=220, negated -220, capped -200. Assertion correct; test name is misleading (it is capped, not inside range). PASS.
- trendNeedsEnoughPoints: 2 points -> null; (1,80),(3,79.8),(5,79.5),(8,79.2): days 7, (79.2-80)/7*7=-0.8 <0. PASS.

## 5. BackupIoTest — 6/6 PASS (traced against BackupIo.kt)

- nullOutputStreamShowsFailureAndNoSuccess: null stream -> "فشل التصدير: فتح ملف الحفظ رجع فاضي", isError. PASS.
- blankJsonNeverOpensOutputStream: "  " -> error before openStream is called. PASS.
- writeFailureIsNotSuccess: write throws IOException -> caught, isError, no success phrase. PASS.
- closeFailureIsNotSuccess: close throws IOException via use() -> caught, isError. PASS.
- writableFileClosesBeforeSuccess: closed=true, content "{}", message "اتعمل نسخة احتياطية (2 حرف).". PASS.
- nullAndBlankInputDoNotInvokeImport: null and "  " -> "فشل الاستيراد: الملف فاضي", consumeJson never invoked. PASS.

## 6. ProfileGateTest — 4/4 PASS (traced against Screens.kt + Content.kt + UiState.kt)

- loadingSavedProfileNeverShowsAnOnboardingFrame: ProfileGate Loading -> empty Box, onboarding lambda never composed (frames 0); Loaded(profile) -> Home. PASS.
- onboardingAppearsOnlyAfterEmptyRead: Loaded(null) -> Onboarding, no Home. PASS.
- registrationFieldsSurviveStateRestoration: OnboardingDraftSaver order (sex,birthYear,heightCm,activity,goal) matches OnboardingState; tags onboarding-year/onboarding-height exist in Content.kt; "1998"/"181" survive restore. PASS.
- pendingFoodEntrySurvivesStateRestoration: query/selectedFoodId/grams/meal are rememberSaveable; "200 جرام فراخ" parses to chicken candidate, pick sets grams "200", edit to "175", meal "عشا" -> DINNER; after restore save gives 175.0 to "DINNER". PASS.

## 7. ScreenshotTest — 3 PASS, 8 UNCERTAIN

@Test total 11, not 6. captureRoboImage calls: 8, not 6.

Shots (UNCERTAIN — static check only, no run, no PNGs in repo):
- 01-onboarding — OnboardingContent
- 02-today — TodayContent
- 03-add-food-search — AddFoodContent (search)
- 04-add-food-confirm — AddFoodContent (confirm)
- 05-weight — WeightContent
- 06-backup — BackupContent (success)
- 07-backup-export-error — BackupContent (error)
- 08-neutral-startup — ProfileGate(Loading)

Assertion-only tests (PASS by trace):
- todayNumbersAreExplicit: Content.kt renders "اتستهلك 1240" and "الهدف 1950 سعرة · فاضل 710" (1950-1240). PASS.
- backupTextHasNoTrailingLatinWord: Content.kt BackupContent text matches the test string exactly. PASS.
- foodNamesUseCorrectHamza: foods_ar.json (50 items, f001-f050) contains "رز أبيض مطبوخ" (f013), does not contain "رز ابيض" or "كبدة اسكندراني" (f046 is "كبدة إسكندراني"). PASS.

Runs on JVM without ViewModel/Room: TRUE for the composables under test — shot() composes pure Content composables with State objects and lambdas, no AppViewModel, no Room. But it is NOT plain JVM JUnit: it needs RobolectricTestRunner, @GraphicsMode NATIVE, @Config sdk 34, Compose test + Roborazzi 1.32.2 (app/build.gradle.kts), and assets. All referenced symbols exist: SportTheme (Theme.kt), Onboarding/Today/AddFood/Weight/BackupContent (Content.kt), ProfileGate (Screens.kt), state classes (UiState.kt).

What it does NOT prove: no APK, no device, no EMUI rendering, no ViewModel/Room/navigation/data-flow, no visual correctness — app/build.gradle.kts sets roborazzi.test.record=true, so a passing run records PNGs instead of comparing to goldens, and there are no golden files or PNGs in the repo at this ref to compare against.

## 8. New issues found (latent, not covered by any test)

1. Screenshot count mismatch: prior claim "6 screenshots" is stale at this ref — 8 shots, 11 @Test in ScreenshotTest.kt.
2. FoodParser.kt:83-91 gramsFor: quantity.value in 1.0..20.0 -> value*portion, else -> raw value. So "0.5 بيض" -> 0.5g (not 27.5g) and "25 بيض" -> 25g (not 1375g). Untested.
3. FoodParser.kt:94-97 extractQuantity: uses only the FIRST number in the string. "2 بيض 200 جرام" would use 2 and ignore 200g. Untested.
4. Nutrition.kt:9-11 bmrMifflin: any sex != "MALE" is treated as female, including a typo/empty string. Same silent-default pattern in activityFactor (else LIGHT), baseTargetKcal (else MAINTAIN), macros (else 1.6g/kg). Untested.
5. Nutrition weightTrend uses only first/last points, ignores intermediates/outliers. Untested beyond endpoints.
6. FoodParser scoring: score = hits / qTokens.size, where qTokens include numbers and unit words, so scores are not comparable across queries (e.g. correct "200 جرام فراخ" scores 0.333). A substring-only false positive still returns if the true food is absent (rice scores 0.25 for "2 بيض"). No test covers this.
7. No test run evidence: no CI run number, no PNGs, no local run possible here (no Java/Kotlin). The 13/13 and 14/14 claims from earlier reports were not reproduced by execution in this verification.

## 9. Progress percentages

This verification does not verify muse-3's baseline (full app 25% done / 75% remaining; v1 60% / 40%). It covers logic tests only: 27/35 @Test hand-traced PASS, 0 FAIL, 8 UNCERTAIN (shots, unrun). No new percentages are invented.

## Recommendation to muse-3

Accept the FoodParser + Nutrition + BackupIo + ProfileGate logic as hand-trace-verified (24/24 in those four files, plus 3/3 non-shot ScreenshotTest assertions), but do NOT treat ScreenshotTest as verified until a real Robolectric/Roborazzi run produces the 8 PNGs and a CI run number — and fix the gramsFor count bug (FoodParser.kt:89-90) before v1, since a count outside 1..20 or a fraction silently becomes raw grams.

Confidence: Medium. Hand-trace is exact for the pure logic files; confidence is capped because no test was executed (no Java/Kotlin in this sandbox) and the 8 screenshot tests are unrun.
