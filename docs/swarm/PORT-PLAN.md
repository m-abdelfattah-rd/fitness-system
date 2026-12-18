# PORT-PLAN.md — البورت من SparkyFitness

**المرجع:** `CodeWithCJ/SparkyFitness` (public، TypeScript + React Native + Postgres).
**الحجم الحقيقي للمرجع:** ‏150+ شاشة موبايل في `SparkyFitnessMobile/src/screens/`، و‏150+ جدول في `SparkyFitnessServer/db/migrations/`، و‏2096 ملف tsx.
**اللي بنعمله:** 12 شاشة + 3 sheets + 15 جدول. يعني حوالي 8% من المرجع، مختارين على أساس دورة الاستخدام اليومية.
**قاعدة:** المرجع بيحدد **المعلومات والتدفق**. الشكل يبقى Material 3 + عربي RTL.

---

## 1. قواعد البورت

1. **مفيش اختراع:** كل شاشة/جدول لازمه سطر في `swarm/PORT-MAP.tsv` (source → target). `swarm/port-guard.sh` بيفشل أي ملف جديد مش مسجل.
2. **النسخ والتكييف مش التصميم:** نفتح ملف المصدر، نقرأ الحقول والتدفق، ونكتب Kotlin بنفس المنطق. ممنوع نبدأ من ورقة بيضا.
3. **اللي مش في المرجع = يتشال.** مفيش شاشة «حاسس إنها ناقصة».
4. **اللي في المرجع بس خارج الـ180 = BACKLOG** في `team/orders.md`، مش يتنفذ.
5. **الشكل مش بورت:** مفيش نُسخ للثيم أو الأيقونات من المرجع. بنستخدم Material 3 وRTL.
6. **الترخيص:** SparkyFitness source-available، **غير تجاري**. التطبيق شخصي، فالبورت مسموح. سطر إسناد في `README.md` + شاشة إسناد الأكل الموجودة. ممنوع أي استخدام تجاري أو نشر عام بوصفه منتج.

---

## 2. الشاشات (12) والمكوّنات (3)

| # | مصدر SparkyFitness | الهدف في Kotlin | اللي ينتقل بالظبط | المقعد | البلوك |
|---|---|---|---|---|---|
| 1 | `screens/DashboardScreen.tsx` | `ui/screens/DashboardScreen.kt` | حلقات السعرات/الماكروز، كروت اليوم (مياه، وزن، صيام، نشاط)، أزرار الإضافة السريعة | muse-1 | B1 |
| 2 | `screens/DiaryScreen.tsx` | `ui/screens/DiaryScreen.kt` | الوجبات حسب النوع، إضافة/حذف صنف، إجمالي اليوم، تنقّل بالتاريخ | muse-1 | B1 |
| 3 | `screens/FoodSearchScreen.tsx` | `ui/screens/FoodSearchScreen.kt` | بحث فوري، تصفية، نتيجة بأول 20، إضافة بضغطة | muse-1 | B1 |
| 4 | `screens/FoodEntryAddScreen.tsx` | `ui/screens/FoodEntryAddScreen.kt` | اختيار الحصة/الvariant، الكمية، الحساب الفوري، الوجبة | muse-1 | B1 |
| 5 | `screens/FoodDetailScreen.tsx` | `ui/screens/FoodDetailScreen.kt` | ماكروز ومغذيات لكل حصة و100 جرام | muse-1 | B1 |
| 6 | `screens/GoalsScreen.tsx` | `ui/screens/GoalsScreen.kt` | هدف سعرات، ماكروز (نسبة أو جرام/كجم)، وزن هدف، معدل أسبوعي | muse-1 | B1 |
| 7 | `screens/ExercisesLibraryScreen.tsx` | `ui/screens/ExercisesLibraryScreen.kt` | قائمة تمارين، بحث، تصفية بالعضلة، تفاصيل | muse-1 | B2 |
| 8 | `screens/ActiveWorkoutScreen.tsx` | `ui/screens/ActiveWorkoutScreen.kt` | سيت/عدة/وزن، إضافة سيت، مؤقت راحة، إنهاء الجلسة | muse-1 | B2 |
| 9 | `screens/ExerciseStatisticsScreen.tsx` | `ui/screens/ExerciseStatsScreen.kt` | رسم تقدم التمرين (أفضل وزن، الحجم الأسبوعي) | muse-1 | B2 |
| 10 | `screens/FastingDetailScreen.tsx` + `FastingSettingsScreen.tsx` | `ui/screens/FastingScreen.kt` | بدء/إنهاء صيام، الهدف بالساعات، السجل، الشريط الزمني | muse-1 | B2 |
| 11 | `screens/CompareReportScreen.tsx` | `ui/screens/TrendsScreen.kt` | مقارنة فترتين: وزن، سعرات، التزام | muse-1 | B3 |
| 12 | `screens/AppSettingsScreen.tsx` + `CalorieSettingsScreen.tsx` | `ui/screens/SettingsScreen.kt` | الوحدات، الهدف، النسخ الاحتياطي، عن التطبيق | muse-1 | B3 |
| 13 | `components/AddSheet.tsx` + `WaterWidgetStore.kt` | `ui/sheets/WaterSheet.kt` | إضافة كوب/حاوية، هدف اليوم | muse-1 | B2 |
| 14 | `screens/DashboardScreen.tsx` (كارت الوزن) | `ui/sheets/WeightSheet.kt` | إدخال وزن، دهون/عضل اختياري، تاريخ | muse-1 | B2 |
| 15 | `components/Hypnogram.tsx` + كارت النوم | `ui/sheets/SleepSheet.kt` | وقت النوم والاستيقاظ، مدة، مراحل مبسطة | muse-1 | B2 |

