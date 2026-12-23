---
name: release-smoke-gate
description: Use before publishing a release APK, when changing release-apk.yml, or when a signed build has never been installed. Builds the release variant, installs it, launches it and proves the signature before anything is published as latest.
---

# Release smoke gate

## When to use
- Changing .github/workflows/release-apk.yml.
- Publishing any APK that a person will install.
- After a dependency, R8 or signing change.
- When someone says "the release is out" and the only evidence is a green build.

**Not for**: the debug APK proof (connected-test-gating), or the phone-side install steps for the user (device-install-proof).

## The state this skill exists to fix
release-apk.yml builds :app:assembleRelease, signs from secrets, verifies the certificate with apksigner verify --print-certs, renames the asset to fitness-system-latest.apk, and publishes a latest release. What it does **not** do is install and launch the release build. R8 minification (isMinifyEnabled = true, isShrinkResources = true, arm64-only abiFilters) can break reflection, serialization or resource lookup in ways a debug build never shows, and the published link is what the user installs on the Huawei. Nothing in the repo shows a release APK running anywhere.

## The rule
Nothing is published until a release-variant APK has been installed and launched in the same job, with the process alive and the first screen drawn. Signature verification is a precondition, not the proof.

## Steps
1. Read the release path before changing it:
       sed -n '1,140p' .github/workflows/release-apk.yml
       grep -nE 'assembleRelease|apksigner|abiFilters|minifyEnabled|versionCode|versionName' app/build.gradle.kts .github/workflows/release-apk.yml
2. After the APK is built and before the release is created, add the smoke step. The release ABI is arm64-only, so either run on an arm64 image or use the smoke ABI the build already supports (-PsmokeAbi=x86_64 appends x86_64 for the smoke build only; see the comment in app/build.gradle.kts):
       set -euo pipefail
       adb install -r app/build/outputs/apk/release/app-release.apk
       adb shell am start -W -n com.mohammad.sport/.MainActivity
       sleep 5
       pid=$(adb shell pidof com.mohammad.sport | tr -d '\r')
       test -n "$pid" || { echo "::error::release app not running"; exit 1; }
       adb shell dumpsys activity activities | grep -q 'mResumedActivity.*com.mohammad.sport' \
         || { echo "::error::release app not foreground"; exit 1; }
       adb logcat -d -b crash > crash.txt; test ! -s crash.txt || { cat crash.txt; exit 1; }
3. Assert the signature and the identity of the artifact, not just its existence:
       apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
       aapt2 dump badging app/build/outputs/apk/release/app-release.apk | grep -E "^package: name='com.mohammad.sport'|sdkVersion|targetSdkVersion"
4. Publish only on success: the release step depends on the smoke step, and the release is never marked latest when smoke was skipped. If smoke cannot run (no KVM), fail the job instead of publishing unproven.
5. Record what was proved in the release body: commit sha, bytes, sha256, signature subject, the smoke run id, and the ABI actually installed.
6. Red-prove it (gate-red-proof): break the release build on purpose (for example a keep-rule removal that R8 turns into a crash) and show the smoke step failing before publish.

## Failure modes this prevents
- Publishing an R8-stripped build that crashes on first launch, discovered by the user on their phone.
- Shipping an arm64-only APK that cannot install on the emulator the team tests with, and calling that a pass.
- A latest release pointing at a build whose signature was never verified.
- Re-publishing over a good release with a broken one, because the workflow deletes latest first.

## Evidence required before done
- The smoke step's run id, the installed package path, the foreground activity line and the empty crash buffer.
- apksigner verify --print-certs output (subject and digest) in the run log.
- The release body containing the sha256 and the smoke run id.
- A red smoke run from the deliberate break.

## Relation to the existing library
- Extends .github/skills/build-release/android-release-readiness and .github/skills/build-release/android-ci-cd-release-playstore: they cover release checklists and Play publishing; **this skill wins** on the pre-publish smoke for this repo, which has no Play track and one target phone. Use theirs for versioning and store-metadata questions.
- Extends .github/skills/performance/android-macrobenchmark only for baseline-profile questions, not for this gate.
