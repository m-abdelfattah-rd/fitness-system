---
name: dependency-and-sdk-policy
description: Use before adding, removing or bumping any dependency, Gradle plugin, Compose BOM, compileSdk/targetSdk/minSdk or Robolectric/Roborazzi version in fitness-system, and when a library you want is not allowed here.
---

# Dependency and SDK policy

## When to use
- Adding a library, plugin or annotation processor.
- Bumping AGP, Kotlin, KSP, Compose BOM, Room, Roborazzi or Robolectric.
- A task seems to need compileSdk 35, a newer Compose, or Media3.
- A dependency audit reports outdated or vulnerable versions.

**Not for**: writing the code that uses a dependency, or release signing (see release-signing-and-versioning).

## The rule (from .github/copilot-instructions.md, which outranks every skill)
- Kotlin + Compose, single activity, minSdk 26, compileSdk and targetSdk 34, JDK 17, Gradle 8.9. **Do not bump SDK levels, the Compose BOM or Gradle as a side effect of another change.**
- Room 2.6.1 through KSP is the only structured store. DataStore for settings. No SharedPreferences.
- Exercise video: framework VideoView and MediaPlayer. **Do not add Media3 or ExoPlayer.**
- On-device LLM: LiteRT-LM. Widgets: Glance.
- No Firebase, no Google Play Services, no library that needs them. One owner-approved ML Kit exception: bundled-model com.google.mlkit:text-recognition for weight-report OCR. Never the Play-Services-delivered variant, never other ML Kit features without a new owner decision.
- INTERNET has exactly two permitted callers: the Open Food Facts search and the laptop LLM bridge (not built). Every call goes through data/HttpUrlTransport.kt behind domain/NetworkGate.kt; NetworkPolicyTest fails if a second file opens a connection.
- Forbidden: paid services, ads, subscriptions, mandatory accounts, copied GPL or AGPL code.

## Steps
1. Check whether the need is already covered before adding anything:
       grep -nE 'implementation|testImplementation|ksp\(' app/build.gradle.kts
       grep -rn "<the capability>" app/src/main --include=*.kt | head
   This app is deliberately small: framework APIs plus the pins above cover most of what third-party libraries offer.
2. For a bump, state why now in one line: a CVE, a bug with a linked issue, or a required API. "Newer" is not a reason.
3. Prove the bump is not a side effect: the PR touches the version line, any lock or verification file, and the code that needed it, and nothing else. Run the full baseline (build-truth-baseline) before and after, and compare test counts.
4. Check the constraint the library would break, mechanically:
   - Play Services or Firebase: read the artifact's POM or its docs; if it needs com.google.android.gms, it is out.
   - Network: does it open sockets outside data/HttpUrlTransport.kt? Then NetworkPolicyTest fails, which is the intended outcome, not a test to relax.
   - Licensing: GPL or AGPL source is forbidden; see licensing-and-attribution.
   - minSdk: the target phone is Android 12 (API 31); a library that raises the floor above 26 changes who can install the app, so say so.
5. Record the decision where the repo records decisions: 01-القرارات.md for a product-level decision, and the PR body for a technical one, with the version, the reason and what it replaces.
6. If the bump changes generated behaviour (KSP, Room, Roborazzi), regenerate and commit the affected artifacts (app/schemas/, Roborazzi baselines) in the same PR, and say so.

## Failure modes this prevents
- compileSdk 35 sneaking in with a feature PR and breaking the SDK install step that pins 34.
- Adding Media3 because a player "felt better", against an explicit rule.
- A library that pulls Play Services into an app whose target phone has none, discovered at install time.
- A network call outside the gate, caught only after data leaves the device.

## Evidence required before done
- The exact version change (before and after) and the one-line reason.
- Baseline test counts before and after, and both CI run ids.
- For a new dependency: the artifact coordinates, why the existing pins do not cover it, and a statement that it needs no Play Services and opens no connection of its own.
- The doc or decision line that records it.

## Relation to the existing library
- Extends .github/skills/build-release/android-dependency-audit (outdated and vulnerable scanning) and .github/skills/build-release/android-api-compatibility (API level against minSdk): **this skill wins** on what may enter this build at all. Use theirs to find candidates and to check API-level use.
- Extends .github/skills/build-release/android-gradle-expert for the mechanics of declaring the dependency.
