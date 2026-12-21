# معمار التطبيق

المرجع: `main` عند `1ba488f` ‏(2026-12-21). هذه الوثيقة تصف البنية الموجودة، لا خطة مستقبلية.

## نظرة عامة

```text
Compose UI (ui/)
    │  حالة وأحداث
    ▼
AppViewModel + UiState
    │  استدعاءات مستودعات وقواعد
    ├──────────────► Domain rules (domain/)
    ▼
Repositories (data/repo/, data/)
    ├──────────────► Room / DataStore / assets / ملفات backup
    ├──────────────► Open Food Facts عبر مسارات بحث مقيدة
    └──────────────► BLE: ميزان/ساعة Huawei
```

التطبيق أحادي الوحدة (`app`)، Kotlin وJetpack Compose، وبيانات Room المحلية هي مصدر الحقيقة. لا حساب إلزامي ولا Firebase ولا اعتماد على Google Play Services.

## الطبقات

### الواجهة `ui/`

- `MainActivity.kt` نقطة الدخول.
- `AppViewModel.kt` و`UiState.kt` يجمعان حالة الشاشات والأفعال.
- `Content.kt` و`Screens.kt` و`ui/screens/` تحتويان شاشات اليوم واليومية والأهداف والتمرين والإعدادات واختيار BLE.
- شاشات متخصصة للأكل والوصفات والتقدم والعافية والمساعد واستيراد Huawei.
- `ui/theme/` يحتوي tokens وأشكالًا ومكونات وخطًا عربيًا؛ الاتجاه RTL وstart/end بدل left/right.

قاعدة مراجعة: الشاشة لا تحسب قيم تغذية من مصدر غير موثوق، ولا تستبدل غياب البيانات بصفر صامت.

### قواعد المجال `domain/`

وحدات Kotlin قابلة للاختبار غالبًا دون جهاز، منها:

- `Nutrition.kt` و`CalorieEngine.kt`: أهداف وسعرات وماكروز.
- `FoodParser.kt`: تحليل بحث/كميات عربية وترتيب النتائج وطي `USER_COPY` على أصلها.
- `OffBarcode.kt` و`OffSearch.kt`: تحقق وقراءة بيانات Open Food Facts وحدودها.
- `WaterFasting.kt`: ماء وصيام وتقويم.
- `RecipesQuickAdd.kt`: وصفات وإضافة سريعة ونسخ وجبات مع snapshots.
- `NetworkGate.kt`: قرار السماح/الحظر للشبكة.
- `Assistant.kt`: ملخص محلي من بيانات المستخدم.
- وحدات للتمرين والقوة وHuawei والمزاج/الأدوية والكرياتين.

السعرات تأتي من بيانات المصدر ولا تُعاد حسابها من الماكروز. أي LLM محلي، إن وُصل، للتعليق فقط.

### البيانات `data/`

- `AppDb.kt`: قاعدة Room وmigrations؛ المخططات في `app/schemas/`.
- `Entities.kt` و`Phase2Entities.kt` و`data/entity/`: نماذج التخزين. وجود أكثر من عائلة نماذج نقطة تدقيق مهمة؛ لا تفترض تزامنها دون دليل.
- `Daos.kt` و`OffSearchDao.kt`: استعلامات Room وcache البحث.
- `data/repo/AppRepositories.kt`: عمليات الأكل والبحث والتصحيح والنسخ الشخصية.
- `data/repo/GymRepository.kt` و`ActivityCalendar.kt`: تمرين ونشاط.
- `FoodCatalog.kt` و`FoodDatasetUpgrade.kt`: كتالوج محلي وترقية dataset مع حماية نسخ المستخدم.
- `Backup.kt` و`AutoBackup.kt` و`CsvExport.kt`: نسخ واستيراد وتصدير.
- `SettingsStore.kt`: إعدادات DataStore.
- `HttpUrlTransport.kt`: نقل HTTP لمسارات الشبكة الحالية.

هوية الأكل حساسة: تعديل صنف كتالوج/مصدر خارجي ينشئ `USER_COPY` مرتبطة بـ`copyOfId` ولا يعدل الأصل؛ الصنف اليدوي `MANUAL` يعدل في مكانه؛ نسخ صنف ينشئ `MANUAL` جديدًا.

