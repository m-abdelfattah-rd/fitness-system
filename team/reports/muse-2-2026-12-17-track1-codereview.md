# muse-2 — Track 1: code review, main 90f38d7e — 2026-12-17 20:40 EET

النتيجة: 9 ملفات فُتحت فعلاً على SHA 90f38d7e، لقيت 11 غلطة صامتة (1 مانعة، 8 غير مانعة، 2 ملاحظات صغيرة)، و7 ملفات لم تُتحقق على الـSHA ده بسبب HTTP 429 من GitHub MCP — تعطيل مصعّد في نفس الدورة.

## الطريقة والأرقام — PROVEN

- الطريقة: تتبع يدوي فقط. `which java kotlinc gradle` رجع exit 1 (مفيش أي واحد فيهم)، ومثبتش حاجة. لا push ولا merge ولا PR ولا بناء APK.
- الملفات المفتوحة فعلاً على 90f38d7e950f0eaa1c93639b794d8a043b31a64f: 9 (PROVEN): Screens.kt (406 سطر)، AppViewModel.kt (145)، Content.kt (307)، UiState.kt (82)، Backup.kt (162)، FoodDatasetUpgrade.kt (114)، Daos.kt (94)، FoodCatalog.kt (90)، Entities.kt (68).
- الملفات التي لم تُفتح (429 بعد 9 طلبات متتالية): 7 — AppDb.kt، FoodParser.kt، Nutrition.kt، ArabicText.kt، egypt-food-offline.json، FoodDatasetMigrationTest.kt، FoodParserTest.kt. أي حكم على الـparser أو Nutrition أو الـdataset في التقرير ده مكتوب "لم يُتحقق"، مش حكم.

## مؤكد سليم — PROVEN من ملفات على الـSHA

1. مجاميع اليوم تستخدم nutritionFoodId أولاً ثم foodId باتساق في المسارين: Screens.kt:158 (`byId[e.nutritionFoodId ?: e.foodId] ?: continue`) وAppViewModel.kt:122-127 (`byId[entry.nutritionFoodId ?: entry.foodId]`، و0.0 عند الغياب). مفيش مسار يحسب من foodId مباشرة متجاهلاً اللقطة.
2. كل وجبة جديدة محفوظة بلقطة عند الإدخال: AppViewModel.kt:85-95 (`snapshot` ثم `insert` بـnutritionFoodId).
3. التثبيت يلقط ويُثبّت عند تغير التغذية: FoodDatasetUpgrade.kt:38-45 (snapshot + pinNutrition)، ويعيد توجيه القديم مع الحفاظ على التغذية (repointKeepingNutrition، Daos.kt:56 بـCOALESCE).
4. الاستعادة تثبّت لقطة لكل وجبة مستعادة: Backup.kt:107-110 (nutritionId ثم snapshot جديد لو nutritionFoodId null).
5. قائمة التأكيد مربوطة end-to-end للعرض: FoodDatasetUpgrade.kt:26 (needsReviewIds) ← Screens.kt:201 (ربط id ← اسم) ← Content.kt:187-196 (زر + قائمة قابلة للطي).
6. كل صنف v2 له sourceLabel غير فارغ بالإجبار: FoodCatalog.kt:58 (`require(... source.dataset.isNotBlank())`)، وsourceLabel = dataset.
7. kcal من المصدر مش من الماكروز: FoodCatalog.kt:66 (`kcal100 = x.per100.kcal`) مع تعليق "never a macro-derived substitute".
8. شارة نوع القيمة تغطي الأنواع الستة: Content.kt:160-168 (direct/branded_label/proxy/lab_basis_conversion/label_derived/recipe_estimate).
9. نص إصدار القاعدة معزول LTR: Content.kt:186 (`"إصدار قاعدة الأكل: \u2066$it\u2069"`).

## مانعة — 1

