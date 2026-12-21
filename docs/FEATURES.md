# قائمة المميزات وحالتها

المرجع: `main` عند `1ba488f` ‏(2026-12-21). التصنيف هنا محافظ:

- **موجود**: الكود والواجهة أو المسار الأساسي موجودان في `main`.
- **موجود/يحتاج جهاز**: الكود موجود، لكن الإقفال يحتاج تجربة على جهاز محمد أو جهازه الطرفي.
- **جزئي/مراجعة**: يوجد أساس، لكن لا يُدّعى اكتماله قبل تدقيق النطاق والتجربة.

| المجال | الميزة | الحالة | الدليل الرئيسي |
|---|---|---|---|
| التهيئة | بيانات أساسية وهدف ونشاط | موجود | `ui/UiState.kt`، `domain/Nutrition.kt` |
| التغذية | سعرات وماكروز اليوم والهدف | موجود | `ui/screens/DashboardScreen.kt`، `domain/Nutrition.kt` |
| الأكل | بحث عربي وparser كميات ووحدات | موجود | `domain/FoodParser.kt`، `FoodParserTest.kt` |
| الأكل | قاعدة أكل مصرية محلية وتحديث dataset | موجود | `data/FoodCatalog.kt`، `data/FoodDatasetUpgrade.kt` |
| الأكل | بحث Open Food Facts وcache وحدود معدل | موجود | `data/OffSearchRepository.kt`، `domain/OffSearch.kt` |
| الأكل | باركود Open Food Facts | موجود | `domain/OffBarcode.kt`، `OffBarcodeTest.kt` |
| الأكل | وجبة معتادة واقتراح حسب الوقت | موجود | `data/UsualMeal.kt`، `UsualMealTest.kt` |
| الأكل | وصفات وإضافة سريعة ونسخ وجبة | موجود | `domain/RecipesQuickAdd.kt`، `ui/RecipesScreen.kt` |
| الأكل | صنف يدوي `MANUAL` وتسجيل فوري | موجود | `ui/Content.kt`، `ManualFoodTest.kt` |
| الأكل | نسخ صنف موجود إلى صنف يدوي | موجود | PR #216، `CopyFoodTest.kt` |
| الأكل | تعديل قيم عدة أصناف في شاشة واحدة | موجود | PR #214، `ui/BulkFoodEdit.kt` |
| الأكل | نسخة شخصية `USER_COPY` مرتبطة بالأصل دون تعديله | موجود | PR #203، `data/Entities.kt` |
| الأكل | بحث نصي يعرض النسخة الشخصية بدل أصلها | موجود | PR #213، `domain/FoodParser.kt` |
| الأكل | حفظ brand من الباركود وتقسيم حد البحث بين المصادر | موجود | PR #199، `data/repo/AppRepositories.kt` |
| الجسم | وزن ودهون وعضل وماء وعظم وBMR يدويًا | موجود | `data/Entities.kt`، `ui/ProgressScreen.kt` |
| الجسم | قراءة Huawei Scale 3 Pro عبر Hagrid وحفظ الوزن والدهون | موجود/يحتاج جهاز | PR #198، `data/ble/HagridScaleLink.kt`، `data/ble/ScaleWeightIntake.kt` |
| الجسم | استيراد Huawei للنوم/النبض/الخطوات والبيانات الصحية | جزئي/مراجعة | `domain/HuaweiImport.kt`، `ui/HuaweiImportScreen.kt` |
| العافية | ماء وصيام وتقويم هجري | موجود | `domain/WaterFasting.kt`، `WaterFastingTest.kt` |
| العافية | مزاج وأدوية وcheck-in وكرياتين وإنجازات | جزئي/مراجعة | `domain/MoodMedsCheckIn.kt`، `domain/CreatineAchievements.kt` |
| التمرين | كتالوج تمارين وفلاتر مجموعات عضلات | موجود | `ui/Exercises.kt`، `ExerciseFilterTest.kt` |
| التمرين | فيديوهات محلية دون اتصال | موجود/يحتاج جهاز | `res/raw/exercise_*.mp4`، `ExercisePlaybackTest.kt` |
| التمرين | جلسة جيم وتسجيل مجموعات وأوزان | موجود | `ui/screens/ActiveWorkoutScreen.kt`، `data/repo/GymRepository.kt` |
| التمرين | سجل تمرين واتجاهات قوة وسعرات تمرين | موجود | `domain/StrengthTrends.kt`، `domain/ExerciseCalories.kt` |
| المساعد | ملخص محلي من بيانات المستخدم دون اختراع قيم | موجود | `domain/Assistant.kt`، `ui/AssistantScreen.kt` |
| النموذج المحلي | تعليق/تحفيز فقط، لا حساب تغذية | جزئي/مراجعة | حدود المنتج في README؛ يحتاج تدقيق مسار التشغيل الحالي |
| البيانات | Room محلي وmigrations ومخططات مصدّرة | موجود | `data/AppDb.kt`، `app/schemas/` |
| البيانات | نسخ احتياطي JSON واستيراد ونسخ أسبوعي | جزئي/مراجعة | `data/Backup.kt`، `data/AutoBackup.kt`؛ تدقيق تغطية كل الجداول مطلوب |
| البيانات | تصدير CSV | موجود | `data/CsvExport.kt`، `CsvExportTest.kt` |
| الشبكة | بوابة شبكة وحالات حظر/تراجع | موجود | `domain/NetworkGate.kt`، `NetworkGateTest.kt` |
| الواجهة | عربي RTL وثيم Material 3 وخط عربي | موجود | `ui/theme/`، `ui/Theme.kt` |
| الواجهة | حالات فارغة وبحث أكل وRTL/أرقام | موجود | `ui/Content.kt`، `ScreenshotTest.kt` |
| الجودة | اختبارات وحدة وRobolectric وRoborazzi | موجود | `app/src/test/` |
| الجودة | اختبارات instrumented وجولة شاشات وإثبات APK | موجود | `app/src/androidTest/`، `.github/workflows/` |

