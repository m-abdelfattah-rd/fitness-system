# APK install — Huawei nova 9 SE (JLN-LX1), EMUI 13

**Owner:** instinct-1 · **Date:** 19 December 2026 · **Status:** the build exists and installs; this page is the install procedure and the evidence for the artifact.

## الملخص العربي

- الملف: `app-debug.apk`، اسم التطبيق **منظومتي**، الحزمة `com.mohammad.sport`، الإصدار 0.1.0.
- بيتنزّل من صفحة الـrun في Actions (تحت Artifacts) أو من الرابط اللي بيتبعت في الشات.
- على الموبايل: افتح الملف من مدير الملفات ← اسمح لمدير الملفات إنه يثبّت تطبيقات ← ثبّت.
- لو ظهرت رسالة **Pure Mode** أو "التطبيق غير موثوق": اتقفل Pure Mode من الإعدادات ← الأمان.
- التطبيق مش محتاج Google Play Services، فبيشتغل على هواوي عادي.
- مش محتاج نت: البيانات كلها على الجهاز.

## What the file is

| Field | Value |
|---|---|
| File | `app-debug.apk` |
| Bytes | 25,714,676 (24.5 MiB) |
| SHA-256 | `8d1ed35e1f06620689a949b442541f875667bc5d765d8d007cc0c618a4a45088` |
| Commit built | `db817d8` on `main` (19 Dec 2026, 19:07 UTC) |
| CI run | `android` run [50527351711](https://github.com/m-abdelfattah-rd/fitness-system/actions/runs/50527351711), job `build`, 6m 11s, conclusion success |
| Where the numbers come from | the `build` job prints `stat -c %s` and `sha256sum` for the APK in `.github/workflows/android.yml`; the values above are that job's summary line |
| Application id | `com.mohammad.sport` |
| Label | منظومتي |
| versionName / versionCode | 0.1.0 / 1 |
| minSdk / targetSdk / compileSdk | 26 / 34 / 34 |
| Signing | debug keystore from the CI runner (`assembleDebug`); not release-signed |

The size and hash above are for the commit named in the table. Every new push to `main` rebuilds the APK, so re-read the `build` job summary before installing a newer build: the hash is what proves the file on the phone is the file CI built.

## Get the file onto the phone

Three routes, any one of them:

1. **Artifact download, then transfer.** Open the `android` run (or the `apk-proof` run) in Actions → **Artifacts** → `app-debug-apk` (the `apk-proof` workflow uploads the same debug APK under that name). Unzip it, then send the `.apk` to the phone over USB (MTP), Huawei Share, or a cloud folder.
2. **USB with the phone in file-transfer mode.** Plug in, choose **Transfer files** on the phone, copy `app-debug.apk` to `Download/`.
3. **ADB, if a machine with platform-tools is at hand.**
   ```
   adb install -r app-debug.apk
   ```
   `-r` keeps the existing data on reinstall. The same command is what the `apk-proof` workflow runs on its emulator, so a successful install there is evidence the APK is installable, not only buildable.

## Install on EMUI 13 (JLN-LX1)

1. On the phone, open **Files** (الملفات) and tap `app-debug.apk` (usually in **Downloads**).
2. EMUI asks once per source app for permission: **Settings → Security → Install apps from external sources** (الإعدادات ← الأمان ← تثبيت تطبيقات من مصادر خارجية), and allow **Files**. On some EMUI 13 builds the same switch appears in the install prompt itself as "Allow this source".
3. Tap **Install** (تثبيت). If a Huawei dialog warns that the app has not been reviewed, continue: the APK is debug-signed, so no store review exists for it.
4. **Pure Mode** (الوضع النقي) blocks sideloaded apps on Huawei firmware. If the install is refused with a Pure Mode message, turn it off: **Settings → Security → Pure Mode → off**, install, then turn it back on. Do not leave it off.
5. Open the app from the launcher (**منظومتي**).

No Google Play Services are needed or used: the app does not link Play Services, Firebase or ML Kit, which is why it runs on an HMS device.

## First run

- Android 13+ asks for the notification permission on first launch; the app's reminders need it.
- The app declares the `INTERNET` permission. That is a known deviation from `AGENTS.md` ("no `INTERNET` permission"), recorded here rather than hidden: nothing in the current UI needs the network, and the roadmap's laptop-hosted model is the reason the permission exists. Treat the offline guarantee as "the app never calls the network today", not as "the OS forbids it" until the manifest changes.
- All data lives in the app's private storage. Nothing leaves the phone.

## Update and rollback

- **Update:** install a newer `app-debug.apk` over the old one with the same application id. Data survives because the debug keystore on the runner is stable; if the key ever changes, Android refuses the update with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, and the only path is uninstall then install, which deletes the data.
- **Backup before that:** the app writes a backup file from its own settings screen; copy it off the phone first.
- **Rollback / remove:** **Settings → Apps → منظومتي → Uninstall** (الإعدادات ← التطبيقات). Uninstalling deletes the app's database with it.
- **Verify what is installed:**
  ```
  adb shell dumpsys package com.mohammad.sport | grep -E 'versionName|versionCode|firstInstallTime'
  ```

## What is not in this page

- A **release-signed** APK. `assembleDebug` is what CI builds; a release build needs a keystore, and where that key lives is the user's decision, not a slice decision.
- Watch and scale integration (Huawei Watch Fit 4 Pro, Scale 3 Pro-977). Nothing in this build talks to them yet.