### Bluetooth وHuawei `data/ble/`

- `HagridScaleLink.kt` و`HagridPacket.kt` و`HagridCrypto.kt`: جلسة وبروتوكول ميزان Huawei Scale 3 Pro.
- `HagridScaleReading.kt` و`ScaleWeightIntake.kt`: قراءة وتحويلها إلى سجل وزن مع منع التكرار.
- `HuaweiWatchBleManager.kt` و`HrBleRepository.kt` و`HeartRateFrames.kt`: ساعة/نبض.
- `BleDeviceStore.kt` و`BleSessionService.kt`: اختيار الجهاز وجلسة BLE.

لا يُكسر تشفير white-box ولا تُخترع قراءات. قيمة خطوات ساعة لا تُوثق قبل مطابقة وجه الساعة، وقراءة الميزان الحية تحتاج مطابقة جهاز محمد للإقفال.

## تدفقات رئيسية

### تسجيل أكل

بحث محلي/parser أو مصدر خارجي → اختيار صنف وكمية → snapshot لقيم الوجبة → حفظ Room → تحديث مجاميع اليوم. تصحيح قيم صنف مصدر ينشئ نسخة شخصية ويعيد معرفها للفورم حتى تصل القيم المصححة إلى الوجبة.

### تمرين دون اتصال

كتالوج وفيديوهات `res/raw` محلية → جلسة تمرين ومجموعات في Room → تقدم واتجاهات. الشبكة ليست شرطًا داخل الجيم.

### وزن من الميزان

اختيار BLE → مصافحة Hagrid → قراءة حية/مخزنة → تحقق ومنع تكرار → حفظ وزن ودهون في سجل الوزن. تكوين الجسم الأوسع يمكن إدخاله من تقرير Huawei Health؛ OCR ليس جزءًا مثبتًا من مرجع هذه الوثيقة.

### نسخ احتياطي

تصدير JSON/CSV إلى ملف يختاره المستخدم واستيراد لاحق. على المدقق حصر الجداول والإعدادات المشمولة فعليًا في `Backup.kt` واختبارات round-trip، لا افتراض نسخة شاملة من اسم الميزة.

## الأذونات والشبكة

المانيفست يطلب، بحسب المسار، الإنترنت وBluetooth scan/connect والأذونات القديمة والموقع الدقيق والإشعارات وإعادة التشغيل وخدمة أمامية لأجهزة متصلة. كل إذن يحتاج تبريرًا وطلبًا في سياقه وبديلًا عند الرفض.

Open Food Facts مصدر خارجي اختياري للبحث/الباركود، مع cache وحدود معدل في الكود. لا تُرفع بيانات صحية شخصية كجزء من بحث أكل، ولا تُستخدم صور OFF دون مراجعة ترخيص/سياسة المصدر.

## الاختبارات وCI

- `app/src/test/`: JUnit وRobolectric وCompose UI tests وRoborazzi screenshots.
- `app/src/androidTest/`: اختبارات instrumented وتشغيل فيديو وجولة شاشات.
- `.github/workflows/android.yml`: بناء واختبارات.
- `apk-proof.yml`: إثبات APK وحجمه/بصمته بحسب مخرجات التشغيل.
- `screen-tour.yml`: جولة شاشات.
- `release-apk.yml` و`evidence-publish.yml`: إصدار وأدلة.

CI الأخضر يثبت البناء والاختبارات في بيئته، لا تجربة Huawei الحقيقية ولا مطابقة أجهزة BLE.

## مخاطر تدقيق ذات أولوية

1. عائلتا نماذج بيانات واحتمال ازدواج/عدم تزامن.
2. تغطية backup/restore وmigrations على بيانات حقيقية.
3. مخطط Room `6.json` ومصدر توليده؛ تحقق أنه ناتج المترجم في البناء الحالي.
4. مسارات domain موجودة بلا وصول واجهة كامل.
5. أذونات واسعة أو خدمة BLE تعمل أكثر من الحاجة.
6. تسرب بيانات صحية إلى logs أو screenshots أو artifacts.
7. تراخيص الأصول والفيديوهات والبيانات الخارجية وإسنادها.
8. اختلاف أرقام/اتجاه RTL بين الشاشات واختبارات لقطات غير مستقرة.
