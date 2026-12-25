# Plan — #240

## Files (12 ≤ 15)
1. `data/entity/GymSessions.kt` — `WorkoutProgramItemEntity`، و`programWeekday` على `GymSessionEntity`.
2. `data/entity/GymDaos.kt` — `WorkoutProgramDao` (`forDay`, `clearDay`, `insertAll`).
3. `data/AppDb.kt` — الإصدار 7، تسجيل الـentity والـdao، و`MIGRATION_6_7`.
4. `data/repo/GymRepository.kt` — `programDay`, `saveProgramDay`, `startFromProgram`، و`plannedExercises` في تفاصيل الجلسة.
5. `data/repo/AppRepositories.kt` — تمرير الثلاثة للـViewModel.
6. `ui/AppViewModel.kt` — نفس الثلاثة.
7. `ui/GymWorkoutScreen.kt` — كارت البرنامج: اختيار اليوم، التمارين بترتيبها، إضافة تمرين، وتشغيل التمرينة منه.
8. `app/schemas/com.mohammad.sport.data.AppDb/7.json` — من artifact `room-schemas` بتاع نفس الرن، مرفوع زي ما هو.
9. `app/src/test/java/com/mohammad/sport/data/WorkoutProgramTest.kt` — تست لكل معيار.
10. `docs/work/240/spec.md`, `docs/work/240/plan.md`, `team/log.md`.

## Order
1. الـspec والـplan (الكوميت ده).
2. الاختبار الفاشل: `WorkoutProgramTest` + تعريفات بس في `GymRepository` (`TODO()`) عشان الملف يتكومبايل ويقع على السلوك مش على الكومبايلر.
3. التنفيذ: الجدول والعمود والميجريشن والريبو والـViewModel والشاشة.
4. `7.json` من الـartifact، وبعده مراجعة الديف كله والـPR.

## Test per criterion
- 1 → `migration6To7KeepsSessionsAndMatchesTheExportedSchema` (Room بيتحقق من 7.json نفسه).
- 2 → `programDayKeepsOrderAndEmptyDayIsNotAnError`.
- 3 → `startFromProgramCarriesTheOrderedExercisesAndAcceptsSets`.
- 4 → نفس تست الميجريشن (الصف القديم لسه موجود بعد الترقية).
- 5 → سكرين-شوت `gym-session` من رن جولة الشاشات.
- 6 → عدّاد التستات في رن `android`.

## Risks
- الميجريشن: عمود جديد nullable + جدول جديد بس، فمفيش صف بيتغيّر؛ و`runMigrationsAndValidate` هو اللي بيثبت إن 7.json مطابق للكود.
- جولة الشاشات: الكارت الجديد بيزوّد طول شاشة الجيم، والجولة بتدور على `gym-start` و`gym-session-name` بالـtag مش بالإحداثيات، فالتست مش هيتكسر.
- البرنامج بيحفظ أسماء حرة زي الجلسة، فمفيش تحويل ولا كتالوج في النص.
