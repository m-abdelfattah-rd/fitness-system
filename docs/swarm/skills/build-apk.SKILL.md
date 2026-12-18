---
name: swarm-build-apk
description: استخدمها لبناء APK محليًا أو أخذ artifact الـCI، ولتسليم نسخة على الجهاز. نطاق muse-3.
version: 1.0.0
owner: muse-3
---

# build-apk — بناء APK

## محليًا
```sh
export JAVA_HOME=<jdk-17>
export ANDROID_HOME=<android-sdk>
./gradlew :app:assembleDebug --no-daemon
ls -l app/build/outputs/apk/debug/app-debug.apk
sha256sum app/build/outputs/apk/debug/app-debug.apk
```

## من الـCI (المصدر الرسمي للأدلة)
1. `gh run view <id> --json headSha,conclusion,artifacts`
2. نزّل الـartifact، وتحقق: البايتات + SHA-256 + إن الـrun على SHA الرأس.
3. سجّل الثلاثة في التقرير. **APK من run قديم مش دليل على الكود الحالي.**

## التحقق قبل التسليم
- [ ] الحجم معقول (آخر أساس: ~24.9 ميجا؛ أي قفزة فوق 5 ميجا تحتاج تفسير)
- [ ] `minSdk 26` و`targetSdk 34` كما هما
- [ ] مفيش `INTERNET` permission جديد
- [ ] مفيش مكتبة جوجل جديدة في الـdependency tree
- [ ] يتركب على nova 9 SE: الوضع النقي + تثبيت من مصادر خارجية

## التثبيت على الجهاز (دليل محمد)
1. انسخ الـAPK للموبايل.
2. الإعدادات ← النظام والتحديثات ← الوضع النقي ← اقفل «الحماية المعززة».
3. الإعدادات ← الأمان ← تثبيت من مصادر خارجية ← اسمح للملفات.
4. افتح الـAPK وسطّب.

## معيار القبول
تقرير فيه: مسار الـAPK، البايتات، SHA-256، رقم الـrun وSHA، ونتيجة التثبيت لو حصل.

## ممنوعات
- بناء release موقّع بمفتاح حقيقي (التوقيع الحقيقي قرار محمد).
- رفع الـAPK على أي خدمة خارجية بلا أمر.
- اعتبار «البناء نجح» دليل شغل من غير رقم run.
