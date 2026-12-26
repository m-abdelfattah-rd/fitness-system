# Spec — #243: CSV بيغطي نفس بيانات المستخدم اللي في JSON

## Problem
`data/CsvExport.kt` بيطلّع ملفين بس: `meals.csv` و`weights.csv`. باقي اللي المستخدم بيسجّله — مجموعات الجيم، والصيام، والماء — موجود في نسخة JSON (الجداول الخام في `BackupFile.tables` من schema 4) بس مالوش CSV، فاللي بياخد الملفات على Excel مش شايفهم. (اتحقّق يوم 26 ديسمبر 2026 على main بعد #267: `CsvExport.bundle` بيرجّع مفتاحين، و`BackupFile.tables` فيه كل جدول خام.)

## Outcome
`CsvExport.bundle` بيرجّع ملف لكل مجموعة بيانات من اللي المستخدم بيسجّلها: `meals.csv`، `weights.csv`، `gym_sets.csv`، `fasting.csv`، `water.csv` — كلهم بنفس الـBOM والهيدر اللاتيني والتهريب الحالي، وبيتفتحوا في Excel من غير ما يبوّظوا العربي.

## Non-goals
- تغيير صيغة JSON أو `BackupFile`: الـCSV بيقرا من اللي موجود.
- أعمدة لكل حقل في الداتابيز: بنطلّع الأعمدة المفهومة للمستخدم، مش أسماء الأعمدة الداخلية زي ما هي.
- تصدير `daily_wellness` أو الجداول اللي مالهاش علاقة ببيانات المستخدم اليومية: شرائح لوحدها لو احتاجها صاحب المنتج.

## Acceptance criteria
1. `bundle` بيرجّع المفاتيح الخمسة على الأقل: `bundleHasAFileForEveryDataSet`.
2. كل ملف بيبدأ بـBOM وهيدر لاتيني، وصف واحد في الجدول بيظهر في ملفه بالقيم الصح: `gymSetRowCarriesSessionExerciseAndNumbers` و`fastingAndWaterRowsCarryTheirValues`.
3. الجدول الفاضي بيطلّع هيدر بس (من غير صفوف فاضية): `emptyTablesProduceHeaderOnly`.
4. القيم اللي فيها فاصلة أو علامة تنصيص بتتهرّب بنفس `escape` الحالي: `rawValuesAreEscapedLikeTheRest`.
5. `android run: <run id>` أخضر + عدّاد تستات + أسماء التستات الجديدة في الإيفيدنس.

## Evidence
`android run: <run id> · job build · <tests> tests, <failures> failures · <conclusion>` — أحمر قبل التنفيذ وأخضر بعده.

## Rollback
رجوع `data/CsvExport.kt` و`app/src/test/java/com/mohammad/sport/CsvExportTest.kt` لـ`main`. مفيش تغيير في الداتابيز ولا في صيغة أي ملف محفوظ، ومفيش بيانات بتتأثر.

## Shipped
(يتكتب بعد الدمج)
