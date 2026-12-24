# تدقيق سلامة البيانات — fitness-system

## النطاق والمنهج

- المصدر الوحيد: snapshot محلي في `~/workspace/fitness-audit-2026-12-24/src`، وهو حالة main `d1c766d7` كما في التدقيق السابق.
- لم تُستخدم شبكة أو GitHub أو أي provider، ولم يُعدَّل كود التطبيق.
- فُحصت Room schema والـmigrations، النسخ الاحتياطي والاستعادة، التحقق من الاستيراد، مسارات الفساد، `needsReview`، كاش OFF/USDA، استيراد Huawei، واستقبال قراءات الميزان.
- المسارات في الأدلة نسبية إلى `app/src/` داخل الـsnapshot.
- الخطورة: **عالية** = فقد/فساد بيانات أو تعطل متكرر محتمل؛ **متوسطة** = بيانات خاطئة/مكررة أو استعادة ناقصة؛ **منخفضة** = هشاشة أو وزن/لبس بلا أثر مباشر غالبًا.

## الحكم المختصر

الهيكل الأساسي جيد: Room v6 بسلسلة migrations كاملة 1→6، بلا destructive fallback، والنسخة schema 4 تصدّر جداول الـ37 entity كلها داخل transaction، والاستعادة الخام داخل transaction وتتحقق من أسماء الجداول والأعمدة وعرض الصفوف قبل الحذف.

لكن **لا توجد بوابة سلامة كاملة قبل الاستعادة**: ملف ناقص الجداول أو معدَّل القيم قد يُقبل وينتج قاعدة غير متسقة منطقيًا. كذلك توجد مسارات فساد JSON تعيد الفشل كل فتح، واستيراد Huawei يكرر الوزن عند إعادة الاستيراد، ومنع تكرار الميزان غير ذرّي. هذه هي أولويات الإصلاح.

## نقاط قوة مثبتة بالقراءة

1. **Room**: الإصدار ثابت واحد v6 و`exportSchema=true` في `main/java/com/mohammad/sport/data/AppDb.kt:11-56`، والـmigrations الخمس مسجلة في `AppDb.kt:627` وتُمرر كلها للباني في `AppDb.kt:658-666`. لا يوجد `fallbackToDestructiveMigration` في الـsnapshot.
2. **التصدير**: `AppRepository.exportJson` يعمل داخل `db.withTransaction` في `main/java/com/mohammad/sport/data/repo/AppRepositories.kt:288-301`، و`Backup.exportTables` يقرأ الجداول من `sqlite_master` ويستبعد internals وظلال FTS في `main/java/com/mohammad/sport/data/Backup.kt:190-222`.
3. **الاستعادة الخام**: فحص duplicate/unknown tables والأعمدة وعرض الصف قبل الحذف في `Backup.kt:225-235`، ثم الحذف والإدخال داخل transaction الاستعادة في `Backup.kt:107-123`.
4. **تثبيت التغذية التاريخية**: مسار النسخ القديمة يصنع nutrition snapshot قبل الكتابة فوق صنف متعارض في `Backup.kt:126-145`، وترقية dataset تفعل الشيء نفسه في `main/java/com/mohammad/sport/data/FoodDatasetUpgrade.kt:42-49`.
5. **Huawei wellness**: صف واحد لكل يوم بفهرس فريد في `main/java/com/mohammad/sport/data/entity/DailyWellnessEntity.kt:18`، والدمج يحافظ على القيم غير الموجودة في الاستيراد في `main/java/com/mohammad/sport/data/repo/ActivityCalendar.kt:59-76`.
6. **الميزان**: رفض الوزن غير المنتهي/خارج 20–400 كجم والقراءات الأقدم من النافذة في `main/java/com/mohammad/sport/data/ble/ScaleWeightIntake.kt:83-98`.

---

## النتائج

### DI-01 — عالية: الاستعادة الخام تقبل مجموعة جداول جزئية وتترك قاعدة مختلطة

`restoreRawTables` يتحقق أن كل جدول وارد معروف وأن أعمدته مطابقة، لكنه لا يتحقق أن الملف يحتوي **مجموعة الجداول الكاملة المتوقعة** في `Backup.kt:225-235`. بعدها يحذف ويعيد فقط الجداول الواردة في `Backup.kt:236-246`.

