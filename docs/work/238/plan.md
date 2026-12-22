# Plan — #238

## Files (≤15)
1. `data/Backup.kt` — `SettingsDto`, حقل `settings` على `BackupFile`، تطبيقه بعد نجاح الـtransaction في `restore`، وباراميتر في `build`.
2. `data/SettingsStore.kt` — `snapshot()` و`replaceWith()`.
3. `data/repo/AppRepositories.kt` — `SettingsStore.get(...)`، التصدير، والاستعادة.
4. `app/src/test/.../BackupSettingsTest.kt` — اختبار السلوك + اختبار وجود الحقول في النص.
5. `docs/work/238/spec.md`, `docs/work/238/plan.md` — السلسلة.

## Order
1. الاختبار الفاشل (`settingsSurviveBackupAndRestore`) → أحمر.
2. `SettingsStore` ثم `Backup` ثم `AppRepositories` → أخضر.
3. اختبار وجود الحقول في النص.

## Test per criterion
- 1 → `settingsSurviveBackupAndRestore` (الملف بيحمل القيم فعليًا).
- 2 → نفس الاختبار (القيم رجعت بعد الاستعادة).
- 3 → `exportedBackupCarriesTheSettingFields`.
- 4 → نفس اختبار السلوك مع نسخة من غير `settings` (schema 4 قديم) — التغطية الحالية: `BackupAllTablesTest` و`UsualMealTest` على صيغة 4.

## Risks
- `backupFormatVersion` لو اترفع: `BackupAllTablesTest.kt:40` و`UsualMealTest.kt:92` بيثبتوا 4، ورفعه بيخلي APK أقدم يرفض الملف → مننا مرفعناهوش.
- الـsingleton بتاع `SettingsStore` في Robolectric: الاختبار بيظبط القيم بنفسه فمش معتمد على حالة سابقة.
