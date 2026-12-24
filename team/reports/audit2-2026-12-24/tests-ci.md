# تدقيق الاختبارات وCI والإصدار — fitness-system (لقطة main d1c766d7)

النطاق: لقطة محلية فقط `fitness-audit-2026-12-24/src` (175 ملفًا: 101 ملف Kotlin إنتاجي/16,868 سطرًا + AndroidManifest، و72 ملف اختبار/8,175 سطرًا، و`app/build.gradle.kts`). لا طلبات لمزوّد، ولم تُشغَّل الاختبارات. ملفات `.github/workflows` و`proguard-rules.pro` وملفات Gradle الجذرية و`app/schemas` والأصول غير موجودة في اللقطة، فأي حكم على CI الفعلي أو قواعد R8 محدود بما في `build.gradle.kts` وحده.

## الجرد بالأرقام

- **396 اختبار `@Test`** في 72 ملفًا، كلها unit/Robolectric تحت `app/src/test`؛ **صفر** ملف `androidTest` رغم وجود تبعياته (`build.gradle.kts:121-124`) و`testInstrumentationRunner` (`:41`).
- 37 ملفًا يستخدم Robolectric، و34 موضع `createComposeRule`، و17 ملفًا يبني Room in-memory. نحو 1,450 تأكيدًا (`assertEquals` وحده 855)؛ لا ملف اختبار بلا تأكيد أو تفاعل واجهة.
- التوزيع التقريبي: أكل/تغذية 103 اختبارات/16 ملفًا، domain متنوع 99/18، BLE ‏59/5، لقطات/render ‏55/6، UI/RTL ‏45/15، backup/settings ‏20/5، هجرات قاعدة بيانات 10/6.
- أكبر الملفات: `ScreenRendersTest` ‏24، `HagridWireTest` ‏21، `FoodParserTest` ‏19، `ScreenshotTest` ‏19، `WaterFastingTest` ‏14، `ScaleFramesTest` ‏13.
- لا `@Ignore` إطلاقًا. لا أداة تغطية (JaCoCo/Kover) في `build.gradle.kts`، فلا نسبة تغطية قابلة للقياس ولا بوابة عليها.

## النتائج

### عالٍ 1 — Roborazzi في وضع التسجيل دائمًا: اللقطات ليست بوابة انحدار بصري
`app/build.gradle.kts:91` يضبط `roborazzi.test.record=true` لكل مهام الاختبار بلا شرط بيئة/CI. توجد 21 استدعاءات `captureRoboImage` في 6 ملفات (منها `ScreenshotTest.kt:56` و`ScreenRendersTest.kt:69,93`) وصفر `verifyRoboImage`/مقارنة بصورة مرجعية. أي تغيير بصري — كسر RTL، قصّ نص، اختفاء chips — يُسجَّل فوق المرجع ويمر أخضر. الإصلاح: record محليًا فقط بعلم صريح، وverify في CI مع صور مرجعية ملتزمة.

### عالٍ 2 — طبقة BLE الحية كلها بلا اختبار
الاختبارات تغطي البروتوكول النقي جيدًا (HagridWire ‏21، ScaleFrames ‏13، ScaleWeightIntake ‏10، HeartRateFrames ‏7)، لكن صفر إشارة في الاختبارات إلى: `HagridScaleLink.kt` (676 سطرًا)، `BleScaleRepository.kt` (457)، `HuaweiWatchBleManager.kt` (324)، `BleSessionService.kt` (295)، `HrBleRepository.kt` (218)، `BleDevicePickerScreen.kt` (294)، `BleDeviceStore.kt` (69) — نحو 2,330 سطرًا تشمل إدارة الاتصال وإعادة المحاولة والخدمة الأمامية. هذا يتسق مع أن مطابقة قراءة الميزان الحية ما زالت بوابة قبول على الجهاز؛ أي انحدار اتصال لن يظهر إلا يدويًا.

### عالٍ 3 — بحث Open Food Facts الشبكي بلا اختبار مباشر
`OffSearchRepository.kt` (165 سطرًا) و`OffSearchDao.kt` (35) صفر إشارة في الاختبارات، رغم أنهما مسار الشبكة الوحيد المفعّل خلف INTERNET. المغطى هو التحويل/الترتيب النقي (`OffSearchTest` ‏7، `OffBarcodeTest` ‏3) وكاش البحث عبر `RepositoriesTest`. أخطاء HTTP/مهلة/إعادة محاولة/كتابة كاش عند فشل جزئي غير مختبرة.

### متوسط 4 — شاشات كاملة بلا أي اختبار render أو تفاعل
صفر إشارة إلى `RecipesScreen.kt` (404 أسطر)، `Exercises.kt` (341)، `GymWorkoutScreen.kt` (280)، `BulkFoodEdit.kt` (241)، `ProgressScreen.kt` (172)، `HuaweiImportScreen.kt` (115). و`AppViewModel.kt` (466 سطرًا) لا يُختبر إلا عابرًا في موضعين (`ScreenRendersTest.kt:361`، `MealEditTest.kt:141`) بلا اختبار حالة/تدفق مخصص. كيانات `data/entity/*` (19 ملفًا) أغلبها بلا إشارة مباشرة، لكنها تُمارَس ضمنيًا عبر الهجرات والـbackup الشامل، فخطورتها أقل.

