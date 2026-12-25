# Spec — #240: برنامج أسبوعي محفوظ تشغّل منه التمرينة

## Problem
جلسة الجيم وتسجيل المجموعات موجودين (`GymRepository`، `ui/GymWorkoutScreen.kt`)، لكن مفيش برنامج محفوظ: كل تمرينة بتتبني كل مرة من الأول، والمستخدم بيكتب اسم كل تمرين من الصفر في كل مجموعة. مفيش جدول برنامج في المخطط (الإصدار 6)، فمفيش حاجة تتحفظ.

## Outcome
برنامج أسبوعي محفوظ على الجهاز: لكل يوم في الأسبوع قائمة تمارين مرتّبة، وتشغيل التمرينة من يوم بيعمل جلسة مربوطة باليوم ده، والشاشة بتعرض تمارينه بنفس الترتيب — كله أوفلاين.

## Non-goals
- دورات A/B أو أكتر من برنامج متوازي: يوم أسبوع ثابت واحد، زي ما الـissue اقترح لحل السؤال المفتوح. التوسيع شريحة لوحدها.
- ربط التمرين بكتالوج `exercise`: البرنامج بيحفظ الاسم الحر اللي الجلسة بتستخدمه أصلاً، عشان المجموعات تتسجل على نفس الاسم من غير تحويل.
- اقتراح أوزان أو عدّات من البرنامج: البرنامج ترتيب تمارين بس.

## Acceptance criteria
1. جدول `workout_program_item` (`weekday`, `position`, `exerciseName`) وعمود `programWeekday` اختياري على `gym_sessions`، مع `MIGRATION_6_7` حقيقية و`app/schemas/com.mohammad.sport.data.AppDb/7.json` مصدّر من البناء نفسه.
2. برنامج فيه يومين وتمارين مرتّبة بيرجع بنفس الترتيب، واليوم الفاضي بيرجع قائمة فاضية مش استثناء: `programDayKeepsOrderAndEmptyDayIsNotAnError`.
3. تشغيل تمرينة من يوم برنامج بيعمل جلسة فيها نفس التمارين بنفس الترتيب، والمجموعات تتسجل عليها: `startFromProgramCarriesTheOrderedExercisesAndAcceptsSets`.
4. ميجريشن 6→7: صفوف الجلسات القديمة بتفضل موجودة، والناتج مطابق للملف المصدَّر: `migration6To7KeepsSessionsAndMatchesTheExportedSchema`.
5. الشاشة بتعرض برنامج اليوم وبتشغّل منه، والسكرين-شوت في الإيفيدنس (`gym-session` من جولة الشاشات).
6. `android run: <run id>` أخضر + عدّاد تستات + أسماء التستات الجديدة في الإيفيدنس.

## Evidence
`android run: <run id> · job build · <tests> tests, <failures> failures · <conclusion>` — أحمر قبل التنفيذ في رن الاختبار، وأخضر بعده. والسكرين-شوت من الـartifact بتاع جولة الشاشات.

## Rollback
رجوع `GymSessions.kt` و`GymDaos.kt` و`AppDb.kt` و`GymRepository.kt` و`AppRepositories.kt` و`AppViewModel.kt` و`GymWorkoutScreen.kt` و`7.json` لـ`main`. الجدول الجديد والعمود الجديد مش بيلمسوا صف موجود، فمفيش بيانات بتضيع لو رجع الكود من غير الميجريشن.

## Shipped
(يتكتب بعد الدمج)
