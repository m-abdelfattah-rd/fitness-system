---
name: swarm-add-screen
description: استخدمها لما تضيف شاشة Compose جديدة أو تعدّل شاشة موجودة. نطاق muse-1 فقط.
version: 1.0.0
owner: muse-1
---

# add-screen — إضافة شاشة

## قبل الكود
1. اقرأ: `team/skills/arabic-rtl-mobile` · `.github/skills/ui/android-ui-engineering` · `.github/skills/ui/android-state-management` · `.github/skills/ui/android-edge-to-edge-predictive-back`.
2. حدّد: مدخل الشاشة، مخرجها (حدث/بيانات)، وحالتها (فاضي/تحميل/خطأ/بيانات).
3. شاشة = ملف واحد في `ui/screens/<Name>Screen.kt` + ViewModel أو state holder + مدخل في التنقّل.

## الخطوات
1. `scope-check` — لازم `SCOPE OK`.
2. اكتب الحالة كـ`data class` واحدة (`sealed interface` للأحداث). مفيش حالة موزّعة على أكتر من `mutableStateOf` بلا سبب.
3. النصوص كلها في `res/values/strings.xml` و`res/values-ar/strings.xml`. ممنوع نص عربي مكتوب جوه الكود.
4. الأرقام العربية/المشرقية: كل حقل رقمي يعدّي على محلّل واحد مشترك. ممنوع `toDoubleOrNull` مباشر على إدخال المستخدم.
5. RTL: `Modifier.start/end` مش `left/right`؛ اختبر الشاشة في الاتجاهين.
6. إتاحة: `contentDescription` لكل أيقونة/صورة، وحد أدنى للمس 48dp.
7. اختبار: `@Test` لمنطق الـstate + لقطة Roborazzi للشاشة في حالتين على الأقل.
8. `assembleDebug` ثم PR (مهارة `write-pr`).

## معيار القبول
- [ ] الشاشة في التنقّل وبتفتح من مسار حقيقي
- [ ] الحالات الأربع موجودة
- [ ] 0 نص عربي في الكود
- [ ] لقطتان على الأقل في الـartifact
- [ ] `SCOPE OK` + CI أخضر

## ممنوعات
- تعديل `data/` أو `domain/` أو `AndroidManifest.xml` (دي مش نطاقك — `handoff`).
- مكتبة UI تحتاج Play Services.
- نص إنجليزي ثابت في الكود.
