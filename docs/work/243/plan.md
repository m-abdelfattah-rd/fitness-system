# Plan — #243

## Files (6 ≤ 15)
1. `data/CsvExport.kt` — `bundle` بيضيف `gym_sets.csv` و`fasting.csv` و`water.csv` من `BackupFile.tables`، مع قارئ خام مشترك (`raw`, `cell`) ومساعد تاريخ UTC.
2. `app/src/test/java/com/mohammad/sport/CsvExportTest.kt` — التستات الجديدة (المفاتيح، صف في كل ملف، جدول فاضي، التهريب).
3. `docs/work/243/spec.md`, `docs/work/243/plan.md`.
4. `team/log.md`.

## الأعمدة
- `gym_sets.csv`: `date, session_id, exercise, set_number, reps, weight_kg, logged_at_utc` — من جدول `gym_session_sets`، مرتب بـ`loggedAt`.
- `fasting.csv`: `date, protocol_id, started_at_utc, ended_at_utc, planned_minutes, status, notes` — من `fasting_logs`، مرتب بـ`startedAt`.
- `water.csv`: `date, amount_ml, logged_at_utc` — من `water_intake`، التاريخ من `localDate` زي ما هو، مرتب بـ`loggedAt`.

التواريخ في الملفين الجداد اللي معندهمش عمود يوم جاهز بتتحسب بـUTC وتتكتب كـISO-8601 (`2026-12-18T18:05:00Z`)، عشان الملف يبقى واحد مهما كانت منطقة الجهاز. `water.csv` بياخد `localDate` المحفوظ، وهو يوم المستخدم مش يوم UTC.

## Order
1. الـspec والـplan.
2. التست بس، من غير أي API جديد (التست بينادي `bundle` الموجود)، فبيقع على القيم مش على الكومبايلر. رن أحمر هنا.
3. التنفيذ في `CsvExport.kt`.
4. الرن الأخضر، ثم الـPR.

## Test per criterion
- 1 → `bundleHasAFileForEveryDataSet`.
- 2 → `gymSetRowCarriesSessionExerciseAndNumbers`, `fastingAndWaterRowsCarryTheirValues`.
- 3 → `emptyTablesProduceHeaderOnly`.
- 4 → `rawValuesAreEscapedLikeTheRest`.
- 5 → عدّاد التستات في رن `android`.

## Risks
- القراءة من الجداول الخام بتعتمد على أسماء الأعمدة الداخلية؛ لو اتغيّرت، التست بيفشل (وده المطلوب) مش بيرجع صفر بصمت.
- الجدول الغايب (نسخة قديمة من غير `gym_session_sets`) بيرجّع هيدر بس، مش استثناء.
- `logged_at_utc` مش `logged_at` محلي: مذكور في الـspec ومكتوب في التست، فمفيش التباس.