**ملاحظة صدق:** 13 و14 و15 مفيش لهم شاشات مستقلة في مرجع الموبايل، هما كروت ومكوّنات جوه Dashboard. ده **ASSUMED** ومؤكد على الشاشة نفسها في T+0؛ لو طلع لهم شاشة مستقلة نستخدمها كمرجع.

---

## 3. الجداول (15 Room entity)

| SparkyFitness table | Room entity | الحقول اللي تنتقل | المقعد | البلوك |
|---|---|---|---|---|
| `profiles` | `ProfileEntity` | الاسم، الطول، الجنس، سنة الميلاد، النشاط، الوحدات | muse-2 | B1 |
| `user_preferences` | `PrefsEntity` | الوحدات، الثيم، الهدف الافتراضي، إعدادات المخططات | muse-2 | B1 |
| `foods` | `FoodEntity` | الاسم، العلامة، لكل 100 جرام: kcal/بروتين/كارب/دهون/ألياف/صوديوم | muse-2 | B1 |
| `food_variants` | `FoodVariantEntity` | اسم الحصة، الوزن بالجرام، معامل التحويل | muse-2 | B1 |
| `food_entries` | `FoodEntryEntity` | التاريخ، نوع الوجبة، food_id، variant_id، الكمية، **snapshot** للقيم | muse-2 | B1 |
| `meal_types` | `MealTypeEntity` | فطار/غدا/عشا/سناك + الترتيب | muse-2 | B1 |
| `exercises` | `ExerciseEntity` | الاسم، العضلة، المعدات، مسار الفيديو المحلي | muse-2 | B2 |
| `exercise_entries` | `WorkoutEntity` | التاريخ، الاسم، المدة، ملاحظات | muse-2 | B2 |
| `exercise_entry_sets` | `WorkoutSetEntity` | exercise_id، رقم السيت، العدات، الوزن، RPE | muse-2 | B2 |
| `check_in_measurements` | `MeasurementEntity` | الوزن، الدهون، العضل، المياه، BMR، التاريخ | muse-2 | B2 |
| `water_intake` / `water_intake_entries` | `WaterEntity` | التاريخ، المليلتر، الحاوية | muse-2 | B2 |
| `sleep_entries` | `SleepEntity` | التاريخ، النوم، الاستيقاظ، المدة | muse-2 | B2 |
| `fasting_logs` | `FastingEntity` | البداية، النهاية، الهدف بالساعات، النوع | muse-2 | B2 |
| `user_fasting_preferences` | `FastingPrefsEntity` | هدف الساعات، الخطة، التنبيه | muse-2 | B2 |
| `goals` (اسم الجدول **ASSUMED**، يتأكد من الـmigrations في T+0) | `GoalEntity` | kcal، ماكروز، وزن الهدف، المعدل الأسبوعي | muse-2 | B1 |