الأثر: نسخة schema 4 حُذف منها جدول واحد — يدويًا أو بتلف/اقتطاع منطقي — لا تُرفض؛ تُستبدل باقي الجداول وتبقى بيانات الجدول الغائب من الحالة الحالية. قد تنشأ مراجع منطقية يتيمة لأن أغلب العلاقات ليست FK أصلًا، ولا يوجد `PRAGMA foreign_key_check` أو فحص مراجع منطقية بعد الإدخال.

كذلك أي `tables` غير فارغة تُعامل كاستعادة خام حتى لو كان `schema` أقل من 4، لأن القرار في `Backup.kt:114-123` لا يربط الجداول برقم schema، و`decode` في `Backup.kt:101-105` لا يتحقق من `app` ولا من اتساق `schema/tables/usualMeal`.

**الإصلاح المقترح:** قبل أي حذف، اشترط `schema == 4` للمسار الخام، و`app == "sport-system"`، ومجموعة أسماء مساوية تمامًا للجداول الحالية المتوقعة؛ ثم `foreign_key_check` وفحوص مراجع منطقية للوجبات/الوصفات/الجيم قبل commit.

### DI-02 — عالية: قيم الخلايا الخام لا تُتحقق دلاليًا أو نوعيًا بما يكفي

التحقق الحالي شكلي: اسم الجدول، الأعمدة بالترتيب، وعرض الصف في `Backup.kt:228-234`. تحويل الخلية في `Backup.kt:249-257` يقبل أي نص/رقم تقريبًا:

- `int` و`real` بلا قيمة يؤديان إلى `!!` واستثناء غير موصوف.
- بايتات blob خارج 0..255 تُلفّ بصمت عبر `toByte()` بدل الرفض.
- نص يمكن أن يدخل عمودًا رقميًا بفضل SQLite type affinity، ورقم يمكن أن يدخل عمود نص/JSON؛ قد لا يظهر الفساد إلا عند قراءة Room أو converter لاحقًا.
- لا حدود لقيم مثل الوزن، الجرامات، kcal، التواريخ، الحالات، أو JSON داخل `aliasesAr/needsReviewIds/sourceDigestsJson`.
- لا checksum أو توقيع أو حتى تحقق أن DTOs المكررة في أعلى الملف تطابق `tables`؛ عند وجود `tables` تُتجاهل DTOs عمليًا في `Backup.kt:114-123`.

الأثر: ملف معدَّل أو تالف جزئيًا قد «ينجح» في الاستيراد ثم يكسر شاشات أو حسابات، بدل رفضه كاملًا قبل لمس البيانات.

**الإصلاح المقترح:** validator قبل الحذف يفحص نوع كل خلية مقابل نوع العمود، حدود المجال، JSON القابل للفك، والمراجع؛ وأضف checksum للملف للكشف عن التلف العرضي على الأقل.

### DI-03 — عالية: النسخة لا تشمل كل حالة التطبيق، و#246 لا يغلق الفجوة كلها وحده

`BackupFile` في `Backup.kt:66-84` يحتوي Room tables وقالب الوجبة المعتادة فقط. خارج النسخة:

- إعدادات DataStore: إزاحات الهجري ومفتاح الأسماء العربية في `main/java/com/mohammad/sport/data/SettingsStore.kt:24-29` وملفها في `SettingsStore.kt:89-97`.
- أجهزة BLE المختارة في `main/java/com/mohammad/sport/data/ble/BleDeviceStore.kt:19-25` وملفها في `BleDeviceStore.kt:60-67`.
- مجلد النسخ الخارجي ووقت آخر كتابة في `main/java/com/mohammad/sport/data/ExternalBackup.kt:14-17`.
- وقت آخر نسخة داخلية في `main/java/com/mohammad/sport/data/AutoBackup.kt:20-22`.
- ملفات/صور تقارير الوزن نفسها؛ النسخة تحمل `reportImageUri` فقط في `Backup.kt:57-64`، وهو مرجع قد لا يعمل على جهاز آخر.