### متوسط 5 — أرضية scoreboard الأكل رخوة وقديمة الوصف
`FoodScoreboardTest.kt:106` يضبط `FLOOR = 81.0` على 60 استعلامًا، والتعليق (`:14-17`) يصف كتالوج 235 صفًا وفجوات (حواوشي/رز بشعرية/كفتة) بينما «رز بشعرية» موجود في الـfixture نفسه (`:31`). أرضية 81 تسمح بهبوط كبير صامت قبل أن يحمرّ الاختبار، خلاف قاعدة الـratchet (الأرضية = الرقم الحقيقي الحالي). يلزم التحقق حيًا من الرقم الحالي ورفع الأرضية إليه في نفس PR أي تحسين.

### متوسط 6 — إصدار release: توقيع صامت الغياب ونسخة ثابتة قديمة
- `versionName = "0.1.0"` ثابت (`build.gradle.kts:40`) و`versionCode` من متغير بيئة بسقوط صامت إلى 1 (`:39`): بناءان مختلفان قد يحملان نفس الهوية، والتثبيت فوق نسخة أحدث قد يُرفض أو يلتبس.
- التوقيع مشروط بوجود `KEYSTORE_PATH` (`:44-72`)؛ غيابه ينتج release غير موقّع (أو موقّع debug) دون أي فشل صريح — خطر نشر نسخة لا تُثبَّت فوق الموقّعة.
- R8 مفعّل مع shrink (`:64-65`) وarm64 فقط مع مخرج smoke ‏x86_64 (`:59-62`) — جيد — لكن `proguard-rules.pro` غير موجود في اللقطة، فلا يمكن التحقق من keeps لـkotlinx-serialization/Room/ML Kit؛ الانحدار هنا لا يظهر إلا في release على الجهاز.
- `android:allowBackup="true"` في المانيفست بلا `dataExtractionRules` ظاهر في اللقطة: نسخ نظام أندرويد قد ينقل قاعدة البيانات خارج مسار الـbackup المُدار.

### متوسط 7 — اختبار OCR يتخطى نفسه بصمت
`WeightReportOcrTest.kt:108` يستخدم `assumeTrue` على fixture PNG؛ غياب الملف (وهو غير موجود في اللقطة) يجعل الاختبار skipped أخضر، فلا أحد يلاحظ أن مسار الصورة الحقيقي غير مُمارَس. البارسر النصي نفسه مغطى جيدًا (6 اختبارات).

### منخفض 8 — هشاشة زمنية/بيئية محدودة لكن موجودة
- لا `Thread.sleep` ولا `Random` في الاختبارات، و118 تاريخًا ثابتًا — انضباط جيد عمومًا.
- استثناءات: `MealEditTest.kt:128` يعتمد `LocalDate.now()` (يفشل نظريًا عند منتصف الليل بين الإعداد والتنفيذ)، و`AutoBackupTest.kt:34` و`RepositoriesTest.kt:231,250` و`HagridWireTest.kt:240` تستخدم `ZoneId.systemDefault()` بينما اختبارات أخرى تثبّت `Africa/Cairo` صراحة — نتائج قد تختلف بين جهاز المطوّر وCI.
- كل Robolectric على SDK 34 فقط وqualifiers جهاز واحد (`ar-rEG-w411dp-h891dp-xhdpi`)، بينما الجهاز المستهدف Android 12 (SDK 31): سلوكيات SDK/حجم خط/شاشة أصغر غير مُمارَسة.
- `FoodDatasetMigrationTest.kt:36` يستخدم `UUID.randomUUID()` لاسم قاعدة — آمن عمليًا لكنه غير حتمي.

### منخفض 9 — CI غير قابل للتدقيق من اللقطة
لا workflows في اللقطة، فلا يمكن تأكيد: هل `testDebugUnitTest` بوابة دمج، هل تُحفظ تقارير الاختبار/اللقطات كـartifacts، هل توجد بوابة عدد اختبارات أو claim-check، وهل release يُبنى في CI بالتوقيع. المعروف من `build.gradle.kts` فقط: Robolectric SDK مُجهَّز محليًا (`:12-26`، يمنع تنزيلًا وقت الاختبار — جيد للحتمية)، وschemas تُقرأ كأصول debug لاختبارات الهجرة (`:83-86`).

## نقاط قوة موثقة
هجرات Room لها اختبارات سلسلة وترقية dataset وbackup شامل لكل الجداول؛ شبكة محروسة باختباري policy/gate (7 اختبارات)؛ RTL/أرقام عربية لها 45 اختبار UI؛ بروتوكول الميزان النقي من أكثف المناطق تغطية (51 اختبار BLE نقي). المشكلة ليست قلة اختبارات بل غياب بوابات: بصرية (record دائم)، تغطية (لا أداة)، وجهاز حقيقي (صفر instrumented).

## حدود هذا التدقيق
قراءة ثابتة للقطة فقط؛ لم تُشغَّل الاختبارات ولم يُبنَ APK؛ «بلا اختبار» تعني صفر إشارة لاسم الملف/تعريفاته الرئيسة في نصوص الاختبارات، وقد توجد ممارسة ضمنية عبر مسارات أخرى؛ حالة CI والـworkflows و`proguard-rules.pro` والصور المرجعية خارج اللقطة وتحتاج تحققًا حيًا قبل أي قرار دمج أو إصدار.
