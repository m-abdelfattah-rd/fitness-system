---
name: release-signing-and-versioning
description: Use when building or changing the release APK, when the keystore or secrets change, and when deciding versionCode and versionName. Keeps the signature stable so updates install over the old app, and keeps the version honest.
---

# Release signing and versioning

## When to use
- Changing `.github/workflows/release-apk.yml` or `app/build.gradle.kts` signing config.
- Bumping `versionCode` or `versionName`.
- Rotating the keystore (rare, and it changes the user's install path).
- A release install fails with a signature error.

**Not for**: the pre-publish smoke (release-smoke-gate), or the install steps for the user (device-install-proof).

## The state this skill exists to fix
`app/build.gradle.kts` builds a `release` variant with `isMinifyEnabled`, `isShrinkResources`, arm64-only `abiFilters`, and a signing config that reads `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` from the environment. `versionCode` comes from `APP_VERSION_CODE` or defaults to 1; `versionName` is the literal `"0.1.0"`. `release-apk.yml` signs, verifies with `apksigner verify --print-certs`, copies to a fixed asset name, and publishes a `latest` release. `docs/work/APK-INSTALL.md` documents the one-time uninstall needed when moving from a debug build, because the signature differs. #229 is open with the note "workflow blocked 403".

## The rule
The signature is stable for the life of the app: one release keystore, kept outside the repo, injected from secrets, verified in the log of every release. The version is monotonic and traceable to a commit: `versionCode` never repeats, `versionName` means something a person can read.

## Steps
1. Read the current wiring:
       grep -nA12 "signingConfigs" app/build.gradle.kts
       grep -nE "APP_VERSION_CODE|versionCode|versionName" app/build.gradle.kts
       grep -nE "keystore|KEYSTORE|apksigner|versionCode|--latest" .github/workflows/release-apk.yml
2. `versionCode`: derive it from the CI run number (`APP_VERSION_CODE=${{ github.run_number }}`), which is monotonic and traceable, and record the mapping run -> version in the release body. A hardcoded 1 means every install is "the same version" to Android's installer.
3. `versionName`: bump it deliberately (`0.1.0` -> `0.2.0` when the next slice lands). Do not let a feature PR change it as a side effect.
4. Keystore: never commit it, never print it, never attach it to an artifact. Inject from secrets, and delete it in an `if: always()` step, as the workflow already does. Verify the certificate in the log: `apksigner verify --print-certs` must print the expected subject.
5. Keep the signature stable: if the keystore is lost or rotated, every installed copy must be uninstalled, which deletes the database. That is a user-visible event, so it gets a decision and a note in `docs/work/APK-INSTALL.md`, not a silent change.
6. #229 is blocked with a 403: diagnose it as a permissions or secret problem (the token cannot create a release, or the secret is missing), fix the cause, and record the run id that proves it. Do not work around it by publishing manually and calling the workflow green.
7. The fixed asset name `fitness-system-latest.apk` is a promise: the download link in `docs/work/APK-INSTALL.md` depends on it. Keep it, and put the sha256 in the release body so a download can be checked.
8. Check the artifact after publishing: download it once, verify the sha256 matches the release body, and install it on the phone (device-install-proof).

## Failure modes this prevents
- A release that cannot install over the previous one because the key changed.
- A `versionCode` that never moves, so Android refuses the update or the user cannot tell versions apart.
- A keystore committed by accident, or left on the runner.
- A 403 in the publish step worked around by hand, leaving the workflow broken.

## Evidence required before done
- The signing config and the secret names it reads, quoted (names only, never values).
- `apksigner verify --print-certs` output from the run.
- `versionCode` and `versionName` for the release, and how `versionCode` was derived.
- The published asset name, its sha256, and the run id.

## Relation to the existing library
- Extends .github/skills/build-release/android-ci-cd-release-playstore and .github/skills/build-release/android-release-readiness: they cover signing and release channels, including Play; **this skill wins** for this repo's single-channel, fixed-asset release. Use theirs for Play-specific steps if a store listing ever exists.
- Extends .github/skills/other/android-enterprise-security for hardening the release build.