هذا هو أصل #238/PR #246 بالنسبة لإعدادات DataStore. الـPR نفسه ليس داخل الـsnapshot، لذلك لم يُدقق كوده هنا. شرط قبوله من منظور سلامة البيانات: التحقق من `AppSettings.hasValidHijriOffsets()` في `SettingsStore.kt:42-45` **قبل** كتابة الجداول أو الإعدادات، لأن كتابة offset خارج ‎-2..2‎ أو سنة مكررة ستجعل كل قراءة لاحقة ترمي `CorruptionException` من `SettingsStore.kt:61-64`. كما يجب توثيق أن BLE/prefs/الصور ما زالت خارج النسخة إن لم تُضف.

### DI-04 — عالية: فساد JSON صغير قد يعطّل التصدير أو تحديث dataset أو قراءة الأكل كل مرة

- `UsualMealStore.read()` يفك JSON بلا `try` في `main/java/com/mohammad/sport/data/UsualMeal.kt:32-34`. والتصدير يستدعي `backupItems()` داخل بناء النسخة في `AppRepositories.kt:297`، فيفشل التصدير كله بسبب قالب وجبة تالف. والاستيراد يقرأ السابق قبل transaction في `Backup.kt:109-112`، فيُحجب حتى لو كانت جداول النسخة سليمة.
- `FoodConverters.decodeStringList` بلا حماية في `main/java/com/mohammad/sport/data/FoodConverters.kt:11-13`؛ `aliasesAr` أو `needsReviewIds` تالفة في صف واحد قد توقع قراءة الجدول/الـflow.
- `sourceDigestsJson` يُفك بلا حماية في `FoodDatasetUpgrade.kt:25`؛ الفشل يُلتقط في الواجهة كرسالة عامة في `main/java/com/mohammad/sport/ui/AppViewModel.kt:137-149`، لكنه يتكرر كل فتح ولا يصلح الحالة.
- DataStore serializers ترمي `CorruptionException` في `SettingsStore.kt:55-64` و`BleDeviceStore.kt:32-37`، ولا يوجد `CorruptionHandler` عند إنشاء أي منهما في `SettingsStore.kt:91-96` و`BleDeviceStore.kt:62-65`. مستهلك الإعدادات `stateIn` بلا `catch` في `AppViewModel.kt:65-66`، ومستهلك BLE يجمع بلا حماية في `main/java/com/mohammad/sport/data/ble/BleSessionService.kt:81-100`.

**الإصلاح المقترح:** عزل الفساد بدل إسقاط المسار كله: قالب وجبة تالف يُحجر ويُصدَّر الباقي مع تحذير؛ converters ترجع قائمة فارغة مع تسجيل/علم إصلاح؛ digests تالفة تُعاد بناؤها بحذر دون الكتابة فوق تعديلات المستخدم؛ و`ReplaceFileCorruptionHandler` أو مسار إصلاح صريح لـDataStore.

### DI-05 — متوسطة/عالية: إعادة استيراد Huawei تكرر الوزن، والدمج اليومي قد يرجع ببيانات أقدم

قيم wellness محمية نسبيًا بصف يوم واحد، لكن الوزن يُحفظ بـUUID جديد في كل مرة في `main/java/com/mohammad/sport/ui/Screens.kt:783-793`. لا توجد هوية مصدر/تاريخ/قيمة أو فحص تكرار قبل `saveWeight`. إعادة استيراد الملف نفسه، أو وجود المسودة نفسها في أكثر من JSON داخل zip، أو ظهور object أب وابن بالحقول نفسها أثناء المشي المتداخل في `main/java/com/mohammad/sport/domain/HuaweiImport.kt:109-122`، كلها تصنع صفوف وزن مكررة.

في المقابل `saveImportedReading` في `ActivityCalendar.kt:49-77`:

- لا يتحقق من حدود steps/HR/sleep بنفسه؛ يعتمد على أن المستدعي مرّ عبر `HuaweiDraft.validate`.
- لا يقارن `updatedAt` الحالي؛ استيراد أقدم قد يكتب فوق قيمة أحدث أو يدوية.
- يغيّر `source` دائمًا إلى `HUAWEI_IMPORT` حتى لو كان الصف يدويًا وفيه نوم يدوي.
- لا توجد transaction واحدة تجمع وزن draft وwellness draft في `Screens.kt:776-802`؛ فشل في المنتصف يترك استيرادًا جزئيًا، وعدد «اتحفظ» قد لا يعكس كل ما كُتب فعليًا إذا حدث استثناء لاحق.

