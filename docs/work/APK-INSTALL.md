# APK install — Huawei nova 9 SE (JLN-LX1), EMUI 13

## الملخص العربي

- الملف: `fitness-system-latest.apk`، اسم التطبيق **منظومتي**، الحزمة `com.mohammad.sport`.
- رابط التحميل الثابت: https://github.com/m-abdelfattah-rd/fitness-system/releases/latest/download/fitness-system-latest.apk
- التحميل والتثبيت من غير تسجيل دخول في GitHub.
- النسخة موقعة بشهادة release حقيقية، مش Android Debug.
- **لو مركّب نسخة debug قديمة: اعمل uninstall مرة واحدة قبل تثبيت النسخة دي، لأن التوقيع مختلف وهيظهر `INSTALL_FAILED_UPDATE_INCOMPATIBLE`.** إلغاء التثبيت بيمسح بيانات التطبيق، فخد نسخة احتياطية من إعدادات التطبيق الأول لو محتاجها.
- على الموبايل: افتح الملف من مدير الملفات ← اسمح لمدير الملفات إنه يثبّت تطبيقات ← ثبّت.
- لو ظهرت رسالة **Pure Mode** أو "التطبيق غير موثوق": اتقفل Pure Mode من الإعدادات ← الأمان.
- التطبيق مش محتاج Google Play Services، فبيشتغل على هواوي عادي.

## What the file is

| Field | Value |
|---|---|
| File | `fitness-system-latest.apk` |
| Download | https://github.com/m-abdelfattah-rd/fitness-system/releases/latest/download/fitness-system-latest.apk |
| Application id | `com.mohammad.sport` |
| Label | منظومتي |
| Signing | release certificate (not Android Debug) |
| versionCode | the `release-apk` workflow run number |
| minSdk / targetSdk / compileSdk | 26 / 34 / 34 |

The `release-apk` workflow builds `:app:assembleRelease`, signs it from the repository secrets, verifies the certificate with `apksigner verify --print-certs`, and publishes the result as the `fitness-system-latest.apk` asset of the fixed `latest` release. The download link above always serves the newest signed build and works without signing in to GitHub.

## Upgrading from an old debug build

**Anyone with an old debug-signed build installed must uninstall it once before installing this release build, because the signing certificate differs and Android will refuse the update with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`.**

Uninstalling deletes the app's database. Export a backup from the app's settings first if the data matters, then uninstall, install the signed release, and restore.

After that one-time switch, newer signed releases install over the old one and keep the data, because they share the same release certificate.

## Install on EMUI 13 (JLN-LX1)

1. Download `fitness-system-latest.apk` from the fixed link above.
2. On the phone, open **Files** (الملفات) and tap the APK (usually in **Downloads**).
3. EMUI asks once per source app for permission: **Settings → Security → Install apps from external sources** (الإعدادات ← الأمان ← تثبيت تطبيقات من مصادر خارجية), and allow **Files**. On some EMUI 13 builds the same switch appears in the install prompt itself as "Allow this source".
4. Tap **Install** (تثبيت). If a Huawei dialog warns that the app has not been reviewed, continue: it is sideloaded, so no store review exists for it.
5. **Pure Mode** (الوضع النقي) blocks sideloaded apps on Huawei firmware. If the install is refused with a Pure Mode message, turn it off: **Settings → Security → Pure Mode → off**, install, then turn it back on. Do not leave it off.
6. Open the app from the launcher (**منظومتي**).

No Google Play Services are needed or used, which is why it runs on an HMS device. The bundled ML Kit text-recognition model runs on-device for reading a Huawei Health report photo.

## First run

- Android 13+ asks for the notification permission on first launch; the app's reminders need it.
- All data lives in the app's private storage.

## Update and rollback

- **Update:** download the newest `fitness-system-latest.apk` from the fixed link and install it over the old signed release. Data survives because the release certificate is stable.
- **Rollback / remove:** **Settings → Apps → منظومتي → Uninstall** (الإعدادات ← التطبيقات). Uninstalling deletes the app's database with it.
- **Verify what is installed:**
  ```
  adb shell dumpsys package com.mohammad.sport | grep -E 'versionName|versionCode|firstInstallTime'
  ```
