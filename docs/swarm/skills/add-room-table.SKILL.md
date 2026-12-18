---
name: swarm-add-room-table
description: استخدمها لأي جدول أو عمود أو migration في Room. نطاق muse-2 فقط. ممنوع ترقية إصدار بلا اختبار ترحيل.
version: 1.0.0
owner: muse-2
---

# add-room-table — جدول/عمود/migration

## قبل الكود
1. اقرأ: `.github/skills/data/android-room-database` · `team/skills/testing-setup` · `app/schemas/` آخر إصدار.
2. اكتب التصميم في سطرين: الجدول، الأعمدة، المفتاح، الفهارس، وعلاقته بالجداول الموجودة.

## الخطوات
1. `scope-check` — `data/` و`domain/` و`app/schemas/` بس.
2. زوّد `version` بـ1 في `AppDb`. أضف `MIGRATION_<n>_<n+1>` صريحة. **ممنوع** `fallbackToDestructiveMigration`.
3. الأعمدة الجديدة `nullable` أو بقيَم افتراضية — ممنوع عمود `NOT NULL` بلا default على جدول فيه بيانات.
4. أضف `@Index` على كل عمود بتفلتر أو تربط بيه.
5. سجّل `schema` المُصدَّر في `app/schemas/` (الملف JSON جزء من الـPR) واحسب SHA-256 له.
6. اختبار `MigrationTest` على بيانات فعلية: أنشئ بيانات على الإصدار القديم، رحّل، وقارن **مجاميع قبل/بعد** (سعرات اليوم، عدد الصفوف).
7. لو التغيير بيلمس `foods_ar.json`: تحقق 235 صف نشط، معرّفات فريدة، ومجاميع الوجبات التاريخية ما اتغيرتش.
8. `:app:testDebugUnitTest` ثم PR.

## معيار القبول
- [ ] schema hash في وصف PR
- [ ] اختبار migration ناجح بمجاميع متطابقة
- [ ] 0 صف بيانات ضايع
- [ ] CI أخضر
- [ ] `SCOPE OK`

## ممنوعات
- ترقية إصدار بلا migration.
- تعديل ملفات `ui/`.
- حذف عمود من غير خطة قراءة للبيانات القديمة.
- تعطيل اختبار ترحيل قديم.