**الإصلاح المقترح:** هوية idempotent للوزن المستورد أو فحص `(date, weight, source)` مع قرار صريح للقراءات المتعددة في اليوم، deduplicate للمسودات قبل العرض، تحقق حدود داخل repository، وعدم الكتابة فوق صف أحدث إلا بتأكيد/قاعدة مصدر واضحة.

### DI-06 — متوسطة: تحقق Huawei شكلي في التاريخ والوحدات، وحدود حجم غائبة

- `HuaweiDraft.validate` يفحص شكل التاريخ regex فقط في `HuaweiImport.kt:27-36`؛ تاريخ مثل `2026-02-31` يمر ثم يُترك عند الحفظ، والتاريخ المستقبلي مقبول.
- `isoDate` يقبل أول 10 أحرف إذا بدت ISO في `HuaweiImport.kt:154-166`، ويحوّل timestamps بـUTC لا بمنطقة المستخدم، ما قد ينقل القراية ليوم مجاور.
- النوم فوق 1440 يُفترض milliseconds في `HuaweiImport.kt:147-149`؛ لو المصدر seconds فالقيمة تنهار إلى دقائق صغيرة/صفر. و`heartRate` العام يُعامل كـresting HR في `HuaweiImport.kt:95`، والوزن يُفترض kg دائمًا في `HuaweiImport.kt:96`.
- الكسور في steps/sleep/HR تُقتطع بـ`toInt()` في `HuaweiImport.kt:138-141`.
- CSV لا يدعم حقولًا مقتبسة متعددة الأسطر، وBOM قد يكسر اسم عمود `date` لأن التطبيع في `HuaweiImport.kt:64-71` لا يزيله.
- قراءة الملف وzip كلها في الذاكرة بلا حد حجم/عدد entries/حجم مفكوك في `main/java/com/mohammad/sport/ui/HuaweiImportScreen.kt:45-69` و`HuaweiImport.kt:172-194`؛ zip bomb أو JSON عميق قد يسبب OOM/stack overflow. كذلك لا يُلتقط إلا `ZipException`، لا أخطاء IO الأخرى.

هذه ليست كلها مؤكدة على تصدير Huawei الحقيقي؛ التعليق نفسه يقول إن شكل JSON غير مؤكد من ملف المستخدم في `HuaweiImport.kt:87-90`. لذلك لا ينبغي «تخمين» وحدات جديدة، بل رفض/عرض الغموض للمستخدم.

### DI-07 — متوسطة/عالية: منع تكرار الميزان غير ذرّي ولا يحفظ هوية القياس

`ScaleWeightIntake.accept` يقرأ كل الأوزان، يقرر، ثم يُدخل في خطوات منفصلة في `ScaleWeightIntake.kt:52-64`، و`RoomWeightStore` لا يضعها في transaction في `ScaleWeightIntake.kt:102-107`. خدمة BLE تطلق coroutine لكل قراءة في `BleSessionService.kt:129-141` و`BleSessionService.kt:150-154`؛ قراءتان متزامنتان قد تريان الحالة نفسها وتُدخلا معًا.

قاعدة التكرار نفسها في `ScaleWeightIntake.kt:93-97` هي «نفس اليوم ووزن ضمن 0.05 كجم» فقط:

- اهتزاز/إعادة إرسال بفارق أكبر من 0.05 في اليوم نفسه يصنع تكرارًا.
- قياس مشروع ثانٍ قريب الوزن في اليوم نفسه يُرفض كتكرار، ونسبة دهون جديدة مع الوزن نفسه تضيع.
- لا يُحفظ وقت القياس أو معرّف جهاز/قياس؛ الصف يحمل اليوم فقط في `ScaleWeightIntake.kt:55-62`، فلا يمكن لاحقًا التمييز بين إعادة إرسال وقياسين حقيقيين.
- timestamp مستقبلي مقبول؛ الفحص يرفض القديم فقط في `ScaleWeightIntake.kt:91-93`.
- `recent()` يجلب كل سجل الوزن في `ScaleWeightIntake.kt:104`، وهو صحيح وظيفيًا لكنه يتدهور مع نمو السجل.

