# المنظومة الرياضية — التطبيق (أندرويد)

تطبيق Android أصلي (Kotlin + Jetpack Compose) يشتغل أوفلاين بالكامل، بدون خدمات جوجل، متوافق مع Huawei nova 9 SE (EMUI 13, Android 12) وكل أندرويد 8.0 فأعلى.

## اللي موجود في النسخة 0.1.0
- شاشة تعريف بالبيانات الأساسية (نوع، سنة ميلاد، طول، نشاط، هدف).
- شاشة اليوم: سعرات مسجلة/مستهدفة، ماكروز، قائمة الأكل، حذف صنف.
- إضافة أكل: بحث عربي مع parser حتمي للأرقام والوحدات (جرام/كوباية/رغيف/عدد)، قاعدة 50 صنف مصري مبدئية.
- الجسم والوزن: تسجيل وزن + دهون/عضل/مياه/عظم/BMR، مع مكان لصورة تقرير هواوي وتأكيد الأرقام قبل الحفظ.
- نسخ احتياطي: تصدير واستيراد JSON كامل (بروفايل + أكل + وجبات + أوزان).
- محرك السعرات: Mifflin-St Jeor + معامل نشاط + هدف، ومساعد تعديل أسبوعي بحواجز (±200 سعرة، 10 أيام تسجيل كحد أدنى، اتجاه وزن 7 أيام).
- اختبارات وحدة لمحرك السعرات والـparser (JVM، بدون جهاز).

## مش موجود لسه
- قراءة الميزان والساعة بالبلوتوث.
- استخراج أرقام تقرير هواوي من الصورة (موديل رؤية على اللابتوب + تأكيد).
- شاشة الجيم والفيديوهات المحلية.
- التحليل طويل المدى والرسوم.

## البناء

المتطلبات:
- JDK 17
- Android SDK مع platform 35 و build-tools 34.0.0 (يُقبل أي إصدار حديث)
- Gradle 8.9 (أو الـwrapper)

الأوامر:
```
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk

gradle :app:testDebugUnitTest   # اختبارات المنطق
gradle :app:assembleDebug       # يطلع app/build/outputs/apk/debug/app-debug.apk
```

التسطيب على الموبايل:
1. انسخ app-debug.apk للموبايل.
2. الإعدادات > النظام والتحديثات > الوضع النقي > اقفل "الحماية المعززة".
3. الإعدادات > الأمان > تثبيت تطبيقات من مصادر خارجية > اسمح للملفات/المتصفح.
4. افتح الـAPK وسطّبه.

## هيكل المشروع
```
app/src/main/java/com/mohammad/sport/
  MainActivity.kt
  data/       Room entities, DAOs, database, seed loader, backup
  domain/     محرك السعرات (Nutrition) و parser الأكل (FoodParser)
  ui/         Compose screens + ViewModel + Theme
app/src/main/assets/foods_ar.json   قاعدة الأكل المبدئية
app/src/test/java/...               اختبارات وحدة
.github/workflows/android.yml       بناء آلي + APK كـartifact (لما يتعمل ريبو)
docs/swarm/                         خريطة البورت والحراس وسجل السباقات
```

## ملاحظات
- لا Firebase، لا ML Kit، لا Google Play Services، لا أي مكتبة تحتاج جوجل.
- minSdk 26، targetSdk 34، compileSdk 35.
- كل البيانات محلية في Room، والنسخ الاحتياطي ملف JSON على الجهاز.

## الإسناد والترخيص
- أجزاء من الشاشات وطبقة البيانات متاخدة بالبورت من [SparkyFitness](https://github.com/CodeWithCJ/SparkyFitness) — مشروع source-available مرخّص للاستخدام غير التجاري بس.
- التطبيق ده مشروع شخصي للاستخدام الشخصي، مش منتج تجاري، ومش بيتباع ومش بيتوزع تجاريًا.
