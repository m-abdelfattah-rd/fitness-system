---
name: offline-and-no-gms-constraints
description: Use before adding any network call, Google-provided runtime, or feature that assumes connectivity in fitness-system. Keeps the app working on a Huawei phone with no Google Play Services and keeps the network surface to two named callers.
---

# Offline-first and no Google Play Services

## When to use
- Adding a feature that could fetch something.
- Adding a library that might pull Play Services.
- A screen shows a spinner where it should work offline.
- Reviewing `NetworkPolicyTest.kt` or `domain/NetworkGate.kt` changes.
- Any ML Kit, location, push or billing idea.

**Not for**: dependency version mechanics (dependency-and-sdk-policy), or privacy scope (privacy-and-export-scope).

## The rule (`.github/copilot-instructions.md`, which outranks every skill)
- Every core feature works offline: food database, calorie engine, weight log, exercise videos, totals.
- No Firebase, no Google Play Services. The target device is a Huawei nova 9 SE (EMUI 13 / Android 12) with no GMS.
- `INTERNET` is declared and reserved for exactly two callers: the Open Food Facts search, and the laptop LLM bridge (not built). Every outbound call goes through `data/HttpUrlTransport.kt` after `domain/NetworkGate.kt` allows it. `NetworkPolicyTest` fails the build if a second file opens a connection. Adding a caller means changing that test on purpose and naming the caller in `AGENTS.md` and the decision log (#125).
- ML Kit is allowed only as the bundled-model `com.google.mlkit:text-recognition` for weight-report OCR. Never the Play-Services-delivered variant.
- Exercise video uses framework `VideoView`/`MediaPlayer` and bundled mp4s, so it plays in airplane mode.

## Steps
1. Read the gate before adding anything:
       sed -n '1,80p' app/src/main/java/com/mohammad/sport/domain/NetworkGate.kt
       sed -n '1,80p' app/src/main/java/com/mohammad/sport/data/HttpUrlTransport.kt
       sed -n '1,60p' app/src/test/java/com/mohammad/sport/NetworkPolicyTest.kt
2. Classify the feature: works offline (default), degrades with a clear state (search), or requires network (out of scope). If it requires network for a core action, it is the wrong feature for this app.
3. For an allowed online path: call through `HttpUrlTransport`, behind `NetworkGate`, with a timeout, a user agent, a rate limit, and a cache. `OffSearchRepository` and the OFF cache tables are the model.
4. Add the policy test change deliberately: one new allowed file, named, with the reason, in the same PR that adds the caller. A change to `NetworkPolicyTest` that is not explained in the PR body is a red flag.
5. Never let a screen block on the network: show local data first, then the online result if it arrives, and an explicit offline state if it does not (empty-and-error-states).
6. Test the offline path on an emulator with the network off, as `android.yml` does (`airplane-mode enable`, `svc wifi disable`, `svc data disable`), and assert the screen still renders and the core flow still works.
7. Check the manifest for permissions you did not need: `BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT`, `ACCESS_FINE_LOCATION` (maxSdkVersion 30), `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE_CONNECTED_DEVICE`, `RECEIVE_BOOT_COMPLETED` all exist; each must be justified by a feature that uses it, and requested at the moment of use.

## Failure modes this prevents
- A library that silently requires Play Services, discovered on the Huawei at install time.
- A second file opening a socket, so data leaves the device through a path nobody reviewed.
- A screen that shows nothing because the network is off, when the data was local all along.
- ML Kit pulled in as the Play-Services variant, which does not run on this phone.

## Evidence required before done
- The offline test run (airplane mode) and the screen it exercised.
- The `NetworkPolicyTest` diff, if any, with the named caller.
- A statement of what the feature does with no network.
- The permission list the feature needs, and where each is requested.

## Relation to the existing library
- Extends .github/skills/data/android-offline-first and .github/skills/other/android-connectivity: they cover offline patterns and connectivity APIs; **this skill wins** on this app's closed network surface and the no-GMS constraint. Use theirs for ConnectivityManager details.
- Extends .github/skills/other/android-permissions-activity-results for permission request mechanics, and .github/skills/other/android-security-best-practices for the transport itself.
