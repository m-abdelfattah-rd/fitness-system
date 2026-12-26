---
name: device-install-proof
description: Use before claiming the app works on the phone, after a release build, or when someone needs the app on the Huawei nova 9 SE. Covers the install path, the signature conflict, the first-run flow and the evidence that turns "it builds" into "it runs".
---

# Install proof on the phone

## When to use
- Before saying the app "works", "is ready" or "is released".
- After publishing a release APK.
- The user needs the app on the phone and wants the steps.
- Debug and release signatures are about to collide.

**Not for**: building the release (release-signing-and-versioning, release-smoke-gate), or emulator runs (connected-test-gating).

## The state this skill exists to fix
Every claim about this app rests on unit tests, Roborazzi renders, and one emulator screenshot (`docs/ui/captures/device/tab-launch.png`). No commit, run or document shows the APK installed on the Huawei nova 9 SE. `docs/work/APK-INSTALL.md` documents the install correctly, including the trap below, but documenting is not proving.

## The rule
A device claim is made only after the APK has been installed on the phone, launched, and the core flow performed once, with the build's commit sha recorded next to the observation. A screenshot from an emulator is labelled as such.

## Steps
1. Get the right artifact: the fixed release link `https://github.com/m-abdelfattah-rd/fitness-system/releases/latest/download/fitness-system-latest.apk`, and record its sha256 and the commit it was built from.
2. Handle the signature switch once. `docs/work/APK-INSTALL.md` is explicit: an old debug-signed build must be uninstalled first, or Android refuses with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, and uninstalling deletes the database. Export a backup from the app first if the data matters.
3. Install on EMUI 13: open the APK from Files, allow the source to install apps, and if "Pure Mode" appears, turn it off in Settings -> Security. The app needs no Google Play Services.
4. Run the core flow once, in this order, and note what you saw at each step:
   - onboarding with a real weight and height (no defaults accepted)
   - log one meal by search, one by barcode if a product is at hand
   - open the exercise library and play one bundled video in airplane mode
   - log one weight, then check the dashboard number against the day's meals
   - export a backup, then restore it
5. Capture the evidence: one screenshot per step on the phone (not the emulator), the app's version line from Settings, and the device model in `getprop ro.product.model` if adb is available.
6. Put the evidence where the project keeps it: `docs/ui/captures/device/` with a row in `docs/ui/captures/README.md`, labelled as a phone capture with the date and commit.
7. Report the gaps plainly. Anything not run on the phone stays "not verified on device" in `docs/FEATURES.md`, which already has the section for it.

## Failure modes this prevents
- "It works" backed by a render of fake state.
- A user who uninstalls to fix an install error and loses the database.
- A release that installs on the emulator but not on the phone (ABI or signature).
- A first-run crash on the release build that no CI step could see.

## Evidence required before done
- The APK sha256, the commit, and the device model.
- One phone screenshot per core step, filed and indexed.
- The version string shown in the app.
- An explicit list of what was not verified.

## Relation to the existing library
- Extends .github/skills/testing/android-hardware-testing and .github/skills/other/android-adb-terminal: they cover hardware test automation and ADB; **this skill wins** on the manual install proof for this one phone. Use theirs for UIAutomator and adb recipes.
- Extends .github/skills/build-release/android-release-readiness for the release checklist around it.