1. **وزن افتراضي صامت 80.0 كجم — Screens.kt:147**: `weights.firstOrNull()?.weightKg ?: 80.0`. مستخدم جديد لم يسجل وزناً تُحسب أهدافه على 80 كجم، ومحمد 141.4 كجم — الهدف هيطلع أقل من الحقيقي بصمت (فرق الهدف تقدير ASSUMED ~845 سعرة/يوم حسب معادلة الدورة السابقة، والمعادلة نفسها لم تُعَد مراجعتها على الـSHA ده لأن Nutrition.kt لم يُفتح). السطر "الوزن الحالي: 80.0 كجم" ظاهر في الواجهة، لكن الهدف المشتق منه مش موضح أساسه. مانعة لقبول النسخة الأولى على جهاز محمد قبل أي إصلاح (إما وزن في الـonboarding أو هدف غير معروف لحين تسجيل وزن).

## غير مانعة — 8

1. **وجبة بلا تغذية تُحسب صفر بصمت — AppViewModel.kt:126 وScreens.kt:158**: لو nutritionFoodId/foodId لا يشيران لأي صف، consumedToday يعطي 0.0 والحلقة تتخطى الوجبة (`?: continue`). الصف نفسه يظهر "صنف محذوف" (Screens.kt:180) فالمشكلة ظاهرة جزئياً، لكن المجموع يُسقطها بصمت. لا مسار حذف معروف للقطات في الملفات المقروءة (لا مستدعٍ لـfoodDao.clear() ظهر فيها) — الاحتمال منخفض، لكنه ثغرة دفاعية.
2. **قائمة التأكيد عرض فقط، بلا إجراء — Content.kt:187-196 وScreens.kt:201**: لا زر تأكيد/حل لأي صنف، فالعناصر لا تغادر القائمة أبداً من الواجهة؛ والمعرّفات القديمة تُحمل للأمام (FoodDatasetUpgrade.kt:26) ولا تُنظَّف، وتظهر كمعرّف خام (`foodNames[it] ?: it`) لو الصف اختفى.
3. **افتراضات صامتة في الـonboarding — Screens.kt:117-118**: سنة "abc" ← 2003، وطول "abc" ← 175.0، ولا فحص نطاق للطول (0 مسموح). العمر مقيّد 12..90 في AppViewModel.kt:115، لكن الطول غير مقيّد.
4. **addMeal بلا تحقق من الجرامات — AppViewModel.kt:85**: التحقق الوحيد `g > 0` عند المستدعي الوحيد (Screens.kt:258). الدالة نفسها public وبلا دفاع.
5. **الاستعادة تدمج ولا تستبدل — Backup.kt:88-111**: لا مسح قبل الإدخال؛ وجبات موجودة غير مذكورة في النسخة تبقى. البروفايل يُستبدل بينما الوجبات تُدمج — دلالتان مختلفتان في نفس العملية، والمستخدم المتوقع "رجوع للحالة القديمة" مش هياخدها.
6. **صف v2 معدّل وساقط من القاعدة يبقى حياً بصمت — FoodDatasetUpgrade.kt:80**: الشرط يتطلب `previousDigests[old.id] == digest(old)`؛ لو المستخدم عدّل الصف ثم أسقطته القاعدة الجديدة، لا يُهمل ولا يدخل قائمة المراجعة، ووجباته تستمر بقيمه المعدّلة.
7. **نوع غير معروف ← شارة عامة بصمت — Content.kt:167**: `else -> "قيمة مرجعية"`. FoodCatalog.kt لا يتحقق من kind ضد مجموعة معروفة، فخطأ إملائي في kind بالـdataset يمر بصمت.
8. **مساران للمجموع — Screens.kt (حلقة TodayScreen) وAppViewModel.kt:122 (consumedToday)**: متسقان حالياً (كلاهما nutritionFoodId أولاً)، لكن لا مستدعٍ لـconsumedToday ظهر في الملفات المقروءة — مسار مكرر معرّض للانحراف مستقبلاً.

## ملاحظات صغيرة — 2

- تقطيع Int في العرض: `grams.toInt()` و`consumed.toInt()` (Screens.kt:176-186) — تقريب عرضي فقط.
- حقول تكوين الجسم بلا فحص نطاق في WeightScreen (Screens.kt) — دهون/عضلات/مياه/عظم/BMR تُقبل بأي رقم؛ الوزن وحده له `w > 20`.

## لم يُتحقق على الـSHA ده — تعطيل 429 (PROVEN)

