# تقرير تدقيق شامل — muse-1 — 2026-12-24

المرجع: `main` عند `d1c766d7` (دمج #237). المنهج: خمسة مدققين متوازيين على نسخة محلية واحدة (175 ملف)، كل شريحة بلا طلبات خارجية: UI/UX، طبقات البيانات، الصفحات والتنقل، التوصيلات، local LLM والمساعد. كل نتيجة بدليل `file:line` وخطورة وslice إصلاح مقترحة. لم يُشغَّل بناء أو تستات في هذا التدقيق، وتجربة جهاز Huawei nova 9 SE خارج نطاقه.

## الحكم العام
الهيكل الأساسي موصول ومتماسك: `MainActivity → AppViewModel → AppRepository → Room flows`، ثيم داكن واحد وRTL من نقطة واحدة، Room v6 بسلسلة migrations كاملة، وشبكة محصورة في اتصال واحد ورا بوابة واحدة. مفيش blocker يمنع الاستخدام، لكن فيه فجوات توصيل حقيقية وأرقام متناقضة لازم تتقفل قبل اعتبار التطبيق منتهيًا. **مفيش local LLM على main أصلًا** — المساعد قواعد حتمية على بيانات المستخدم، وPR #219 هو الاقتراح الوحيد ولم يدمج.

## أولويات الإصلاح المقترحة
1. **عالية — مجاميع اليوم متناقضة**: Today/Dashboard/Diary/Goals تحسب في الواجهة وتتجاهل وجبات الوصفات، بينما المساعد و`CalorieEngine.dayTotals` يحسبان صح (wiring F1).
2. **عالية — طبقة بحث/باركود بلا واجهة**: الباركود والبحث الأونلاين والأوفلاين FTS كاملة بلا شاشة؛ شاشة الأكل تبحث محليًا بـFoodParser فقط (wiring F3).
3. **عالية — تنقل هش**: fallback مجهول يفتح BackupScreen بصمت (`ui/Screens.kt:358`)، والرجوع النظامي يخرج من التطبيق من أغلب الشاشات الفرعية (pages N1/N2).
4. **عالية — backup لا يحمل الإعدادات**: استعادة تصفّر DataStore وأجهزة BLE بصمت (#238، الإصلاح في PR #246 المفتوح).
5. **متوسطة — needsReview بلا مخرج** وJSON تالف قد يوقع الترقية كل فتح (data-layers).
6. **متوسطة — بوابات CI لا تفشل**: Roborazzi في record mode دائمًا (`app/build.gradle.kts:91`) فاللقطات ليست بوابة انحدار (ui-ux).
7. **متوسطة — domain غير موصول**: CSV export، بروتوكولات صيام، StrengthTrends، كرياتين/مزاج/أدوية، OffClient (wiring F4).
8. **صغيرة سريعة**: chips المساعد LazyRow تخفي خيارات (`ui/AssistantScreen.kt:64`)، شاشة ActiveWorkoutScreen ميتة، صفر صامت لماكروز OFF الناقصة.

## قرارات للمالك
- PR #219 (LLM محلي): التوصية تأجيل وإعادة بناء على main الحالي بعد فصل ترقية Kotlin، وتوسيع حاجز الأرقام ليشمل الأعداد المكتوبة حروفًا قبل توصيل أي نموذج.
- PR #229: إقفال كـsuperseded أو إنقاذ رفع النسخة 0.2.0 فقط.
- إقفال رسمي لـ#202 و#125 بعد حسمهما عمليًا.

---

# تدقيق UI/UX — fitness-system على main d1c766d7

النطاق: snapshot محلي فقط (`src/app/src/main/java/com/mohammad/sport/ui/`، 7,128 سطر Kotlin في 26 ملف) + اختبارات اللقطات والواجهة. لا جهاز، لا تشغيل، لا طلبات خارجية.

## الحكم
الواجهة متماسكة أكثر مما كانت: ثيم داكن واحد بمصدر موثق، RTL من نقطة واحدة، خمسة تابات بأيقونات مميزة، حالات فراغ/خطأ حقيقية في المسارات الأساسية، و207 testTag. العيوب الباقية مركزة في أربع حتت: chips المساعد في LazyRow بتتخبى بره الشاشة، حالة تحميل من غير مؤشر، مقاسات ثابتة بره الثيم (178 dp و36 sp)، ودلالات إمكانية وصول ناقصة على عناصر قابلة للضغط. مفيش blocker يمنع الاستخدام اليومي؛ فيه should-fix واضحة قبل أي توسع UI جديد.

## جرد
| السطح | الملفات | الحالة |
|---|---|---|
| الثيم | Theme.kt (56)، theme/Tokens.kt (272)، Type.kt (74)، Shape.kt (16)، Components.kt (309) | كل Color(0x…) الـ75 داخل Tokens.kt بس؛ Noto Sans Arabic؛ dark افتراضي |
| هيكل/تنقل | Screens.kt (882) | 5 تابات + More hub؛ ProfileGate loading/loaded |
| اليوم/الأكل/الوزن/نسخ | Content.kt (720) | حالات فراغ وخطأ موثقة بتستات |
| لوحة/يوميات/أهداف/إعدادات | screens/Dashboard/Diary/Goals/Settings (264/255/215/156) | testTags كثيفة (11–14/ملف) |
| تمرين | Exercises.kt (341)، GymWorkoutScreen.kt (280)، screens/Active+LogWorkout | فلاتر عضلات، فيديو محلي |
| عافية | WellnessScreens.kt (813) | ماء/صيام/هجري؛ 5 testTags بس |
| جسم/تقدم | ProgressScreen.kt (172) | رسم/تقويم؛ خطوط 9sp |
| مساعد | AssistantScreen.kt (77) | LazyRow chips؛ صفر testTag |
| اختبارات | ScreenshotTest 19، ScreenRendersTest 24، ui/* 39 تست | Roborazzi record مش verify (تحت) |

## اللي اتحقق كويس
- RTL: `Theme.kt:52` بيفرض LayoutDirection.Rtl من نقطة واحدة؛ صفر استخدام left/right/Absolute في ui كلها (grep). اختبارات RtlReadingOrder (2) وRtlContentLines (8) وBidiFootnote (3).
- أرقام: الإدخال بيقبل مشرقية وفارسية وفواصل (`domain/LocalizedNumber.kt`)، والعرض موحد غربي بقرار موثق وتست (`WellnessNumeralsTest.kt:20-24`) — مش تناقض، قرار.
- أيقونات التابات الخمسة مميزة وcontentDescription عربي (`Screens.kt:197-227`)؛ تكرار القلب القديم راح.
- حالات: فراغ بحث الأكل (`Content.kt:395-400`)، يوم فاضي (`Content.kt:220`)، وزن مطلوب مع إجراء (`Screens.kt:306,320`)، أخطاء نسخ/تحقق بtestTags.
- تباين محسوب: نص ثانوي/كانفس 11.77، تاب غير نشط 5.32، تاب نشط 4.84 — فوق 4.5.

## ملاحظات
### should-fix
1. **chips المساعد بتتخبى بره الشاشة.** `AssistantScreen.kt:64` LazyRow بستة chips عربية؛ اللي بره العرض مش باين ومفيش مؤشر تمرير. أثر: أسئلة جاهزة مش مكتشفة. إصلاح: FlowRow (صفر استخدام حاليًا) أو شبكة، مع تست لقطة. Slice صغير مستقل.
2. **حالة التحميل من غير مؤشر.** `theme/Components.kt:288-296` التعليق بيقول «مؤشر + نص» والتنفيذ نص بس؛ دي بوابة البروفايل (`Screens.kt:73`) أول ما التطبيق يفتح. أثر: شاشة ساكنة تتقرأ كتعليق. إصلاح: CircularProgressIndicator + semantics، أو تصحيح التعليق لو مقصود.
3. **لقطات Roborazzi مش بوابة.** `app/build.gradle.kts:91` بيفرض `roborazzi.test.record=true` على كل run، فـ43 تست لقطة بيسجلوا ومبيقارنوش؛ انحدار بصري يعدي أخضر. إصلاح: verify في CI وrecord محلي بس، مع baseline ملتزم.
4. **عناصر ضغط من غير Role.** 8 clickable بره الثيم من غير `role = Role.Button` (مثال `screens/SettingsScreen.kt:149`، `screens/DashboardScreen.kt:253`، `Exercises.kt:151`) بينما مكونات الثيم بتعملها (`Components.kt:93,261`). أثر: قارئ شاشة مش بيعلنها أزرار. إصلاح: تمرير role أو توحيد على SportPill/Card قابلة للضغط.
5. **مقاسات بره الثيم.** 178 استخدام dp و36 sp بره theme/، وSportSpacing/SportRadius صفر استخدام بره الثيم؛ خطوط 8sp في تقويم هجري (`WellnessScreens.kt:739,747`) و9sp (`ProgressScreen.kt:150`) تحت حد القراءة. أثر: انحراف بصري تدريجي ونص صغير. إصلاح: هجرة تدريجية للتوكنز + حد أدنى 11sp للنص المعروض.
6. **تباين الزر الأساسي.** أبيض على Accent ‏`#427CF0` = 3.91، وAccentText عليه 3.58 — تحت 4.5 لنص عادي (`theme/Tokens.kt:40,87`). أثر: لابل أزرار أصعب قراءة. إصلاح: OnAccent الداكن الموجود أصلًا (`Tokens.kt:45`) أو تعتيم الأكسنت؛ قرار لون لازم يتوثق بمصدر.
7. **AssistantScreen من غير testTags ولا حالات.** صفر testTag، ومفيش حالة فراغ قبل أول إجابة ولا خطأ لو النموذج الاختياري فشل (`AssistantScreen.kt:40-77`). إصلاح مع بند 1 في نفس slice.

### nit
8. تعليق NavLabelStyle بيقول «عندنا تسعة تابات» (`theme/Type.kt:65-68`) والواقع خمسة؛ و10sp بقى أصغر من اللازم بعد تقليل التابات. راجع المقاس والتعليق.
9. `SportLoadingState`/`SportEmptyState` استخدامهم محدود (تحميل 1، فراغ 3) وباقي الشاشات بترسم حالاتها بنفسها؛ توحيد تدريجي يقلل التكرار.
10. MoreHub أزرار أساسية مكدسة بعرض كامل (`Screens.kt:238-260`) — وظيفيًا تمام، بصريًا أتقل من قائمة تنقل؛ قرار ذوق لصاحب المنتج.
11. أهداف لمس: مفيش ارتفاعات صريحة تحت 48dp اتلقت في grep، لكن SettingRow حشوها 6dp رأسيًا (`SettingsScreen.kt:150`) وارتفاعها معتمد على سطرين نص؛ تتحقق على جهاز.
12. قص نص: maxLines/Ellipsis موجودة في التابات والمكونات (`Components.kt:77-269`) وغايبة عن عناوين أكل طويلة في القوائم؛ تتحقق بلقطة اسم طويل.

## مش متتحقق (محتاج جهاز/تشغيل)
- تجربة Huawei nova 9 SE: أهداف لمس فعلية، تمرير chips، قص أسماء، أداء LazyColumn، فيديو تمرين.
- قارئ شاشة TalkBack على EMUI، وتكبير خط النظام 1.3×.
- الوضع الفاتح: scheme موجود (`Tokens.kt:135+`) ومش مفعل؛ تباينه مش مدقق.
- لقطات Roborazzi نفسها ما اتشافتش (record mode)، فالحكم البصري من الكود والتستات بس.

## slices مقترحة بالترتيب
1. slice(ui): FlowRow لchips المساعد + testTags + حالة فراغ/خطأ (بنود 1+7).
2. slice(ui): مؤشر تحميل وRole للعناصر القابلة للضغط (2+4).
3. slice(ci): Roborazzi verify في CI (3).
4. slice(ui): هجرة مقاسات للتوكنز وحد خط أدنى وتباين زر (5+6+8).

---

# تدقيق طبقات البيانات — fitness-system main `d1c766d7`

النطاق: snapshot محلي فقط في `~/workspace/fitness-audit-2026-12-24/src` — `data/*` و`data/entity/*` و`data/repo/*` و`data/ble/*` وdomain المجاور للبيانات و`AndroidManifest.xml` و`app/build.gradle.kts` وتستات البيانات. لا طلبات شبكة ولا GitHub. لم يُعدَّل أي مصدر.

## خريطة الطبقات

| الطبقة | الملفات | الدور |
|---|---|---|
| Room | `data/AppDb.kt` (668 سطر) + `Entities.kt` + `Phase2Entities.kt` + `entity/*.kt` + `Daos.kt`/`OffSearchDao.kt`/`entity/GymDaos.kt`/`entity/SwarmDaos.kt` | 37 entity (منها 2 FTS)، schema v6، migrations 1→6 |
| Repositories | `data/repo/AppRepositories.kt` (947 سطر: AppRepository + FoodSearch + Barcode + Recipe + Water + Fasting + Workout) + `GymRepository.kt` + `ActivityCalendar.kt` | واجهة الواجهة الوحيدة تقريبًا للبيانات |
| Dataset أكل | `FoodCatalog.kt` + `Seed.kt` + `FoodDatasetUpgrade.kt` + `FoodConverters.kt` | كتالوج مصري بمصادر، ترقية محافظة على التعديلات، needsReview |
| بحث OFF | `OffSearchRepository.kt` + `OffSearchDao.kt` + `domain/OffSearch.kt` + `domain/OffBarcode.kt` | كاش محلي أولًا، شبكة عند الحاجة، باركود |
| شبكة | `domain/NetworkGate.kt` + `data/HttpUrlTransport.kt` | بوابة وحيدة + نقل وحيد |
| Backup/CSV | `Backup.kt` + `AutoBackup.kt` + `AutoBackupScheduler.kt` + `ExternalBackup.kt` + `CsvExport.kt` | JSON schema 4 بكل الجداول خام + أسبوعي + CSV وجبات/وزن |
| إعدادات | `SettingsStore.kt` (DataStore) + `ble/BleDeviceStore.kt` (DataStore) + SharedPreferences في `UsualMeal.kt`/`AutoBackup.kt`/`ExternalBackup.kt` | إعدادات تطبيق + أجهزة مختارة + قالب وجبة معتادة |
| BLE | `data/ble/*` (12 ملف: Hagrid ميزان، HR ساعة، جلسة foreground) | Scale 3 Pro + نبض 0x180D |
| Domain مجاور | `Nutrition.kt`، `CalorieEngine.kt`، `FoodParser.kt`، `RecipesQuickAdd.kt`، `HuaweiImport.kt`، `WeightReportOcr.kt` | حسابات نقية قابلة للاختبار |

## حكم كل نظام فرعي

### Room والـmigrations — سليم مع ملحوظة ازدواج
- schema v6 من ثابت واحد `APP_DB_SCHEMA_VERSION` (`AppDb.kt:12,54`)، `exportSchema=true` (`:55`)، سلسلة migrations كاملة 1→2→3→4→5→6 (`:85,96,352,572,620`) ومسجلة كلها (`:663`)، ولا `fallbackToDestructiveMigration` في أي مكان.
- FTS sync triggers بتتخلق في `onOpen` فبتوصل للتنصيبة الجديدة والمُرقّاة (`AppDb.kt:636-655` + callback)، وتريجرز الصيام اتنقلت لنفس المكان بعد ما كانت في migration بس (`:268`).
- تستات: chain migration، 3→4 ضد schema مُصدّرة، 4→5، fasting trigger على تنصيبة جديدة، swarm v4 — تغطية حقيقية مش شكلية.
- **ازدواج نموذجين**: `data/Entities.kt` (profile/food/meal_entry/weight_entry — النموذج الحي) و`data/entity/*` (profiles/foods/food_entries/... — نموذج swarm) عايشين في نفس القاعدة. DAOs الـswarm (`swarmProfileDao` إلخ، `AppDb.kt:76-78`) مفيش مستدعي إنتاجي ليها في الـsnapshot؛ الجداول الحية من `entity/` هي daily_wellness وgym_sessions/sets وexercise_entries بس. الباقي جداول ميتة بتتخزن وتتنسخ في الـbackup على الفاضي.

### DataStore والإعدادات — سليم، والـbackup لا يشملها
- `SettingsStore.kt`: serializer JSON مع `CorruptionException` عند فساد أو offset هجري بره ‎-2..2‎ (`:49-64`)، singleton، ملف `app_settings.json`. تست واحد للهجري.
- `BleDeviceStore.kt`: DataStore منفصل للأجهزة المختارة.
- **لكن**: `BackupFile` (`Backup.kt:66-80`) مفيهوش إعدادات DataStore ولا أجهزة BLE المختارة — استعادة على موبايل جديد بتصفّر مفتاح الأسماء العربية وإزاحات الهجري واختيار الميزان/الساعة بصمت. (ده بالضبط slice ‏#238/PR #246 المفتوح، مش على main ده.)
- SharedPreferences لسه موجودة في 3 أماكن (`UsualMeal.kt:29`، `AutoBackup.kt:52,59`، `ExternalBackup.kt:21-56`) خلافًا لقاعدة «DataStore للإعدادات، لا SharedPreferences». `UsualMealStore.read()` (`UsualMeal.kt:32-34`) بيفك JSON من غير try — prefs تالفة = crash عند أي قراءة.

### Backup/Restore — قوي، وCSV جزئي
- schema 4 بيصدّر **كل** الجداول خام من `sqlite_master` (`Backup.kt:190-216`) ما عدا internals وظلال FTS، والاستعادة بتتحقق من أسماء/أعمدة/عرض صفوف قبل أي حذف (`:218-228`)، وبتستثني جداول `_fts` لأن التريجرز بتعيد بناءها (`:230`)، وكلها في transaction مع rollback لقالب الوجبة المعتادة (`:104-151`). تست `exportCoversEveryTableAndRestoreBringsRowsBack` موجود.
- مسار schema قديم (1-3) بيحفظ التغذية المثبتة snapshot قبل الكتابة فوق صنف متعارض (`:126-145`) — مفيش فقد صامت لتاريخ الوجبات.
- **CSV** (`CsvExport.kt:17-20`): وجبات ووزن بس؛ مفيش ماء/صيام/تمرين/عافية/وصفات. القيم المجهولة بتطلع فاضية مش صفر (`:28,42` وتست `unknownFoodKcalIsEmptyNotZero`) — صح. ده slice ‏#243 المفتوح.
- `allowBackup="true"` في المانيفست من غير قواعد استبعاد — نسخ Android السحابي ممكن يرفع قاعدة صحية كاملة؛ قرار خصوصية محتاج تأكيد واعي.

### بحث OFF والباركود والكاش — شغال، وثلاث ثغرات
- كاش أولًا، TTL ‏7 أيام على `search_cache` (`OffSearchRepository.kt:68-71,163`)، سقف 2000 منتج/300 استعلام مع trim (`:119-120`)، limiter ‏10/دقيقة (`:162`) فوق بوابة الشبكة 6 ثوانٍ بين البحثات.
- البراند بيتحفظ ويرجع (`:99,133` + `BarcodeRepository` في `AppRepositories.kt:483+`)، وتقسيم حد OFF/USDA وكاش round-trip عليهم تستات في `RepositoriesTest` (11 تست).
- **ثغرة 1**: ترتيب الكاش الأونلاين بيمرر `brand=null` لدالة السكور (`OffSearchRepository.kt:128`) — البحث بالبراند في الكاش المحلي الأونلاين ما بيطابقش، رغم إن البراند متخزن وبيتعرض. (بحث FTS الأوفلاين بيطابق البراند؛ المساران مش متسقين.)
- **ثغرة 2**: `resultJson` في `search_cache` بيتكتب (`:114`) ومفيش قارئ إنتاجي له — الكاش الفعلي هو `off_product`، والـJSON وزن ميت وبيانات مكررة.
- **ثغرة 3**: منتجات من غير باركود بتتسقط من التخزين (`:108`) فبتختفي أوفلاين، والماكروز الناقصة بتتحول 0.0 صامت (`:135-137` ونفس النمط `AppRepositories.kt:511-513` و`OffBarcode.kt:65-66` و`OffSearch.kt:152-154`).

### Dataset والـneedsReview — محافظ، والمراجعة بلا مخرج
- `FoodCatalog.read` بيتحقق من schema/count/ids فريدة وقيم finite وportion موجب (`FoodCatalog.kt:54-60`)، وkcal من المصدر حرفيًا (`:65-66`). لكن مفيش سقف kcal ≤900 ولا ماكروز ≤100 ولا تحقق من license/record/url غير فاضية — `source.dataset` بس اللي لازم غير فاضي (`:58`).
- `Seed.parse` صفر تحقق (`Seed.kt:24-36`): أي قيم سالبة/NaN في legacy بتدخل.
- الترقية (`FoodDatasetUpgrade.kt:18-90`): تعديلات المستخدم بتتحفظ وتروح needsReview بدل الكتابة فوقها، والوجبات بتتثبت snapshot قبل أي تغيير تغذية، والـlegacy بيتربط ببديل وحيد غير غامض بس. **لكن**: نفس الإصدار = no-op أعمى من غير إصلاح (`:20`)، وJSON الـdigests التالف بيوقع كل ترقية (`:25` من غير try)، و`needsReviewIds` بتتخزن ids بس من غير سبب/فرق، والواجهة بتعرض أسماء بس (`Content.kt:356-363`) — مفيش مسار حسم، فالقائمة بتكبر ومبتصغرش إلا بمطابقة legacy ناجحة.
- `FoodConverters.decodeStringList` من غير حماية (`FoodConverters.kt:12`) — aliases تالفة في صف واحد توقع قراءة الجدول كله.

### BLE ميزان/ساعة — بروتوكول مثبت، جهاز غير مثبت
- Hagrid: crypto/packet/reading منفصلة ونقية، 21 تست wire فيها vectors مستقلة ووزنة حقيقية ملتقطة، وقراءة وزن بس بتقول «مفيش دهون» مش صفر. `ScaleWeightIntake` بيمنع التكرار والقديم المستحيل (10 تست).
- ساعة: HR frames نقية (7 تست) + `HuaweiWatchBleManager`، وجلسة foreground واحدة تملك الاتصالين (`BleSessionService.kt`) بإشعار ظاهر.
- أذونات المانيفست مضبوطة: scan بـneverForLocation، location لحد API 30 بس، foregroundServiceType=connectedDevice.
- غير المثبت: مطابقة حية على ميزان/ساعة محمد، سحب history من غير تكرار على الجهاز، وسلوك EMUI مع الخدمة الأمامية.

### بوابة الشبكة — أنضف جزء
- اتصال واحد في التطبيق كله: `HttpUrlTransport.kt:32`، وكل الباقي بيمر بالبوابة (`NetworkGate.kt`: offline/rate/backoff/sync-disabled برسائل عربية)، و`NetworkPolicyTest` بيحرسها + المانيفست. المستدعي الوحيد `OffSearchRepository` (`AppRepositories.kt:70`). مفيش كوبري LLM على الشبكة في main ده.
- ملحوظة: `NetworkGate.online` افتراضيًا true ومفيش مراقب اتصال بيحدثه في طبقة البيانات — البوابة بتعتمد على فشل فعلي وbackoff، مش على حالة شبكة حقيقية. وفحص السياسة بيطابق نص `URL(` فممكن يفشل على نص بريء (slice ‏#245).

### الصفر الصامت وقاعدة kcal
- kcal الأكل من المصدر في كل المسارات الحية: كتالوج (`FoodCatalog.kt:66`)، OFF (بيرفض من غير kcal: `OffBarcode.kt:60`)، وصفات بتجمع kcal المكونات (`RecipesQuickAdd.kt:9,38`). `Macros.kcal` المشتقة 4/4/9 (`Nutrition.kt:4`) موجودة كخاصية لكن مفيش مستدعي إنتاجي لها في الـsnapshot — خطر كامن لو اتوصلت بعرض أكل، مش مخالفة حالية. تقسيم الماكروز من هدف kcal (`Nutrition.kt:35-42`) ده تخطيط هدف، مشروع.
- `activityFactor` بيرجع 1.375 لأي قيمة مجهولة (`Nutrition.kt:19`) و`baseTargetKcal` بيعامل المجهول كـmaintain (`:26`) — افتراض صامت لو وصلت قيمة غلط من البروفايل.
- ماكروز OFF الناقصة = 0.0 (أعلاه)، و`CalorieEngine` بيجمع ماكروز ناقصة كصفر لكنه بيعدّ الناقص وبيعرضه (`CalorieEngine.kt:148-180`) — نصف صح.
- `Assistant.kt:45-85` بيحوّل null لصفر في نص الملخص — ممكن يقول «0 سعرة» بدل «مش مسجل».

## النتائج مرتبة بالخطورة

| # | خطورة | النتيجة | دليل | أثر | slice مقترح |
|---|---|---|---|---|---|
| 1 | عالية | backup لا يشمل إعدادات DataStore ولا أجهزة BLE | `Backup.kt:66-80`، `SettingsStore.kt:24-29` | استعادة تصفّر إعدادات بصمت | #238 (PR #246 مفتوح) |
| 2 | متوسطة | needsReview بلا مسار حسم وبلا سبب/فرق | `FoodDatasetUpgrade.kt:26,88`، `Content.kt:356` | قائمة مراجعة أبدية | slice: حسم needsReview (قبول/رفض + سبب) |
| 3 | متوسطة | digest/aliases/prefs تالفة توقع الترقية أو التطبيق | `FoodDatasetUpgrade.kt:25`، `FoodConverters.kt:12`، `UsualMeal.kt:32` | فشل متكرر كل فتح | slice: فك آمن مع fallback + تست فساد |
| 4 | متوسطة | بحث براند الكاش الأونلاين لا يطابق | `OffSearchRepository.kt:128` | نتائج أقل من البيانات المخزنة | slice صغير: مرر row.brand للسكور + تست |
| 5 | متوسطة | ماكروز ناقصة = 0.0 صامت في 4 أماكن | `OffSearchRepository.kt:135`، `AppRepositories.kt:511`، `OffBarcode.kt:65`، `OffSearch.kt:152` | ماكروز يومية أقل من الحقيقة بلا إشارة | slice: null يفضل null لحد العرض/التجميع |
| 6 | متوسطة | جداول swarm ميتة في القاعدة والـbackup | `AppDb.kt:35-52,76-78` | حجم ولبس نموذجين | slice: إثبات عدم استعمال ثم حذف بـmigration |
| 7 | منخفضة | CSV وجبات/وزن بس | `CsvExport.kt:17` | تصدير ناقص | #243 |
| 8 | منخفضة | resultJson مكتوب لا يُقرأ؛ منتجات بلا باركود تختفي أوفلاين | `OffSearchRepository.kt:108,114` | وزن/فقد كاش | slice: احذف أو اقرأ |
| 9 | منخفضة | تحقق كتالوج/seed ناقص (سقوف وترخيص) | `FoodCatalog.kt:58-60`، `Seed.kt:24` | بيانات غلط تدخل بصمت | slice: حدود + تست |
| 10 | منخفضة | افتراضات صامتة: activity/goal مجهول، ملخص مساعد null=0 | `Nutrition.kt:19,26`، `Assistant.kt:45` | أرقام واثقة غلط | slice: رفض/إظهار نقص |
| 11 | منخفضة | SharedPreferences ×3 خلاف القاعدة؛ allowBackup بلا استبعاد | `UsualMeal.kt:29`، المانيفست | انحراف معماري/خصوصية | slice: نقل DataStore + قرار backup |

## اتحقق / ما اتحققش
- **اتحقق بقراءة مباشرة**: كل ملفات النطاق أعلاه، عدّ الـentities والـmigrations، مستدعو الشبكة والـDAOs بالبحث النصي، أسماء وعدد تستات البيانات (migration ×5 ملفات، backup، repositories 11، OFF 7+3، BLE ‏21+7+13+10، network 2+5، CSV 4، settings 1).
- **ما اتحققش**: تشغيل أي تست أو بناء (snapshot قراءة بس)، محتوى assets الـdataset فعليًا (مش في الـsnapshot)، schema JSON المُصدّرة (مش في الـsnapshot)، سلوك جهاز حقيقي (ميزان/ساعة/EMUI)، وPRs المفتوحة (#246/#247) لأنها مش على main ده.

---

# تدقيق الصفحات والتنقّل — fitness-system @ main `d1c766d7`

النطاق: سنابشوت محلي فقط `~/workspace/fitness-audit-2026-12-24/src`، بلا أي طلب GitHub/ويب، وبلا تعديل سورس. المسارات مختصرة من `app/src/main/java/com/mohammad/sport/`.

## الخلاصة
التنقّل كله حالة نصّية واحدة `tab: String` داخل `AppHome` (`ui/Screens.kt:283-362`)، من غير NavController/NavHost. خمسة تابات سفلية (اليوم/أكل/تمارين/الجسم/المزيد `ui/Screens.kt:183-231`)، و«المزيد» hub لخمس شاشات (`ui/Screens.kt:235-266`)، وباقي الشاشات تُفتح من أزرار داخل الشاشات. كل الشاشات الحقيقية موصلة ما عدا `ActiveWorkoutScreen` (ميتة إنتاجيًا). أخطر عيبين: (1) الـfallback لأي مفتاح مجهول هو شاشة النسخ الاحتياطي (`else -> BackupScreen` سطر 358) بدل «اليوم»/خطأ ظاهر؛ (2) زر الرجوع النظامي لا يرجع داخل التطبيق إلا في شاشتين، فمن أي شاشة فرعية الرجوع يخرج من التطبيق.

## بوابة الدخول (onboarding/profile gate)
`MainActivity.kt:12-23` → `SportTheme` → `AppRoot(vm)` (`ui/Screens.kt:81-94`) → `ProfileGate` (`ui/Screens.kt:67-78`):
- `Loading` → شاشة تحميل (`profile-loading`).
- `Loaded(profile=null)` → `OnboardingScreen`؛ `Loaded(profile)` → `AppHome`.
- لا حالة خطأ: `ProfileLoadState` فيه Loading/Loaded بس (`ui/UiState.kt:115-118`) والـflow في `ui/AppViewModel.kt:68-70` بلا `catch`؛ فشل قراءة البروفايل = تحميل أبدي أو crash حسب مصدر الـflow، من غير رسالة/إعادة محاولة.
- بعد حفظ البروفايل لا تنقّل صريح: الـflow يعيد الإصدار فتتبدل الشاشة تلقائيًا. لا طريق رجوع لتعديل البروفايل من الـonboarding؛ التعديل (إن وُجد) من الإعدادات/الأهداف فقط.
- بوابة ثانية ضمنية: اللوحة/اليوميات/الأهداف تحتاج قياس وزن (`rememberTodayState` يرجع null بلا وزن `ui/Screens.kt:112-113`) فتظهر empty state بزر «سجّل الوزن» في اللوحة والأهداف (306، 320) لكن اليوميات بلا زر فعل (276) — تناقض صغير.

## جرد الصفحات الكامل

| الصفحة | الملف:سطر | الوصول إليها | مصدر البيانات |
|---|---|---|---|
| OnboardingScreen (+OnboardingForm/Content) | ui/Screens.kt:405 (418، ui/Content.kt:77) | بوابة البروفايل عند غياب بروفايل (91) | كتابة `vm.saveProfile` (407)؛ قيم افتراضية من `OnboardingState` (ui/UiState.kt:8-14) |
| TodayScreen (+TodayContent) | ui/Screens.kt:442 (ui/Content.kt:113) | تاب «اليوم» الافتراضي (284، 296) | flows الـVM: profile/meals/foods/weights/day/usualMeal (449-456) + `computedTarget` |
| AddFoodScreen (+AddFoodForm/Content) | ui/Screens.kt:519 (539، ui/Content.kt:326) | تاب «أكل» (325)؛ من اللوحة (310) | `vm.foods/foodDataset/foodDatasetError/appSettings` (520-523)، بحث `FoodParser.parse` (565) |
| BulkFoodEditContent | ui/BulkFoodEdit.kt:42 | زر داخل AddFood (ui/Content.kt:350 → Screens.kt:592، حالة `bulkEditOpen`) | `foods` + `vm.bulkUpdateFoodNutrition` |
| ExerciseLibraryScreen (+Content) | ui/Exercises.kt:58 (91) | تاب «تمارين» (328) | `OfflineExerciseCatalog.load(context)` أصول محلية (63-66)، لا VM |
| ExerciseDetailContent (+ExercisePlayer) | ui/Exercises.kt:164 (205) | اختيار تمرين من المكتبة (107، 149-150) | كتالوج الأصول + فيديو `res/raw` |
| ExerciseCreditsContent | ui/Exercises.kt:294 | زر «المصادر والتراخيص» (106، 118) أو من التفاصيل | كتالوج الأصول |
| LogWorkoutScreen | ui/screens/LogWorkoutScreen.kt:64 | زر «سجّل تمرين» في المكتبة (328-332، Exercises.kt:121) | كتالوج الأصول + `vm.logWorkout` (131) |
| GymWorkoutScreen | ui/GymWorkoutScreen.kt:43 | زر «سجل الجيم بالمجموعات» (333، Exercises.kt:124) | `vm.activeWorkout()/workoutHistory()` (59-60) وكتابات VM |
| WeightScreen (+WeightContent) | ui/Screens.kt:644 (ui/Content.kt:648) | تاب «الجسم» (326)؛ من empty states (306، 320) | `vm.weights` (645)، حفظ `vm.saveWeight`، OCR صورة/كاميرا (672-683) |
| BleDevicePickerScreen | ui/screens/BleDevicePickerScreen.kt:54 | زر «الميزان والساعة» في الوزن (326-327، Content.kt:677) | repositories مباشرة داخل الشاشة: `BleScaleRepository`/`HrBleRepository` (66-67) — تجاوز لطبقة VM |
| DashboardScreen | ui/screens/DashboardScreen.kt:44 | المزيد ← لوحة (238-240، 303) | `TodayState` محسوب في `rememberTodayState` (103-163) |
| DiaryScreen (عبر DiaryTab) | ui/screens/DiaryScreen.kt:55 (Screens.kt:273) | المزيد ← يوميات (242-245، 315)؛ من اللوحة (311) | `TodayState` + `vm.updateMeal` (278) |
| GoalsScreen | ui/screens/GoalsScreen.kt:38 | المزيد ← أهداف (247-250، 317) | `TodayState` فقط، بلا كتابة |
| AssistantScreen | ui/AssistantScreen.kt:40 | المزيد ← مساعد (252-258، 338) | `vm.assistantSnapshot` (339)؛ تحديث عند الاختيار (290) |
| SettingsScreen | ui/screens/SettingsScreen.kt:35 | المزيد ← خيارات (260-263، 342) | `vm.appSettings` (343) + إصدار الحزمة من PackageManager (345-349) |
| BackupScreen (+BackupContent) | ui/Screens.kt:762 (ui/Content.kt:687) | من الإعدادات تصدير/استيراد (353-354) **وأي مفتاح مجهول** (358) | VM export/import + منتقيات مستندات SAF (824، 839، 856) |
| HuaweiImportScreen | ui/HuaweiImportScreen.kt:36 | زر داخل BackupContent (Content.kt:702 → Screens.kt:770، حالة `showHuawei`) | ملف يختاره المستخدم؛ حفظ عبر `vm.saveWeight/saveImportedWellness` (785-795) |
| RecipesScreen (+RecipeManagerContent) | ui/RecipesScreen.kt:54 (230) | زر «وصفات» في اليوم (298، Content.kt:179) | `vm.foods` (55)، `vm.recipes()` (73)، كتابات VM |
| ProgressScreen | ui/ProgressScreen.kt:43 | زر «التقدم» في اليوم (299، Content.kt:183) | `vm.selectedActivityDate/selectedDailyWellness/activityDays` (44-47) |
| WaterTrackerScreen (+Content) | ui/WellnessScreens.kt:64 (165) | زر «مياه» في اليوم (300، Content.kt:173) | `vm.waterEntries/waterGoal/weights` (68-69، 96) |
| FastingScreen (+HijriCalendarGrid) | ui/WellnessScreens.kt:417 (709) | زر «صيام» في اليوم (301، Content.kt:176) | `vm.appSettings/activeFast/fastDayLog` (418، 447، 458) |
| ActiveWorkoutScreen | ui/screens/ActiveWorkoutScreen.kt:43 | **لا وصول إنتاجي** — تست فقط | props جاهزة (exerciseName/sets) بلا مصدر حقيقي |

مكوّنات ليست صفحات: `AppNavBar/MoreHub/NavLabel` (Screens.kt:167-266)، `ChoiceRow/MacroCard/ProgressBar/FoodValuesEditor/ManualFoodForm` (Content.kt:67، 291، 302، 523، 589)، `CalorieRing/DayCard/ActionPill` (DashboardScreen.kt:138، 230، 248)، `MealSection/MealRowEditor` (DiaryScreen.kt:119، 199)، `WeeklyCoachCard/GoalCard` (GoalsScreen.kt:123، 181)، `SettingsGroup/SettingSwitch/SettingRow` (SettingsScreen.kt:96، 115، 140)، `DeviceRow` (BleDevicePickerScreen.kt:258)، `SportTheme` (Theme.kt:34).

## شاشات ميتة / مكررة
1. **ميتة: `ActiveWorkoutScreen`** (`ui/screens/ActiveWorkoutScreen.kt:43-129`): صفر نداء في `app/src/main`؛ النداء الوحيد تست `RtlReadingOrderTest.kt:108`. وظيفتها (تمرين شغال + سِتات) مغطاة فعليًا بـ`GymWorkoutScreen` الموصلة. خطرها: صيانة وهمية واعتقاد أن مسار «التمرين النشط» موجود.
2. **تكرار مكوّن: `MacroCard` مرتين** — `ui/Content.kt:291` و`ui/screens/DashboardScreen.kt:182`، اسمان متطابقان في حزمتين؛ أي إصلاح بصري لازم يتعمل مرتين أو ينسى واحد.
3. **تكرار حساب/عرض اليوم**: `TodayScreen` يحسب حالته بنفسه (Screens.kt:449-517) و`rememberTodayState` يعيد نفس الحساب للوحة/اليوميات/الأهداف (103-163) — التعليق نفسه يعترف بالتطابق الحرفي (97-101). أي تغيير في حساب السعرات/الهدف لازم يتزامن في مكانين وإلا اختلفت الشاشات.
4. **ثلاثة مسارات تمرين متوازية**: مكتبة فيديو (Exercises.kt) + تسجيل سريع (LogWorkoutScreen) + جيم بالمجموعات (GymWorkoutScreen) + الميتة ActiveWorkout؛ المستخدم قد يسجل في مسار ولا يراه في الآخر (يُتحقق في شريحة البيانات).
5. لا شاشات ميتة أخرى: كل `*Screen/*Content` الباقية لها نداء إنتاجي واحد على الأقل (تحقق بالبحث عن كل اسم في main+test).

## سلوك الرجوع (Back)
- لا `BackHandler` على مستوى `AppHome`؛ الرجوع النظامي من أي تاب/شاشة فرعية = خروج من التطبيق (سلوك Activity الافتراضي)، حتى من شاشات فرعية عميقة مثل BLE/الوصفات/المياه/الصيام/النسخ الاحتياطي.
- الاستثناءان: مكتبة التمارين ترجع من التفاصيل/التراخيص للقائمة (`ui/Exercises.kt:102-104`)، و`GymWorkoutScreen` ترجع للتمارين (`ui/GymWorkoutScreen.kt:72`).
- شاشات فرعية بحالة داخلية بلا BackHandler: التعديل الجماعي (`bulkEditOpen` Screens.kt:559، 591-599)، استيراد Huawei (`showHuawei` 767-822)، اختيار صنف في AddFood (`onBack` زرّي فقط 616) — الرجوع النظامي فيها يخرج من التطبيق ويفقد السياق.
- أزرار رجوع/إغلاق مرئية موجودة في بعضها (Recipes/Water/Fasting/LogWorkout/Gym ترجع لتاب ثابت عبر callback، Screens.kt:332-337) لكنها ترجع دائمًا لوجهة مكتوبة لا للشاشة السابقة فعليًا (مثلًا المياه من اليوم فقط فلا فرق اليوم، لكن أي مدخل مستقبلي ثانٍ سيكسر التوقع).
- حالة التاب `rememberSaveable` (284) فتبقى بعد تدوير/موت عملية، لكن بلا مكدس تاريخ: لا «رجوع للتاب السابق».

## مداخل عميقة (Deep entry points)
- لا deep links إطلاقًا: الـmanifest فيه MAIN/LAUNCHER فقط لنشاط واحد (`AndroidManifest.xml:38-46`)، لا VIEW/BROWSABLE، ولا معالجة intent في MainActivity، ولا NavController.
- إشعار خدمة BLE يفتح التطبيق من جذره فقط (`data/ble/BleSessionService.kt:200-204` launch intent) بلا وجهة لشاشة الوزن/الأجهزة.
- لا widget ولا اختصارات ولا مشاركة واردة؛ كل دخول يبدأ من «اليوم» (أو التاب المحفوظة).

## نتائج مرقمة بالخطورة

| # | الخطورة | النتيجة | الدليل | الأثر | شريحة مقترحة |
|---|---|---|---|---|---|
| N1 | عالية | fallback مفتاح مجهول = BackupScreen | ui/Screens.kt:358 | أي typo/مفتاح قديم محفوظ بعد تحديث يفتح النسخ الاحتياطي بصمت بدل اليوم؛ وقد يظن المستخدم أن بياناته تُستورد/تُصدَّر | slice: `else -> TodayScreen` + تست مفتاح مجهول، و«backup» مفتاح صريح |
| N2 | عالية | رجوع نظامي يخرج من التطبيق من كل الشاشات الفرعية تقريبًا | غياب BackHandler في AppHome (283-362)؛ موجود فقط Exercises.kt:102 وGymWorkoutScreen.kt:72 | فقدان سياق/إدخال غير محفوظ، تجربة مخالفة لتوقع أندرويد | slice: BackHandler في AppHome يرجع لتاب الأب/اليوم قبل الخروج + تستات |
| N3 | متوسطة | ActiveWorkoutScreen ميتة إنتاجيًا | ui/screens/ActiveWorkoutScreen.kt:43؛ نداء وحيد RtlReadingOrderTest.kt:108 | كود مضلل وصيانة مزدوجة مع GymWorkoutScreen | slice: حذفها وتستها أو توصيلها فعليًا — قرار منتج |
| N4 | متوسطة | حساب اليوم مكرر حرفيًا في مكانين | Screens.kt:97-163 مقابل 442-517 | انحراف أرقام بين اليوم واللوحة/اليوميات/الأهداف عند أي تعديل | slice: توحيد على rememberTodayState وحذف حساب TodayScreen |
| N5 | متوسطة | بوابة بروفايل بلا حالة خطأ | UiState.kt:115-118؛ AppViewModel.kt:68-70؛ Screens.kt:72-77 | فشل قراءة = تحميل أبدي بلا رسالة | slice: حالة Error + إعادة محاولة في ProfileGate |
| N6 | منخفضة | تنقّل بمفاتيح نصية حرة بلا نوع/ثوابت | Screens.kt:284، 295-358؛ AppNavBar:188 | typo لا يُكتشف إلا وقت التشغيل ويقع في N1 | slice: sealed/enum للتابات (يركب على N1) |
| N7 | منخفضة | MacroCard مكررة باسم واحد في حزمتين | Content.kt:291؛ DashboardScreen.kt:182 | إصلاح بصري منسي في واحدة | slice: مكوّن واحد في theme/Components |
| N8 | منخفضة | BleDevicePicker تتجاوز VM وتبني repositories داخل الشاشة | BleDevicePickerScreen.kt:66-67 | اختبار/دورة حياة أصعب، نمط مخالف لباقي الشاشات | slice: نقل للـVM أو repository محقون |
| N9 | منخفضة | empty state اليوميات بلا زر فعل عكس اللوحة/الأهداف | Screens.kt:276 مقابل 306، 320 | طريق مسدود للمستخدم الجديد | slice صغيرة: نفس زر «سجّل الوزن» |
| N10 | معلومة | لا deep links/widgets؛ إشعار BLE يفتح الجذر | AndroidManifest.xml:38-46؛ BleSessionService.kt:200-204 | مقبول لتطبيق شخصي؛ يهم لو جاء widget (#242) | يُبنى مع slice الـwidget: وجهة intent صريحة |

## ما تم فحصه
كل ملفات `ui/*.kt` و`ui/screens/*.kt` (جرد composables آليًا)، نداءات كل شاشة في main+test، `MainActivity` والـmanifest، BackHandler في كل main، وبوابة البروفايل وحالاتها. لم يُفحص: منطق البيانات داخل VM/repositories (شريحة أخرى)، ولا سلوك فعلي على جهاز.

---

# تدقيق التوصيلات (Wiring) — fitness-system main d1c766d7

النطاق: سناب شوت محلي فقط، قراءة كود ثابتة من غير تشغيل جهاز. المسار العام سليم: `MainActivity.kt:19-20` بينشئ `AppViewModel` و`AppRoot`، و`Screens.kt:81-94` بيبوّب على البروفايل وبيجدول النسخ الأسبوعي، و`AppHome` (`Screens.kt:284-358`) بيوزع التابات. أغلب الحالة جاية من Room flows عبر `AppRepository` (`AppRepositories.kt:78-83`) لـStateFlow في الـViewModel (`AppViewModel.kt:65-120`)، فالتحديث بعد الكتابة تلقائي في المسارات الأساسية. المشاكل في مجاميع اليوم، ومسارات كاملة من غير واجهة، وحالة تقويم ما بتتحملش أول مرة.

## جدول المسارات

| الميزة | UI | ViewModel | Repository/DAO/Domain | الحالة |
|---|---|---|---|---|
| تسجيل أكل | `Screens.kt:519-642` بحث `FoodParser.parse` وحفظ | `addMeal:158`، تصحيح/يدوي/جماعي `:207-254` | `AppRepositories.kt:94` snapshot ثم `mealDao.insert`؛ foods flow `:79` | موصول؛ البحث المحلي فقط (انظر F3) |
| اليوم/اللوحة/اليوميات/الأهداف | `Screens.kt:442-517` و`rememberTodayState:104-164`، شاشات عرض فقط | `meals/foods/weights/burnedTodayKcal:93-111`، `computedTarget:258` | `mealDao.flowForDay`، `Nutrition` | موصول لكن المجاميع غلط للوصفات (F1) ومكررة (F2) |
| تعديل/حذف وجبة | `DiaryScreen.kt:55-118`، حذف من Today | `updateMeal:198`، `deleteMeal:193` | `AppRepositories.kt:112-120` تقريبًا، mealDao | موصول |
| وجبات معتادة/وصفات | Today callbacks `Screens.kt:506-517`، `RecipesScreen` | `remember/addUsualMeal:166-176`، `logRecipeMeal:355-371` | `UsualMealStore`، `RecipeRepository:600` | موصول؛ تسجيل الوصفة بيكتب snapshot لكن مجاميع الشاشات بتتجاهله (F1) |
| ماء | `WellnessScreens.kt:68-151` | `waterEntries/logWater/waterGoal:372-407` | `WaterRepository:758`، `WaterGoal.resolveGoalMl` | موصول؛ هدف يوم مختار بيتحفظ لليوم الحالي (F6) |
| صيام | `WellnessScreens.kt:418-690` حالة محلية + إعادة قراءة | `activeFast/startFast/finishFast:408-431` | `FastingRepository:784` | موصول يدويًا؛ البروتوكولات غير موصولة (F4) |
| وزن يدوي/OCR | `Screens.kt:644-760` picker/camera ثم تأكيد | `saveWeight:255`، weights flow `:100` | `parseWeightReportText`، `weightDao.insert` | موصول كويس: OCR بيملأ الفورم بس والحفظ بعد تأكيد |
| BLE ميزان/ساعة | `BleDevicePickerScreen.kt:54-190` مباشرة للخدمة | — (بيتخطى الـViewModel) | `BleSessionService` → `BleScaleRepository/HrBleRepository` → `ScaleWeightIntake` → Room | موصول لكن خارج نمط VM (F7) |
| جيم/تمرين | `GymWorkoutScreen.kt:59-206`، `LogWorkoutScreen.kt:131` | `start/addSet/finish/logWorkout:375-403` | `GymRepository.kt:25`، `WorkoutRepository:904` burned flow | موصول؛ `ActiveWorkoutScreen.kt:43` شاشة ميتة (F5) |
| تقدم/نشاط | `ProgressScreen.kt:44-135` | `selectedDailyWellness:84` flow، `activityDays:88` | `DailyWellnessRepository`، `ActivityCalendar.kt:84` | جزئي: تقويم الشهر فاضي لحد تسجيل نوم (F5) |
| نسخ/استعادة | `Screens.kt:762-881` SAF export/import + مجلد أسبوعي | `exportJson/importJson:335-340` | `AppRepositories.kt:288-305`، `AutoBackupScheduler` من `MainActivity.kt:16` | موصول؛ CSV غير موصول (F4) |
| استيراد Huawei | `HuaweiImportScreen` من Backup | `saveWeight` + `saveImportedWellness:439-445` | `parseHuaweiCsv/Json`، dailyWellness | موصول مع عدّ قرايات بلا تاريخ |
| مساعد | `AssistantScreen.kt:40-72` chips/سؤال | snapshot flow `:120`، refresh `:275`، combine `:124-127` | `Assistant.answer`، snapshot من meals/foods/weights/water/burned | موصول؛ آخر تمرين دايمًا فاضي (F5)، LLM دايمًا null (F4) |
| إعدادات | `SettingsScreen.kt:35-80` | `appSettings:65`، `setShowArabicNames:424` | `SettingsStore` DataStore | موصول لخيار واحد + مدخل backup؛ إزاحة الهجري من شاشة الصيام |
| أونبوردينج | `Screens.kt:405-440` | `saveProfile:152` | `profileDao.upsert`، gate `:66-79` | موصول؛ الحفظ بيصفر targetKcalOverride (F6) |

## النتائج

### F1 — عالي: مجاميع اليوم في الشاشات بتتجاهل وجبات الوصفات والقيم المخزنة
`TodayScreen` (`Screens.kt:468-477`) و`rememberTodayState` (`Screens.kt:122-131`) بيحسبوا من `foods` بالـid بس وبيعملوا `continue` لو الصنف مش موجود. وجبة الوصفة ملهاش صف food مطابق وقيمها في أعمدة snapshot، فبتختفي من سعرات/ماكروز اليوم واللوحة واليوميات والأهداف، وصفها في اليوميات بيظهر «صنف محذوف» بسعرات صفر (`Screens.kt:141-150`). في المقابل المساعد (`AppViewModel.kt:295-305`) و`CalorieEngine.dayTotals` (`CalorieEngine.kt:127-182`) بيحسبوها صح، و`AppRepository.dayNutrition` (`AppRepositories.kt:374-377`) جاهز كـFlow ومحدش بيستهلكه. الأثر: أرقام متناقضة بين المساعد وباقي الشاشات لنفس اليوم.
**Slice مقترحة:** توصيل `dayNutrition` للـViewModel كمصدر وحيد لمجاميع Today/Dashboard/Diary/Goals + صف وصفة باسمها وقيمها + تست مقارنة مع المساعد.

### F2 — متوسط: حساب المجاميع والهدف مكرر أربع مرات ومتجاوز محرك السعرات
نفس حلقة الجمع موجودة في `Screens.kt:122-131` و`Screens.kt:468-477` و`AppViewModel.kt:266-273` (`consumedToday` بلا أي مستدعي) و`AppViewModel.kt:291-305`. والهدف بيتحسب في `computedTarget` (`AppViewModel.kt:258-264`) من `Nutrition` مباشرة، بينما `CalorieEngine.dailyTargets` (`CalorieEngine.kt:71-110`) — بحد أدنى آمن وBMR مقاس ومدخلات ناقصة صريحة — ملوش أي مستدعي في main. الأثر: أي إصلاح (زي F1) لازم يتكرر، وحد الأمان في المحرك مش مطبق فعليًا.
**Slice:** توحيد على CalorieEngine وحذف النسخ، مع قرار صريح: تطبيق floor/BMR المقاس ولا لا.

### F3 — عالي: الباركود والبحث الأونلاين والأوفلاين FTS من غير أي واجهة
`findBarcode/saveBarcode/recordBarcodeMiss/searchOfflineFoods` في الـViewModel (`AppViewModel.kt:342-346`) ملهمش مستدعي UI، و`searchOnlineFoods/refreshOnlineFoods` (`AppRepositories.kt:314-320`) ملهمش حتى wrapper في الـViewModel. شاشة الأكل بتبحث بـ`FoodParser` على قائمة foods المحملة بس (`Screens.kt:561-563`). يعني طبقة OFF كاملة (بحث شبكي، كاش، باركود، brand) موجودة ومختبرة لكن المستخدم ما يقدرش يوصلها، وتصريح INTERNET وبوابة الشبكة بيخدموا مسار ميت.
**Slice:** شاشة/قسم بحث OFF + إدخال باركود يدوي على الأقل، أو قرار حذف/تأجيل موثق وتقليص الصلاحيات.

### F4 — متوسط: Domain كامل غير موصول بالواجهة
- `CsvExport` (`CsvExport.kt:13`): تصدير CSV ملوش زر؛ `WeeklyBackup` بس هو المستعمل من AutoBackup.
- بروتوكولات الصيام: `fastProtocols` (`AppViewModel.kt:408`) بلا مستدعي، وكل بدء صيام بيبعت `protocolId=null` (`WellnessScreens.kt:535,610`) — الاختيار بالساعات بس.
- `StrengthTrends` (`StrengthTrends.kt:24`)، `Creatine/AchievementsCalendar` (`CreatineAchievements.kt:23,45`)، `CheckInRules/IntakeRules` (`MoodMedsCheckIn.kt:55,154`)، `OffClient/BarcodeCache` (`OffBarcode.kt:111,150`)، `HuaweiWatchBleManager` (`HuaweiWatchBleManager.kt:47`): تعريفات وتستات فقط، صفر مستدعي إنتاجي.
- LLM: `AssistantScreen(snapshot, laptopModel=null)` (`AssistantScreen.kt:40`) والمستدعي (`Screens.kt:338-341`) ما بيمررش نموذج، فـ`withOptionalModel` دايمًا بيرجع النص الأساسي. ده متسق مع إن #219 لسه مفتوح، بس لازم يتوثق كغير موصول مش ميزة.
**Slice:** جرد قرار لكل واحد: توصيل، حذف، أو تأجيل بissue — ومنع domain جديد من غير مستهلك.

### F5 — متوسط: حالة ما بتتحملش أو ما بتتحدثش
- تقويم النشاط: `activityDays` بيبدأ فاضي (`AppViewModel.kt:87`) و`refreshActivityCalendar` بيتنادى بس بعد `recordSleep` (`:451`)؛ فتح Progress أول مرة بيعرض تقويم فاضي رغم وجود بيانات، واستيراد Huawei ما بيحدثوش.
- آخر تمرين في المساعد: snapshot ما بيملاش `lastWorkoutLabel/DaysAgo` رغم إن `workoutHistory()` موجود (`AppViewModel.kt:384`) والتعليق `:313-314` بيقول مفيش accessor — تعليق قديم، فالمساعد دايمًا بيقول مفيش تمرين.
- انقلاب اليوم: `today` بيتثبت عند إنشاء الـViewModel (`AppViewModel.kt:81`) وبيتحدث بس مع تسجيل أكل/وصفة/معتادة أو فتح المساعد؛ تطبيق مفتوح عبر منتصف الليل بيعرض وجبات وحرق امبارح لحد أول تسجيل.
- `ActiveWorkoutScreen.kt:43` شاشة كاملة بلا مستدعي (الجيم الفعلي `GymWorkoutScreen`)، و`AppNavBar.onAssistantSelected` (`Screens.kt:186,290`) باراميتر ميت — التحديث بيحصل من MoreHub بس.
**Slice:** تحميل تقويم عند فتح Progress وبعد الاستيراد، ملء آخر تمرين، مؤقت/فحص انقلاب يوم، حذف الشاشة والباراميتر الميتين.

### F6 — منخفض/متوسط: أخطاء توصيل صغيرة بأثر بيانات
- هدف الماء: الشاشة بتعرض هدف اليوم المختار لكن الحفظ بيروح لليوم الحالي (`WellnessScreens.kt:151` مقابل `:76,96`) — تعديل هدف يوم ماضي بيغير هدف النهاردة بصمت.
- `saveProfile` بيكتب `targetKcalOverride=null` دايمًا (`AppViewModel.kt:154`)؛ أي تعديل بروفايل مستقبلي هيمسح تجاوز هدف محفوظ.
- fallback التابات `else -> BackupScreen` (`Screens.kt:358`) بيخفي أي مفتاح تاب غلط بدل ما يفشل بصوت، وbackup نفسه ملوش مدخل مباشر غير من الإعدادات.
- أخطاء صامتة: فشل snapshot المساعد بيتبتلع (`AppViewModel.kt:282-284`)، وفشل النسخ الأسبوعي `runCatching` بلا أثر (`Screens.kt:84-87`)، وحفظ وجبة/حذف/تعديل بلا معالجة خطأ في الـViewModel (`:158-205`) — الفشل بيبان كأن الزرار ما عملش حاجة.
**Slice:** إصلاح هدف الماء والبروفايل بتستات، وحالات خطأ مرئية للمسارات الصامتة.

### F7 — منخفض: BLE بيتخطى طبقة الـViewModel
`BleDevicePickerScreen` بينشئ `HrBleRepository` وبيكلم `BleSessionService` مباشرة (`BleDevicePickerScreen.kt:67,160-183`) وبيجمع `BleSessionService.state` الثابت. شغال، لكنه النمط الوحيد خارج VM/repository، وبيصعب التست واستبدال المصدر. الوزن نفسه بيوصل Room عبر `ScaleWeightIntake` وبيظهر من weights flow.
**Slice:** واجهة حالة BLE في الـViewModel أو توثيق الاستثناء.

## الخلاصة
الهيكل موصول فعلًا في المسارات اليومية (أكل، ماء، صيام، وزن/OCR، جيم، backup، إعدادات) والتحديث التلقائي من Room flows شغال. الفجوات مركزة: مجاميع يوم غلط/مكررة (F1/F2)، طبقات كاملة بلا واجهة (F3/F4)، وحالة تقويم/مساعد/انقلاب يوم (F5). أولوية الإصلاح: F1 ثم F3 ثم F5.

---

# تدقيق: المساعد والـLLM المحلي — main d1c766d7 (snapshot محلي فقط)

## الحكم على main
**مفيش LLM محلي على main أصلًا.** البحث في الـsnapshot كله عن `litertlm/LiteRT/LlmEngine/Commentary/.litertlm` طلع صفر نتائج عدا تعليق واحد في `domain/Assistant.kt:93`. مفيش dependency في `app/build.gradle.kts:97-131` (الموجود ML Kit OCR بس `:100`)، ومفيش ملف نموذج ولا كود تحميل/تشغيل محرك.

اللي موجود فعليًا مساعد قواعد (rules) على بيانات المستخدم المسجلة بس:
- `domain/Assistant.kt:6-15` snapshot بقيم nullable — «Null = not recorded, never invented».
- `Assistant.kt:23-35` تصنيف سؤال عربي/إنجليزي بكلمات مفتاحية لستة مواضيع؛ `Assistant.kt:38-88` إجابات حتمية من الـsnapshot (سعرات فاضلة = هدف − مأكول + محروق `:44-50`، ماكروز، مية، اتجاه وزن، تمرين، ملخص)، وغياب البيانات بيرجع مفاتيح «no_food/no_water/no_weight» بدل أرقام مخترعة.
- الشاشة `ui/AssistantScreen.kt:40-77`: chips + سؤال حر، وموصولة فعليًا من `ui/Screens.kt:338-341` بـ`vm.assistantSnapshot`، والـsnapshot بيتبني من وجبات/وزن/مية/هدف حقيقيين في `ui/AppViewModel.kt:288-331` (buildAssistantSnapshot)، مع تعليق صريح إن آخر تمرين بيبقى null لعدم وجود accessor بدل اختراعه.
- واجهة نموذج اختيارية موجودة كـseam بس: `LaptopModel` في `Assistant.kt:19-20` و`withOptionalModel` في `:90-96` — لكن مفيش أي تنفيذ لها، و`Screens.kt:340` بينادي الشاشة من غير `laptopModel` فالقيمة الافتراضية null دايمًا. يعني مسار «كوبري اللابتوب» غير مبني، زي ما الـmanifest نفسه بيقول `AndroidManifest.xml:5-7`.

## الحواجز والخصوصية على main
- الإجابة القواعدية دايمًا الأساس، وتعليق النموذج بيتلحق بس لو موجود وسليم، وأي استثناء بيرجع للإجابة الأصلية (`Assistant.kt:91-95`)، وده متغطي بـ`AssistantTest.modelAbsentOrNumericDegradesToRules`.
- رفض الأرقام: أي نص نموذج فيه رقم بيترفض كله (`Assistant.kt:94`) — فالنموذج مستحيل يحسب أو يدّعي kcal/ماكروز رقميًا عبر المسار ده.
- الخصوصية: الـprompt اللي بيتبعت للنموذج الاختياري هو سؤال المستخدم/نص الـchip بس (`AssistantScreen.kt:52,66,72`)، مش الـsnapshot الصحي. وبما إن مفيش تنفيذ نموذج، مفيش أي بيانات بتخرج أصلًا.
- الشبكة: إذن INTERNET معلن (`AndroidManifest.xml:8`) لمتصلين فقط (OFF + كوبري لابتوب غير مبني)، والاتصال الوحيد في الكود `data/HttpUrlTransport.kt:32` ورا `NetworkGate`. المساعد نفسه من غير شبكة ولا API key (`AssistantScreen.kt:38`).

## ملاحظات (severity)
1. **متوسطة — حاجز الأرقام قابل للتجاوز لغويًا:** `Assistant.kt:94` بيرفض الأرقام المكتوبة رموزًا بس؛ «كل خمسمائة سعر» أو «زود بروتينك الضعف» أو نصيحة طبية هتعدي. التأثير محدود دلوقتي لأن مفيش نموذج موصول، لكنه يبقى حاجزًا حقيقيًا لحظة توصيل أي نموذج. Slice مقترح: توسيع الرفض لكلمات الأعداد والوحدات الغذائية وحد طول، مع تستات، قبل أي توصيل نموذج.
2. **منخفضة — موضوع التمرين شبه ميت:** `lastWorkoutLabel` دايمًا null من الـViewModel، فإجابة WORKOUT دايمًا «no_workout» رغم وجود chip لها. Slice: accessor لسجل التمرين أو إخفاء الـchip لحد ما يتوصل.
3. **منخفضة — ملخص بيصفر الغائب:** `Assistant.kt:83-86` بيحول null لصفر في الملخص، عكس مبدأ «null = مش مسجل» في باقي المواضيع. Slice صغير: مفاتيح ملخص منفصلة للغياب.
4. **معلومة — تصنيف هش:** مطابقة substring (`Assistant.kt:25-33`) ممكن تلقط «وزن» جوه كلمات تانية وتفشل في صياغات مصرية غير مدرجة؛ مقبول لمساعد قواعد، ومتغطي جزئيًا بتست.

## PR #219 — ادعاءات غير متحققة من الـsnapshot (مش على main، base 1ba488fc)
المقترح: تعليق LiteRT-LM على الجهاز اختياري ومقفول افتراضيًا، ملف نموذج خارجي `.litertlm`، رفض ادعاءات رقمية/سرعة، وترقية Kotlin 2.0.21→2.2.21. ولا واحد من دول قابل للتحقق من snapshot main، والمخاطر اللي لازم تتحسم قبل الدمج:
- **ترقية Kotlin/KSP** أوسع من الـslice نفسه: ممكن تكسر Compose compiler/Room KSP/Roborazzi؛ لازم CI أخضر على merge result مش على base قديم، ويفضل فصلها في PR مستقل.
- **حجم وأداء على Huawei nova 9 SE:** dependency native + نموذج خارجي يعني APK أكبر وذاكرة/حرارة/بطارية غير مقاسة؛ ادعاء «سرعة» مرفوض في التصميم لكن زمن أول token وتحميل النموذج على الجهاز الحقيقي لسه بوابة قبول.
- **إدارة ملف النموذج:** مصدره، ترخيصه، سلامته (hash)، مكانه في التخزين، وحذفه؛ ملف خارجي من غير تحقق = سطح هجوم/فساد صامت.
- **الحواجز:** لازم يرث رفض الأرقام الحالي ويتوسع (ملاحظة 1 فوق)؛ والـprompt لو بقى فيه أعلام سلوكية بس من غير أرقام غذائية فده كويس خصوصيًا لكنه ادعاء PR مش حقيقة main.
- **الافتراضي المقفول** لازم يثبت بتست (كل فتح تطبيق = مقفول) وإن مفيش تحميل نموذج في الخلفية ولا شبكة جديدة؛ إذن INTERNET الحالي مبرره OFF/كوبري لابتوب، فأي استخدام شبكي للـLLM يحتاج قرار #125 منفصل.
- **قرار مطلوب من Jahs:** هل التعليق التحفيزي يستاهل ترقية toolchain + dependency native، ولا يتأجل لحد ما بوابات الجهاز (تثبيت/ميزان) تقفل؟ التوصية: تأجيل الدمج، وإعادة بناء الـPR على main الحالي بعد فصل ترقية Kotlin.

---
