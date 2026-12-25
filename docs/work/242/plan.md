# Plan — #242

## Files (13 ≤ 15)
1. `ui/TodayStateBuilder.kt` — `buildTodayState(...)`: نفس حساب `rememberTodayState` بالحرف (هدف من `Nutrition`، سعرات كل صنف من خريطة الأكل، ميل الوزن والاقتراح الأسبوعي) في دالة واحدة pure.
2. `ui/Screens.kt` — `rememberTodayState` بينادي `buildTodayState` بدل ما يكرّر الحساب.
3. `ui/AppViewModel.kt` — `refreshTodayWidget()` بينادي `TodayWidget().updateAll` بعد مسارات تسجيل/مسح/تعديل الوجبة.
4. `widget/TodayWidgetModel.kt` — نموذج الويدجت (`remainingLine`، `mealsLine`، `remainingKcal`، `mealsLogged`، `hasData`) و`from(state)`.
5. `widget/TodayWidget.kt` — `GlanceAppWidget` + `GlanceAppWidgetReceiver`، وقراءة الحالة من `AppRepository` للـcontext.
6. `app/build.gradle.kts` — تبعية `androidx.glance:glance-appwidget`.
7. `app/src/main/AndroidManifest.xml` — receiver الويدجت.
8. `app/src/main/res/xml/today_widget_info.xml` — مقاس الخلايا و`updatePeriodMillis=0`.
9. `app/src/main/res/values/strings.xml` — اسم الويدجت ووصفه في قائمة الويدجتات (المشروع ما كانش فيه strings.xml؛ النصوص اللي جوه الواجهة تفضل في الكوتلن زي باقي الشاشات).
10. `app/src/test/java/com/mohammad/sport/widget/TodayWidgetStateTest.kt` — الاختبارات الخمسة.
11. `docs/work/242/spec.md`, `docs/work/242/plan.md`.
12. `team/log.md`.

## Order
1. الـspec والـplan.
2. الاختبار + تعريفات فاضية (`TodayWidgetModel` بيرجّع نص فاضي، و`buildTodayState` بيرجّع `TodayState` أصفار) عشان يتكومبايل والتست يقع على القيمة مش على الكومبايلر. رن أحمر هنا.
3. التنفيذ: `buildTodayState` الحقيقي، وربط `Screens.kt` بيه، ثم النموذج والويدجت والتحديث.
4. الرن الأخضر، ورندر الويدجت، ثم الـPR.

## Test per criterion
- 1 → `remainingIsTargetMinusConsumed` (هدف 2000 ومسجّل 1290 ⇒ «فاضل 710 سعرة»).
- 2 → `overTargetShowsTheOvershootNotZero` (مسجّل 2200 ⇒ «تجاوزت 200 سعرة»، مش صفر ولا سالب).
- 3 → `mealCountUsesArabicPluralsAndWesternDigits` (0/1/2/5/11 وكلهم أرقام لاتينية).
- 4 → `noDataPromptWhenThereIsNoProfileOrWeight`.
- 5 → `builderIsTheSharedCalculation` (وجبتين وأكلين ⇒ نفس السعرات المسجّلة وأسماء الأصناف).
- 6 → مش تست وحدة: النداء في `AppViewModel` بيتشاف في الكود، والرن الأخضر بيثبت إنه بيتكومبايل؛ مفيش اختبار وحدة للـ`updateAll` نفسه لأنه محتاج مضيف ويدجت حقيقي.
- 7 → `NetworkPolicyTest` الموجود.
- 8 → رندر الويدجت في الإيفيدنس + عدّاد التستات.

## Risks
- Glance بيضيف تبعية جديدة: أول بناء بعدها بينزّل الـartifact، فممكن أول رن يطول شوية.
- `updateAll` من غير ويدجت مضاف على الشاشة الرئيسية بيبقى no-op، فمش بيتحط في أي مسار حرج للبيانات.
- رندر الويدجت: Glance بيعمل RemoteViews، فطريقة اللقطة مختلفة عن باقي الشاشات. لو ما اتوصلناش لصورة حقيقية، الـPR بيقول ده صريح بدل ما يحط صورة مش من الويدجت.
- الـRTL: النص العربي جوه Glance محتاج اتجاه نص صريح؛ بيتحط في الـ`TextStyle` ويتشاف في الصورة.
