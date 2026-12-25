# Spec — #241: تقدير 1RM لكل تمرين من أفضل مجموعة

## Problem
الحساب موجود في الـdomain من قبل الشريحة دي: `StrengthTrends.estimatedOneRmKg` (Epley، بيساوي الوزن نفسه عند عدة واحدة، وبيرجع null بره 1..12 عدة أو لوزن <= 0)، وكل `ExerciseTrend` فيه `bestEstimatedOneRmKg` و`latestEstimatedOneRmKg` و`direction`، و`StrengthTrendsTest` بيغطيهم. اللي مش موجود إن المستخدم عمره ما شاف الرقم ده: مفيش شاشة بتعرضه، فالميزة موجودة في الكود وغايبة عن التطبيق.

فحص الحالة اتعمل يوم 25 ديسمبر 2026 على `main` بعد #240: البحث عن `oneRm` و`estimatedOneRm` و`StrengthTrends` في `app/src/main` بيرجّع الملف الوحيد `domain/StrengthTrends.kt`، ومفيش أي استخدام في `ui/`.

## Outcome
شاشة التقدم بتعرض لكل تمرين سجّلت فيه: أعلى تقدير 1RM، وآخر جلسة، والاتجاه — بتسميات عربية وأرقام غربية، أوفلاين، ومن نفس بيانات الجلسات المحفوظة.

## Non-goals
- تغيير المعادلة أو منطق الاتجاه في الـdomain (Epley موجود ومختبر؛ الشريحة دي عرض بس).
- رسم بياني لـ1RM مع الوقت: شريحة لوحدها.
- عرض 1RM جوه شاشة الجيم نفسها: مكانه شاشة التقدم.

## Acceptance criteria
1. `StrengthTrends.oneRmSummaries(trends)` بيرجّع التمارين اللي ليها تقدير بس، الأعلى تقدير الأول، و`StrengthTrends.oneRmLine(summary)` بيرجّع سطر عربي بأرقام غربية وبعدد عشري واحد على الأكثر: `oneRmLineUsesWesternDigitsAndArabicLabels`.
2. أعلى تقدير هو الأعلى مش آخر مجموعة: `oneRmBestIsTheHighestNotTheLast`.
3. مفيش تقدير لتمرين بوزن الجسم أو بعدد عدّات بره 1..12، والتمرين ده بيتشال من القايمة: `noEstimateForBodyweightOrLongSets`.
4. كلمات الاتجاه عربية للحالات الأربعة: `directionLabelsAreArabic`.
5. شاشة التقدم بتعرض القسم، وجولة الشاشات بتصوّره: لقطة `progress-one-rm` في artifact `screen-tour`.
6. `android run: <run id>` أخضر + عدّاد تستات + أسماء التستات الجديدة في الإيفيدنس.

## Evidence
`android run: <run id> · job build · <tests> tests, <failures> failures · <conclusion>` — أحمر قبل التنفيذ وأخضر بعده، ولقطة `progress-one-rm` من جولة الشاشات.

## Rollback
رجوع `StrengthTrends.kt` و`ProgressScreen.kt` و`AppViewModel.kt` و`ScreenTourTest.kt` لـ`main`. مفيش تغيير في الداتابيز ولا في صيغة أي ملف، فمفيش بيانات بتتأثر.

## Shipped
(يتكتب بعد الدمج)