**الإصلاح المقترح:** transaction أو mutex حول decide+insert كحد أدنى، ورفض المستقبل بهامش صغير، ثم هوية قياس/وقت في schema لاحقة إن أمكن.

### DI-08 — متوسطة: `needsReview` قائمة بلا حسم وبلا سبب، وقد تبقى بعد زوال سببها

الترقية تضيف ids إلى pending عند تعديل المستخدم أو غموض legacy أو حذف صنف V2 في `FoodDatasetUpgrade.kt:50-83`، وتحفظ ids فقط في `FoodDatasetUpgrade.kt:85-89`. الواجهة تعرض الأسماء فقط في `main/java/com/mohammad/sport/ui/Content.kt:356-363`، ولا يوجد إجراء قبول/رفض/ربط بديل في الـsnapshot.

كذلك إذا كان إصدار dataset هو نفسه، ترجع الترقية فورًا في `FoodDatasetUpgrade.kt:19-20` دون إعادة تقييم pending أو إصلاح صفوف ناقصة. فإذا أعاد المستخدم الصف لقيم الكتالوج، أو حُذف الصف، تبقى المراجعة حتى إصدار dataset جديد، وربما بعده لأن pending تُحمل كما هي في `FoodDatasetUpgrade.kt:26`.

ملحوظة أدق: digest في `FoodDatasetUpgrade.kt:107-113` لا يشمل `copyOfId`، وsnapshot id مشتق منه في `FoodDatasetUpgrade.kt:92-95` مع `insertIfAbsent`. صفان يختلفان في `copyOfId` فقط قد يتشاركان snapshot، فيبقى ربط النسخة الأولى. الأثر محدود لأن قيم التغذية نفسها، لكنه خلل هوية.

### DI-09 — متوسطة: كاش البحث يكتب ما لا يقرأ، وحداثته قد تكذب

- `resultJson` يُكتب في `main/java/com/mohammad/sport/data/OffSearchRepository.kt:110-117`، ولا يوجد قارئ إنتاجي له؛ البحث الفعلي يرتب `off_product` في `OffSearchRepository.kt:36-55`. إذن الكاش المكرر وزن في DB والنسخة الاحتياطية، وفساده غير مؤثر فقط لأنه ميت.
- `isFresh` يقارن `clock() - fetchedAt < TTL` في `OffSearchRepository.kt:68-71`؛ `fetchedAt` مستقبلي يجعل الفرق سالبًا ويبقى «حديثًا» حتى يتجاوز الساعةُ المستقبلَ + 7 أيام.
- لا يُستدعى حذف ما بعد TTL؛ `deleteQueriesOlderThan` موجود في `main/java/com/mohammad/sport/data/OffSearchDao.kt:33-34` بلا مستدعي إنتاجي ظاهر. التقليم يحدث فقط عند store ناجح في `OffSearchRepository.kt:118-119`.
- `store` ليس transaction واحدة: upsert منتجات، upsert query، ثم trim في `OffSearchRepository.kt:92-120`. فشل في المنتصف يترك حداثة بلا منتجات أو منتجات بلا حداثة.
- `REPLACE` على `off_product` في `OffSearchDao.kt:21-22` مع كيان جزئي مبني في `OffSearchRepository.kt:94-109` قد يمسح حقولًا أغنى سابقة مثل `rawJson` وquantity/fiber/sugar/salt وlastModified.
- منتجات بلا barcode لا تُخزن في `OffSearchRepository.kt:109`، لكن query يُعلَّم حديثًا؛ وماكروز ناقصة تتحول إلى `0.0` عند الترتيب في `OffSearchRepository.kt:135-137`.
- ترتيب الكاش يمرر `brand=null` للسكور في `OffSearchRepository.kt:127` رغم تخزين البراند وعرضه، فبحث البراند أضعف من البيانات الموجودة.

