# Spec — #242: ويدجت Glance لكارت اليوم على الشاشة الرئيسية

## Problem
الشاشة الرئيسية للتطبيق بتعرض السعرات المتبقية وعدد الوجبات من `TodayState`، بس المستخدم لازم يفتح التطبيق عشان يشوفهم. مفيش ويدجت: بحث الكود عن `glance` وعن `AppWidget` بيرجّع صفر ملفات في `app/src/main`، ومفيش receiver في المانيفست (اتحقّق يوم 26 ديسمبر 2026 على main بعد #265).

## Outcome
ويدجت واحد على الشاشة الرئيسية بيعرض السعرات المتبقية النهاردة وعدد الوجبات المسجّلة، من نفس `TodayState` اللي الشاشة بتقراه، أوفلاين بالكامل، وبيتحدّث لوحده بعد تسجيل وجبة.

## Non-goals
- ويدجتات تانية (ماء، صيام، تمرين): كل واحدة شريحة لوحدها زي ما الـissue قال.
- تفاعل من الويدجت نفسه (أزرار تسجيل سريعة): الشريحة دي عرض بس.
- إشعارات أو تحديث دوري بالشبكة: `updatePeriodMillis` بيفضل صفر، والتحديث بييجي من مسار التسجيل جوه التطبيق.
- اختيار أحجام متعددة أو ثيمات للويدجت: مقاس واحد (2x1 خلايا) هو اللي بيتصمّم ويختبر.

## Acceptance criteria
1. `TodayWidgetModel.from(state: TodayState)` بيحوّل حالة اليوم لنموذج الويدجت: السعرات المتبقية = الهدف ناقص المسجّل، وعدد الوجبات. الهدف نفسه مش بيتحسب هنا، بييجي من `buildTodayState` المشترك: `remainingIsTargetMinusConsumed`.
2. تجاوز الهدف بيبان كتجاوز مش صفر: `overTargetShowsTheOvershootNotZero`.
3. عدد الوجبات بصيغة عربية سليمة (صفر/واحدة/اتنين/جمع) وبأرقام غربية: `mealCountUsesArabicPluralsAndWesternDigits`.
4. من غير بروفايل أو وزن، النموذج بيقول للمستخدم يفتح التطبيق بدل ما يعرض أصفار كأنها بيانات: `noDataPromptWhenThereIsNoProfileOrWeight`.
5. الحساب المشترك واحد: `buildTodayState` هو اللي بيملأ `TodayState` للشاشة وللويدجت، والاختبار بيتأكد إن الوجبات والسعرات المسجّلة بتطلع منه صح: `builderIsTheSharedCalculation`.
6. الويدجت بيتحدّث بعد تسجيل وجبة: `AppViewModel` بينادي `TodayWidget().updateAll` بعد `addMeal` و`addUsualMeal` و`deleteMeal` و`updateMeal` و`logRecipeMeal`.
7. صفر شبكة: `NetworkPolicyTest` بيفضل أخضر (مفيش ملف جديد بيفتح اتصال).
8. رندر للويدجت في الإيفيدنس + `android run: <run id>` أخضر + عدّاد تستات.

## Evidence
`android run: <run id> · job build · <tests> tests, <failures> failures · <conclusion>` — أحمر قبل التنفيذ وأخضر بعده، وصورة الويدجت من الـartifact.

## Rollback
رجوع الملفات العشرة لـ`main` وحذف `widget/` و`res/xml/today_widget_info.xml`. مفيش تغيير في الداتابيز ولا في المخطط ولا في صيغة أي ملف محفوظ، فمفيش بيانات بتتأثر. الويدجت هيتشال من الشاشة الرئيسية لوحده بعد التحديث.

## Shipped
(يتكتب بعد الدمج)
