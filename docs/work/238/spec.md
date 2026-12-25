# Spec — #238: النسخة الاحتياطية تحمل إعدادات المستخدم

## Problem
`BackupFile` بيحمل كل جداول Room + الوجبات المعتادة، لكن إعدادات المستخدم (`SettingsStore` على DataStore) مش في النسخة. استعادة نسخة على تليفون جديد بترجّع الأكل والوزن وبتضيّع `showArabicNames` وإزاحات السنة الهجرية من غير ما تقول.

## Outcome
نسخة JSON واحدة بترجّع كل حاجة المستخدم ظبّطها: الصفوف والإعدادات.

## Non-goals
- مفاتيح DataStore التانية الخاصة بالبلوتوث (`BleDeviceStore`) — شريحة لوحدها لو اتطلبت.
- رفع رقم صيغة النسخة: الحقل اختياري، ورفع الرقم بيخلي أي APK أقدم يرفض الملف كله.

## Acceptance criteria
1. `BackupFile.settings` موجود، و`AppRepository.exportJson()` بيملّاه من `SettingsStore.snapshot()`.
2. الاستعادة بترجّع القيم: اختبار `settingsSurviveBackupAndRestore` (أحمر قبل الإصلاح).
3. الإعداد المتغيّر بيظهر في نص النسخة نفسها: `exportedBackupCarriesTheSettingFields`.
4. ملف نسخة قديم (من غير `settings`) بيتقرأ عادي، والإعدادات تفضل على قيمها الافتراضية.
5. `android run` أخضر + عدّاد تستات + أسماء التستات في بلوك الإيفيدنس.

## Evidence
`android run: <run id> · job build · <tests> tests, <failures> failures · <conclusion>`، وأحمر قبل الإصلاح في `android run: 51166912912 · 397 tests, 1 failures`.

## Rollback
`Backup.kt` و`SettingsStore.kt` و`AppRepositories.kt` رجوع لنسخة `main`؛ الحقل اختياري فمفيش ملف نسخة بيتأثر، ومفيش migration على قاعدة البيانات.

## Shipped
(يتكتب بعد الدمج)