## ما لا يُدّعى اكتماله

1. تجربة محمد على Huawei nova 9 SE: التثبيت، فيديو دون اتصال، تسجيل وجبة في أقل من 30 ثانية، وتسجيل أوزان الجيم.
2. مطابقة قراءة Scale 3 Pro الحية مع شاشة الميزان/Huawei Health وسحب القياسات المخزنة دون تكرار.
3. تغطية النسخ الاحتياطي لكل جدول وإعداد، والاستعادة دون فقد أو تحويل صامت.
4. أي مسار LLM محلي كتجربة مستخدم كاملة؛ الحد غير القابل للتفاوض أنه لا يحسب سعرات/ماكروز.
5. OCR صورة تقرير الوزن ما لم يكن موجودًا في فرع لاحق؛ لا يُحسب ضمن `1ba488f` لمجرد وجود إدخال يدوي لقيم التقرير.

## أسئلة مقترحة للمدقق الخارجي

- هل كل شاشة ظاهرة مربوطة ببيانات حقيقية، أم توجد مسارات domain غير موصولة بالواجهة؟
- هل migrations آمنة على قاعدة مستخدم حقيقية، وهل مخطط Room المصدّر مولّد من المترجم لا محرر يدويًا؟
- ما الجداول والإعدادات غير المشمولة في backup/restore؟
- هل أذونات Bluetooth والموقع والإشعارات والخدمة الأمامية مبررة ومطلوبة في وقتها فقط؟
- هل طلبات الشبكة محصورة في بوابة واحدة، مع User-Agent وحدود معدل وcache مناسبة؟
- هل توجد بيانات شخصية أو أسرار أو أصول بلا إسناد/ترخيص واضح؟
