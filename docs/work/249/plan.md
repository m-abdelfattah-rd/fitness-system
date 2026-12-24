# Plan — #249

Surfaces: ui/Screens.kt, ui/AssistantScreen.kt, test ui/AuditFixesTest.kt, docs/work/249/.
Pure helpers resolveTab/parentTab/dayTotalsFor/mealRowKcal/mealRowName; replace both duplicated totals loops; BackHandler in AppHome; LazyRow->FlowRow.
Risks: stored-column entries now total from stored values (CalorieEngine rule, matches assistant); Roborazzi record mode re-records assistant baseline; inner non-tab states back to parent tab.
