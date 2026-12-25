# Plan — #241

## Files (8 ≤ 15)
1. `domain/StrengthTrends.kt` — `OneRmSummary`، `oneRmSummaries`، `oneRmLine`، `directionLabel` (عرض بس، الحساب موجود).
2. `ui/ProgressScreen.kt` — كارت «تقدير 1RM» في آخر الشاشة: سطر لكل تمرين، وحالة فاضية لما مفيش تقديرات.
3. `ui/AppViewModel.kt` — `oneRmSummaries()` بيحوّل جلسات الجيم المحفوظة لـ`GymSetPoint` ويستدعي التحليل.
4. `app/src/test/java/com/mohammad/sport/domain/StrengthTrendsOneRepMaxTest.kt` — تست لكل معيار.
5. `app/src/androidTest/java/com/mohammad/sport/ScreenTourTest.kt` — سكرول لكارت 1RM ولقطة `progress-one-rm` (لقطة زيادة، مش شاشة جديدة، فبوابة الـ22 ما بتتأثرش).
6. `docs/work/241/spec.md`, `docs/work/241/plan.md`, `team/log.md`.

## Order
1. الـspec والـplan.
2. الاختبار الفاشل + تعريفات بس في `StrengthTrends` (بترجع فاضي/نص فاضي، مش `TODO()`)، عشان التست يقع على القيمة مش على الكومبايلر.
3. التنفيذ: الدوال الحقيقية، الشاشة، الـViewModel، ولقطة الجولة.
4. الرن الأخضر، لقطة `progress-one-rm`، ثم الـPR.

## Test per criterion
- 1 → `oneRmLineUsesWesternDigitsAndArabicLabels` (وجود «116.7» و«كجم» وغياب أي رقم عربي-هندي).
- 2 → `oneRmBestIsTheHighestNotTheLast` (٣ مجموعات، الأخيرة مش الأعلى).
- 3 → `noEstimateForBodyweightOrLongSets`.
- 4 → `directionLabelsAreArabic` (الأربع حالات).
- 5 → لقطة `progress-one-rm` في artifact جولة الشاشات.
- 6 → عدّاد التستات في رن `android`.

## Risks
- جولة الشاشات: الكارت في آخر شاشة التقدم، فمش بيزحزح أي عنصر بتتحقق منه الجولة؛ اللقطة الجديدة بتيجي بعد `performScrollTo` على تاج الكارت.
- الصياغة: الأرقام غربية زي باقي الشاشات، والتسميات عربية — تست على النص نفسه مش على الـComposable.
- مفيش تغيير في الـdomain analysis، فمفيش خطر على `StrengthTrendsTest` الموجود.