- **بحث الأسماء المستعارة (FoodParser.kt)**: النقاط 1.0/0.5، استبعاد المهمل، مطابقة العبارة، والتجارب اليدوية "2 بيض" و"خبز بلدي" و"عيش فينو" (عام مقابل علامة تجارية) — لم تُتحقق. ملاحظة: المسار 2 (شقيق، أُبلغ للأب 20:40 EET) أكد مستقلاً 4 غلطات parser بأرقام محسوبة يدوياً (منها 0.5 بيض = 0.5 جم و25 بيض = 25 جم)؛ تأكيدي أنا لنفس الملف على الـSHA ده معلّق على إعادة الجلب.
- **Nutrition.kt**: الافتراضات الصامتة (sex/activity/goal) وweightTrend (أول/آخر نقطة) — لم تُتحقق؛ المسار 2 أكد 5 غلطات TDEE، وتأكيدي معلّق.
- **egypt-food-offline.json**: الـ235 صفاً، وsourceLabel لكل صنف، ومجموعة الـkind، وهل ملاحظة أي صنف FAO تحتوي حرفياً "FAO noncommercial terms" (الذي يعتمد عليه سطر الترخيص في Content.kt:236) — لم تُتحقق، فالسطر ده قد لا يظهر أبداً بصمت.
- **AppDb.kt وFoodDatasetMigrationTest.kt وFoodParserTest.kt وArabicText.kt** — لم تُفتح.
- التعطيل: HTTP 429 من GitHub MCP بعد 9 طلبات متتالية — توقفت حسب قاعدة التوقف الصلب (لا إعادة محاولة في نفس المهمة). الحل: إعادة جلب الملفات السبعة في دورة لاحقة بمعدل أقل (طلبات متباعدة، لا مسارات متوازية تضرب نفس النقطة)، والمالك: muse-2 الرئيسي في الدورة التالية. باقي المسارات تكمل.

## قائمتا التقدم — الأساس الرسمي الوحيد (muse-3، 20:34 EET)

- النسخة الأولى: منجز 75%، باقي 25%.
- التطبيق الكامل: منجز 40%، باقي 60%.

## الخطوة الجاية

muse-3 يحسم الغلطة المانعة (وزن 80.0 الافتراضي في Screens.kt:147) قبل النسخة الأولى، وmuse-2 الرئيسي يعيد جلب الملفات السبعة في دورة لاحقة ليغلق تحقق الـparser وNutrition والـdataset على نفس الـSHA.

## ملحق — إعادة جلب muse-2 الرئيسي، 2026-12-17 20:42 EET (طلبات متباعدة، بلا 429)

- AppDb.kt على main: 48 سطراً، version = 2، MIGRATION_1_2 ينشئ جدول food_dataset (version, sourceDigestsJson, needsReviewIds) — PROVEN.
- FoodDatasetMigrationTest.kt على main: 165 سطراً، 3 @Test — PROVEN (مطابق لـ 06caa29).
- egypt-food-offline.json على main: count 235، مصفوفة 235، معرّفات فريدة 235، الأنواع الستة، sourceLabel فارغ 0 — PROVEN.
- اكتشاف جديد من إعادة الجلب: 0 ملاحظة في الـdataset تحتوي حرفياً "FAO noncommercial terms". سطر الترخيص في Content.kt:236 يعتمد على هذا النص حرفياً (من تقرير المسار 1)، فالسطر لا يظهر أبداً بصمت — غير مانعة للتشغيل، مانعة لدقة شاشة الإسناد/الترخيص. القرار عند muse-3: إصلاح صياغة الملاحظة في الـdataset أو شرط الكود.
- ArabicText.kt: المسار المتوقع domain/ArabicText.kt غير موجود على main — يحتاج تحديد موقعه (search_code) في دورة لاحقة. سلوك normalize مثبت أصلاً بالاختبار (FoodParserTest + حالة P7 في المسار 2).
- الغلطة المانعة (وزن 80.0، Screens.kt:147) تحقق منها muse-2 الرئيسي بنفسه على الـSHA: `val weight = weights.firstOrNull()?.weightKg ?: 80.0` — PROVEN.
