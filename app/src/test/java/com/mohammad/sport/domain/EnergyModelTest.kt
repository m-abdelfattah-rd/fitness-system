package com.mohammad.sport.domain

import com.mohammad.sport.data.ProfileEntity
import com.mohammad.sport.domain.CalorieEngine.MissingInput
import com.mohammad.sport.domain.CalorieEngine.TargetResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * STEP 2 — table-driven tests for the energy model (BMR, TDEE, activity
 * factors, goals, boundary ages, macros).
 *
 * What is NEW vs the D1/PR #74 CalorieEngineTest (9 + 1 tests):
 * - the systematic grids: all 6 activity factors on one BMR and on one full
 *   profile, all 3 goals on two TDEEs, 8 BMR rows incl. both boundary ages
 *   for both sexes, and a 6-row macro grid incl. the carbs-floor case.
 * - the age gate as a table (12/90 accepted, 11/91 rejected with AGE).
 * What is RE-ANCHORED (same numbers as D1, independently recomputed with
 * python3 before writing — see the "why" on each row): the male 141.4 kg /
 * 181 cm / 41 y profile (BMR 2345.25, TDEE 3635.14, target 3135) and the
 * female 45 kg / 150 cm / 30 y profile (BMR 1076.5, TDEE 1291.8, target 792).
 * They anchor the grids; the grids are the new coverage.
 *
 * Sources (cited per table): SparkyFitness (CodeWithCJ/SparkyFitness)
 * shared/src/constants/calorieConstants.ts (ACTIVITY_MULTIPLIERS, clinical
 * minima) and shared/src/utils/calorieCalculations.ts (Mifflin-St Jeor as
 * the default BMR, goal-mode adjustments); the app keeps the fixed goal
 * offsets CUT -500 / BULK +300 / MAINTAIN 0 and the per-kg protein rule
 * from its own verified behaviour (domain/Nutrition.kt on main), NOT the
 * SparkyFitness percentage goal modes.
 *
 * One subtlety the tables pin down: CalorieEngine.dailyTargets passes the
 * UNROUNDED target (Double) to Nutrition.macros, so the macros of a Computed
 * result derive from e.g. 3135.14, not from the rounded 3135 shown in
 * targetKcal. The macro table below therefore tests Nutrition.macros
 * directly with explicit targets; the dailyTargets rows assert targetKcal
 * only (plus one macros spot-check with the unrounded value).
 *
 * Placement (UNDECIDED — needs Main's decision, see the report): the file
 * would go in test/domain/ or test/ root. Per the new owners.tsv only
 * test/domain/CalorieEngineTest.kt and test/NutritionTest.kt are named
 * muse-2's, so a new test file needs a named owners.tsv entry (precedent:
 * issue #89 for ExerciseCaloriesTest.kt).
 */
class EnergyModelTest {

    private fun profile(
        sex: String = "MALE", birthYear: Int = 1985, heightCm: Double = 181.0,
        activity: String = "MODERATE", goal: String = "CUT",
    ) = ProfileEntity(sex = sex, birthYear = birthYear, heightCm = heightCm, activity = activity, goal = goal)

    private fun computed(
        p: ProfileEntity = profile(), weightKg: Double? = 141.4,
    ): TargetResult.Computed =
        CalorieEngine.dailyTargets(p, weightKg, currentYear = 2026) as TargetResult.Computed

    // ------------------------------------------------------------------
    // TABLE A — BMR (Mifflin-St Jeor).
    // Source: SparkyFitness shared/src/utils/calorieCalculations.ts,
    // calculateBmr (Mifflin-St Jeor is the default): Male 10W + 6.25H - 5A
    // + 5, Female 10W + 6.25H - 5A - 161 (W kg, H cm, A years).
    // Ported in domain/Nutrition.kt bmrMifflin (main).
    // bmrMifflin itself has NO age guard: the 11/91 rows below still compute
    // arithmetically; the guard lives in CalorieEngine.dailyTargets (Table B).
    // ------------------------------------------------------------------
    @Test fun bmrTable() {
        data class Row(val sex: String, val w: Double, val h: Double, val age: Int, val expected: Double, val why: String)
        val rows = listOf(
            // D1 anchor: 10*141.4 + 6.25*181 - 5*41 + 5 = 2345.25.
            Row("MALE", 141.4, 181.0, 41, 2345.25, "D1 anchor male, Iag's profile"),
            // D1 anchor: 10*45 + 6.25*150 - 5*30 - 161 = 1076.5.
            Row("FEMALE", 45.0, 150.0, 30, 1076.5, "D1 anchor female, small frame"),
            // 10*70 + 6.25*175 - 5*30 + 5 = 1648.75.
            Row("MALE", 70.0, 175.0, 30, 1648.75, "round reference male"),
            // 10*60 + 6.25*165 - 5*25 - 161 = 1345.25.
            Row("FEMALE", 60.0, 165.0, 25, 1345.25, "round reference female"),
            // Boundary age 12, male: 10*80 + 6.25*180 - 5*12 + 5 = 1870.
            Row("MALE", 80.0, 180.0, 12, 1870.0, "youngest accepted age, male"),
            // Boundary age 90, male: 10*80 + 6.25*180 - 5*90 + 5 = 1480.
            Row("MALE", 80.0, 180.0, 90, 1480.0, "oldest accepted age, male"),
            // Boundary age 12, female: 10*55 + 6.25*160 - 5*12 - 161 = 1329.
            Row("FEMALE", 55.0, 160.0, 12, 1329.0, "youngest accepted age, female"),
            // Boundary age 90, female: 10*55 + 6.25*160 - 5*90 - 161 = 939.
            Row("FEMALE", 55.0, 160.0, 90, 939.0, "oldest accepted age, female"),
            // Just outside, age 11: 10*80 + 6.25*180 - 5*11 + 5 = 1875 (formula
            // still computes; dailyTargets rejects it — see Table B).
            Row("MALE", 80.0, 180.0, 11, 1875.0, "one year below the gate, formula only"),
            // Just outside, age 91: 10*80 + 6.25*180 - 5*91 + 5 = 1475.
            Row("MALE", 80.0, 180.0, 91, 1475.0, "one year above the gate, formula only"),
        )
        for (r in rows) {
            assertEquals("BMR ${r.why}", r.expected, Nutrition.bmrMifflin(r.sex, r.w, r.h, r.age), 0.01)
        }
    }

    // ------------------------------------------------------------------
    // TABLE B — the age gate in dailyTargets (CalorieEngine.kt: age 12..90).
    // Source: the engine's own rule (no SparkyFitness equivalent; the app
    // stores birthYear only, so age is year-precision). 12 and 90 compute;
    // 11 and 91 return Missing(AGE) — a named result, never a crash and
    // never a silent number.
    // ------------------------------------------------------------------
    @Test fun ageBoundaryGate() {
        // Age 12 (birthYear 2014): BMR 1870, TDEE 1870*1.55 = 2898.5,
        // target 2898.5-500 = 2398.5 -> roundToInt 2399 (half rounds up).
        val age12 = computed(profile(birthYear = 2014, heightCm = 180.0), weightKg = 80.0)
        assertEquals(1870.0, age12.bmrKcal, 0.01)
        assertEquals(2898.5, age12.tdeeKcal, 0.01)
        assertEquals(2399, age12.targetKcal)
        // Age 90 (birthYear 1936): BMR 1480, TDEE 1480*1.55 = 2294,
        // target 2294-500 = 1794.
        val age90 = computed(profile(birthYear = 1936, heightCm = 180.0), weightKg = 80.0)
        assertEquals(1480.0, age90.bmrKcal, 0.01)
        assertEquals(2294.0, age90.tdeeKcal, 0.01)
        assertEquals(1794, age90.targetKcal)
        // Age 11 (birthYear 2015) and 91 (birthYear 1935): named AGE, nothing else.
        for (birthYear in listOf(2015, 1935)) {
            val result = CalorieEngine.dailyTargets(profile(birthYear = birthYear), 80.0, currentYear = 2026)
            assertTrue("age from birthYear $birthYear must be Missing", result is TargetResult.Missing)
            assertEquals(setOf(MissingInput.AGE), (result as TargetResult.Missing).reasons)
        }
    }

    // ------------------------------------------------------------------
    // TABLE C — TDEE: every activity factor on one fixed BMR.
    // Source: SparkyFitness ACTIVITY_MULTIPLIERS
    // (shared/src/constants/calorieConstants.ts): none 1.0, sedentary 1.2,
    // light 1.375, moderate 1.55, heavy 1.725, extra 1.9; the app names them
    // NONE / SEDENTARY / LIGHT / MODERATE / ACTIVE / VERY_ACTIVE
    // (domain/Nutrition.kt activityFactor, main). TDEE = BMR * factor.
    // ------------------------------------------------------------------
    @Test fun tdeeFactorTable() {
        data class Row(val activity: String, val factor: Double, val expected: Double)
        val bmr = 2000.0
        val rows = listOf(
            Row("NONE", 1.0, 2000.0), // zero activity: TDEE = BMR.
            Row("SEDENTARY", 1.2, 2400.0),
            Row("LIGHT", 1.375, 2750.0),
            Row("MODERATE", 1.55, 3100.0),
            Row("ACTIVE", 1.725, 3450.0),
            Row("VERY_ACTIVE", 1.9, 3800.0),
        )
        for (r in rows) {
            assertEquals("factor ${r.activity}", r.factor, Nutrition.activityFactor(r.activity), 0.0)
            assertEquals("TDEE ${r.activity}", r.expected, Nutrition.tdee(bmr, r.activity), 0.01)
        }
    }

    // ------------------------------------------------------------------
    // TABLE D — TDEE through dailyTargets: all 6 factors on the D1 anchor
    // profile (male, 141.4 kg, BMR 2345.25). Same factors as Table C, now
    // proving the engine wires them through (D1 only covered MODERATE and
    // NONE; SEDENTARY/LIGHT/ACTIVE/VERY_ACTIVE through the engine are new).
    // 2345.25 * factor: 1.0 -> 2345.25; 1.2 -> 2814.30; 1.375 -> 3224.72;
    // 1.55 -> 3635.14; 1.725 -> 4045.56; 1.9 -> 4455.98 (4455.975 rounds up).
    // ------------------------------------------------------------------
    @Test fun tdeeViaDailyTargets() {
        val expected = mapOf(
            "NONE" to 2345.25,
            "SEDENTARY" to 2814.30,
            "LIGHT" to 3224.72,
            "MODERATE" to 3635.14,
            "ACTIVE" to 4045.56,
            "VERY_ACTIVE" to 4455.98,
        )
        for ((activity, tdee) in expected) {
            val r = computed(profile(activity = activity))
            assertEquals("TDEE $activity", tdee, r.tdeeKcal, 0.01)
            assertEquals("BMR unchanged $activity", 2345.25, r.bmrKcal, 0.01)
        }
    }

    // ------------------------------------------------------------------
    // TABLE E — goals: all three on two TDEEs.
    // Source: the app's verified behaviour in domain/Nutrition.kt
    // baseTargetKcal (main): CUT = TDEE - 500, BULK = TDEE + 300,
    // MAINTAIN = TDEE. SparkyFitness percentage goal modes (cut -15% etc.)
    // are NOT adopted — switching modes is a product decision for the lead.
    // Direct rows use the unrounded TDEE; engine rows use the rounded Int.
    // ------------------------------------------------------------------
    @Test fun goalTable() {
        // Direct: baseTargetKcal on TDEE 3635.1375 (the unrounded D1 TDEE).
        assertEquals(3135.14, Nutrition.baseTargetKcal(3635.1375, "CUT"), 0.01)
        assertEquals(3935.14, Nutrition.baseTargetKcal(3635.1375, "BULK"), 0.01)
        assertEquals(3635.14, Nutrition.baseTargetKcal(3635.1375, "MAINTAIN"), 0.01)
        // Direct: baseTargetKcal on TDEE 1291.8 (female D1 anchor).
        assertEquals(791.8, Nutrition.baseTargetKcal(1291.8, "CUT"), 0.01)
        assertEquals(1591.8, Nutrition.baseTargetKcal(1291.8, "BULK"), 0.01)
        assertEquals(1291.8, Nutrition.baseTargetKcal(1291.8, "MAINTAIN"), 0.01)
        // Through the engine (rounded Int targets): male anchor profile.
        assertEquals(3135, computed(profile(goal = "CUT")).targetKcal)
        assertEquals(3935, computed(profile(goal = "BULK")).targetKcal)
        assertEquals(3635, computed(profile(goal = "MAINTAIN")).targetKcal)
        // Through the engine: female anchor profile (45 kg, SEDENTARY).
        val female = { goal: String -> computed(profile(sex = "FEMALE", birthYear = 1996, heightCm = 150.0, activity = "SEDENTARY", goal = goal), weightKg = 45.0) }
        assertEquals(792, female("CUT").targetKcal) // 1291.8-500 = 791.8 -> 792.
        assertEquals(1592, female("BULK").targetKcal) // 1291.8+300 = 1591.8 -> 1592.
        assertEquals(1292, female("MAINTAIN").targetKcal) // 1291.8 -> 1292.
        // The CUT female target (792) sits below the floor (1200): reported,
        // not clamped — same rule D1 proved; repeated here as the goal-table
        // floor row.
        assertTrue(female("CUT").belowFloor)
        assertEquals(1200, female("CUT").recommendedFloorKcal)
    }

    // ------------------------------------------------------------------
    // TABLE F — macros (Nutrition.macros, direct, explicit targets).
    // Source: domain/Nutrition.kt macros (main): protein = per-kg * weight
    // (CUT 2.0 / BULK 1.8 / else 1.6 g/kg), fat = 25% of kcal / 9,
    // carbs = (kcal - protein*4 - fat*9) / 4, coerced to >= 0.
    // Each row recomputed with python3; e.g. (3135, 141.4, CUT):
    // protein 2.0*141.4 = 282.8; fat 3135*0.25/9 = 87.08;
    // carbs (3135 - 282.8*4 - 87.08*9)/4 = 305.01.
    // NOTE the D1 number 305.04 is NOT a disagreement: D1's macros came
    // from dailyTargets, whose unrounded target is 3135.14, giving
    // (3135.14 - 1131.2 - 783.78)/4 = 305.04. Same formula, different input.
    // ------------------------------------------------------------------
    @Test fun macroTable() {
        data class Row(val target: Double, val w: Double, val goal: String, val p: Double, val f: Double, val c: Double, val why: String)
        val rows = listOf(
            Row(3135.0, 141.4, "CUT", 282.8, 87.08, 305.01, "male anchor, explicit target 3135"),
            Row(3935.0, 141.4, "BULK", 254.52, 109.31, 483.29, "male anchor BULK: protein 1.8/kg"),
            Row(3635.0, 141.4, "MAINTAIN", 226.24, 100.97, 455.32, "male anchor MAINTAIN: protein 1.6/kg"),
            Row(792.0, 45.0, "CUT", 90.0, 22.0, 58.5, "female anchor CUT: 2.0*45, fat 792*.25/9"),
            Row(2000.0, 70.0, "MAINTAIN", 112.0, 55.56, 263.0, "round reference: 1.6*70, fat 55.56"),
            // Carbs floor: protein alone (200g * 4 = 800 kcal) already exceeds
            // the 100 kcal target, so carbs coerce to 0 instead of going negative.
            Row(100.0, 100.0, "CUT", 200.0, 2.78, 0.0, "tiny target: carbs floored at 0"),
        )
        for (r in rows) {
            val m = Nutrition.macros(r.target, r.w, r.goal)
            assertEquals("protein ${r.why}", r.p, m.proteinG, 0.01)
            assertEquals("fat ${r.why}", r.f, m.fatG, 0.01)
            assertEquals("carbs ${r.why}", r.c, m.carbsG, 0.01)
        }
        // Spot-check the unrounded-target subtlety through the engine: the
        // D1 male CUT macros derive from 3135.1375, not 3135.
        val r = computed()
        assertEquals(282.8, r.macros.proteinG, 0.01)
        assertEquals(87.09, r.macros.fatG, 0.01)
        assertEquals(305.04, r.macros.carbsG, 0.01)
    }

    // ------------------------------------------------------------------
    // TABLE G — main's tolerant Nutrition fallbacks, DOCUMENTED not adopted.
    // Already asserted in PR #74's CalorieEngineTest.tolerantFallbacksFromMainAreKept
    // (L158-166); repeated here as one table so the suite states the whole
    // contract in one place. The engine validates BEFORE calling Nutrition,
    // so dailyTargets rejects unknown activity/goal with Missing — only a
    // direct Nutrition call (e.g. AppViewModel today) sees the fallback.
    // Source: domain/Nutrition.kt on main (else -> 1.375; else -> tdee).
    // ------------------------------------------------------------------
    @Test fun mainTolerantFallbacksDocumented() {
        assertEquals(1.375, Nutrition.activityFactor(""), 0.0)
        assertEquals(1.375, Nutrition.activityFactor("UNKNOWN"), 0.0)
        assertEquals(2000.0, Nutrition.baseTargetKcal(2000.0, "CUTT"), 0.0)
        assertEquals(1.0, Nutrition.activityFactor("NONE"), 0.0)
        val missing = CalorieEngine.dailyTargets(profile(activity = "UNKNOWN"), 141.4, currentYear = 2026)
        assertEquals(setOf(MissingInput.ACTIVITY), (missing as TargetResult.Missing).reasons)
    }
}