**قاعدة الـsnapshot:** `food_entries` بيخزّن قيم السعرات وقت التسجيل. تعديل صنف في القاعدة ما يغيّرش تاريخ أكل قديم. ده نفس سلوك المرجع ومتفق مع قاعدة «مجاميع اليوم ما تتغيرش» عندنا.

---

## 4. اللي بيتشال لأنه **مش في المرجع** (ممنوع يتحايل عليه)

| البند | ليه بيتشال |
|---|---|
| OCR لتقرير هواوي | المرجع ما فيهوش OCR محلي. عنده `LabReportImportScreen` بيعتمد على AI سيرفر. |
| شاشة تعريف بأسئلة من عندنا | المرجع بياخد البروفايل من `profiles` + `GoalsScreen`. مفيش استبيان مخصص. |
| تكامل Huawei Health / Watch Fit 4 Pro | المرجع بيتكامل مع Apple Health/Health Connect/Garmin، مش Huawei. |
| بروتوكول Scale 3 Pro-977 الخاص | مش في المرجع. يتبقى GATT قياسي. |
| صيام إسلامي بمواعيد فجر/مغرب | المرجع عنده صيام متقطع بأهداف ساعات بس. الإضافة المحلية تكون **قالب هدف** فوق نفس الجدول، مش شاشة جديدة. |

## 5. اللي بيتشال **بالوقت** (في المرجع، خارج الـ180 دقيقة) → BACKLOG

شاشات المرجع اللي مش في الـ15: `FoodsLibraryScreen` · `FoodEntryMultiAddScreen` · `FoodScanScreen` · `FoodPhoto*` (4 شاشات) · `ExercisesLibrary` variants · `ExerciseDetail/Form/Search` · `DiarySettings` · `DashboardSettings` · `FeatureSettings` · `FoodSettings` · `HealthTrendsSettings` · `HeartRateZonesSettings` · `AiSettings` · `CoachSettings` · `ChatScreen` · `CustomReports` (3) · `CustomNutrients` (2) · `HydrationReport` · `HeartRateReport` · `DailyNutritionDetails` · `DailyScoresDetail` · `Family*` · `Challenges*` (4) · `Cycle*` (5) · `Lab*` (3) · `Medication*` · `Symptom*` · `Journal*` · `Mood*` · `Routes*` · `Bikes*` · `Shoes*` · `ActionTags*` · `Plate*` · `RunPrograms*` · `Pregnancy*` · `Vitals*` · `BloodPressure*` · `Immunizations` · `OralCare` · `Onboarding` · `Auth*` · `Admin`.
والجداول المرتبطة بيها: `meal_plans*` · `workout_presets*` · `challenges*` · `cycles` · `pregnancy*` · `labs*` · `medications*` · `symptoms*` · `journal*` · `mood*` · `routes` · `bikes*` · `shoes` · `health_metric_samples` · `daily_health_metrics` · `oauth_*` · `family_access` · `api_key`.

---

## 6. إزاي نتحقق إن البورت صح (مش شكل)

لكل شاشة، البند المقبول:
- **نفس المعلومات:** كل حقل ظاهر في المصدر موجود عندنا أو مكتوب صراحة إنه مشال.
- **نفس التدفق:** نفس عدد الخطوات لإتمام العملية (تسجيل وجبة من الداشبورد = 3 خطوات في المرجع).
- **نفس المنطق:** نفس معادلة الحساب (kcal من الماكروز، معامل النشاط، توزيع الماكروز).
- **الفرق مسموح في:** الشكل، الأيقونات، الترتيب البصري، الـRTL.

**الدليل المطلوب في الـPR:** مسار ملف المصدر + لقطة من المرجع (لو متاح) + لقطة من شاشتنا + سطر «إيه اللي اتشال وليه».
