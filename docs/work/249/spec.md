# Spec — audit fixes (#249)

Source: muse-1 full audit PR #248 (wiring F1, pages/navigation, ui-ux chips).

Acceptance:
1. Day totals in Today/Dashboard/Diary/Goals include recipe-meal stored snapshot values via CalorieEngine.dayTotals (same engine as assistant/dayNutrition); recipe row shows stored kcal and «وصفة محفوظة», not «صنف محذوف»/0.
2. Unknown tab resolves to Today; Backup is an explicit branch only.
3. System Back returns sub-screens to parent tab; only Today exits.
4. Assistant chips wrap (FlowRow), none hidden off-screen.
5. Unit tests for 1-3; android CI green.