### DI-10 — متوسطة: مسار الاستعادة القديم يدمج ويكتب فوق صفوف بلا تحقق كافٍ

عند غياب `tables`، الاستعادة ليست استبدالًا بل دمج:

- profile يُكتب فوق الحالي في `Backup.kt:125`.
- foods تُستبدل بـ`insertAll` ذي `REPLACE` في `Backup.kt:139` و`main/java/com/mohammad/sport/data/Daos.kt:55-56`.
- meals وweights تُدخل بـ`REPLACE` في `Daos.kt:81-82` و`Daos.kt:109-110`، فتكرار id داخل الملف أو تعارضه مع الحالي يكتب فوقه بصمت. duplicate foods فقط هو المفحوص في `Backup.kt:129-130`.
- لا تحقق من finite/range للجرامات والوزن والماكروز والتواريخ في DTOs أو `toFood/toMeal/toWeight` في `Backup.kt:260-277`.
- وجود nutrition food يُفحص في `Backup.kt:140-145`، لكن `foodId` نفسه قد يكون يتيمًا ما دام nutrition موجودًا.
- قالب الوجبة يُكتب في SharedPreferences قبل commit قاعدة البيانات في `Backup.kt:113-150`؛ rollback البرمجي موجود، لكن موت العملية بين كتابة prefs وcommit يترك القالب والقاعدة من نسختين مختلفتين.

### DI-11 — متوسطة: كتابة النسخ الأسبوعية/الخارجية غير ذرّية وبلا تحقق بعد الكتابة

- النسخة الداخلية تكتب مباشرة فوق ملف اليوم نفسه بـ`writeText` في `AutoBackup.kt:33-38`؛ انقطاع أثناء الكتابة قد يفسد النسخة الجيدة السابقة لليوم نفسه. لا temp file ولا rename ذرّي ولا fsync ولا إعادة decode للتحقق.
- حذف النسخ القديمة يتجاهل نتيجة `delete()` في `AutoBackup.kt:41-49`، ووقت آخر تشغيل يُسجل بعدها في `AutoBackup.kt:36-37`.
- النسخة الخارجية تنشئ المستند قبل توليد JSON في `ExternalBackup.kt:48-55`؛ فشل التوليد/فتح stream يترك ملفًا فارغًا/جزئيًا، ولا يوجد prune خارجي.
- الاستيراد اليدوي يقرأ الملف كله بـ`readText` بلا حد حجم في `main/java/com/mohammad/sport/ui/BackupIo.kt:32-40`، ما يعرض العملية لـOOM مع ملف ضخم/خاطئ.
- `allowBackup="true"` بلا قواعد استبعاد ظاهرة في `main/AndroidManifest.xml:31-37`؛ قرار خصوصية/اتساق لنسخ Android يجب أن يكون واعيًا، خصوصًا مع قاعدة صحية وملفات DataStore/prefs متعددة قد لا تُلتقط كلقطة واحدة.

### DI-12 — متوسطة: قيود schema أضعف من العلاقات المنطقية، واختلاف fresh/migrated

- FK الحقيقية موجودة لوصفات ومكوناتها/خطواتها وجلسة الصيام فقط في `main/java/com/mohammad/sport/data/Phase2Entities.kt:101-112` و`Phase2Entities.kt:127-138` و`Phase2Entities.kt:175-185`. علاقات مثل meal→food/nutrition، gym set→session، food variant→food، وكل جداول swarm بلا FK.
- لا check constraints عامة للقيم؛ مثال water amount له check في SQL الترقية `AppDb.kt:226-234`، لكن entity في `Phase2Entities.kt:146-156` لا يعلنه، فيختلف ما تفرضه قاعدة مُرقّاة عما تفرضه تنصيبة جديدة.
- triggers FTS/الصيام خارج schema Room وتُضمن في `onOpen` في `AppDb.kt:291-321`. لكن `ensureFtsSyncTriggers` يتحقق من trigger الإدخال فقط في `AppDb.kt:324-340`؛ لو غاب trigger تحديث/حذف وحده فلن يُصلح، وقد يبقى FTS قديمًا.
- لو وُجدت جلستا صيام نشطتان قبل إنشاء triggers، إنشاء trigger لا يصلح المخالفة القائمة.
- جداول swarm الميتة/المزدوجة ما زالت داخل 37 entity في `AppDb.kt:35-52` وتُصدَّر في كل نسخة، ما يزيد الحجم وسطح الاستعادة ولبس مصدر الحقيقة.

### DI-13 — منخفضة/متوسطة: حدود migrations والاختبارات

- لا توجد schema JSON داخل الـsnapshot، واختبار السلسلة نفسه يقر بأن 1→2 و2→3 لا يُنفذان من قاعدة v1 لغياب `1.json/2.json` في `test/java/com/mohammad/sport/data/AppDbChainMigrationTest.kt:16-25`. إذن أقدم مسار ترقية غير مثبت هنا.
- اختبار 3→4 و4→5 و5→6 موجود، لكن لا اختبار فساد/استعادة جزئية/قيم خام خاطئة، ولا إعادة استيراد Huawei للوزن، ولا تزامن قراءات ميزان.
- اختبار النسخة الكاملة يثبت round-trip لصفوف قليلة وعدد الجداول في `test/java/com/mohammad/sport/data/BackupAllTablesTest.kt:40-65`، لكنه لا يثبت رفض ملف ناقص/معدَّل ولا استعادة كل جدول ببيانات ممثلة ولا FTS بعد الاستعادة.
- `sqlite_sequence` مستبعد لأنه يبدأ بـ`sqlite_` في `Backup.kt:196-205`؛ بعد استعادة على جهاز جديد قد تُعاد استعمال IDs autoincrement التي حُذفت قبل التصدير، وهو خطر مرجعي محدود خصوصًا لمعرّفات الوصفات المحفوظة في `meal_entry.source_id`.
- أعمدة الاستعادة يجب أن تطابق الترتيب الحالي تمامًا في `Backup.kt:231`، ولا تحمل النسخة رقم Room schema؛ إضافة عمود مستقبلًا قد تجعل نسخة قديمة غير قابلة للاستعادة بدل ترقيتها/ملء default.

## أولوية إصلاح مقترحة

1. **بوابة استعادة صارمة قبل الحذف**: مجموعة جداول كاملة، schema/app، أنواع وحدود وJSON ومراجع، وchecksum؛ واختبارات ملف ناقص/معدَّل/جزئي.
2. **إغلاق فجوة الحالة خارج Room**: إعدادات #246 مع تحقق Hijri قبل أي كتابة، وقرار صريح لـBLE/prefs/صور التقارير.
3. **عزل الفساد**: usual meal وconverters وdigests وDataStore corruption handlers، حتى لا يعطل JSON صغير التصدير/الفتح.
4. **Idempotency للاستيراد والميزان**: وزن Huawei، deduplicate مسودات، حدود داخل repository، وtransaction/mutex لقراءات الميزان.
5. **كتابة نسخ ذرّية**: temp + rename + decode/checksum بعد الكتابة، وحد حجم للاستيراد.
6. **تنظيف كاش/قيود**: حذف أو قراءة `resultJson`، إصلاح TTL المستقبلي، وFK/checks أو فحوص منطقية مكافئة عند الاستعادة.

## حدود هذا التدقيق

- قراءة ثابتة فقط؛ لم تُشغَّل اختبارات أو بناء أو جهاز أو ميزان أو استيراد فعلي.
- assets وschema JSON المصدّرة غير موجودة في الـsnapshot، فلم تُتحقق identity hashes ولا محتوى dataset الفعلي.
- PR #246 والـPRs المفتوحة الأخرى ليست على main الـsnapshot؛ ذُكر #246 كفجوة/شرط قبول فقط، ولم يُدَّعَ فحص diff الخاص به.
- شكل تصدير Huawei الحقيقي غير مؤكد من ملف المستخدم كما يقر الكود؛ ملاحظات الوحدات/الحقول مخاطر تحقق، لا إثبات أن ملفه الحالي ينتجها.
- سلوك Android backup الفعلي على Huawei/EMUI، وذرة كتابة SAF، وتزامن BLE على الجهاز، كلها تحتاج تحققًا حيًا.
