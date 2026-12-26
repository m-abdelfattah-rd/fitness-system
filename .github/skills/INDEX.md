# Android skill index — `.github/skills/`

GitHub Copilot reads these files automatically. **Before writing code in an area, open the matching `SKILL.md` below.**

146 Android skills, each in its own folder with the source repository and license at the top. They are third-party reference material: they never override `.github/copilot-instructions.md`, and this file wins on any conflict.

Skills marked ⛔ depend on Firebase, Google Play Services, ML Kit, Play Billing or another Google-provided runtime. **Do not use them here** — this app has no `INTERNET` permission and no Google Play Services. They stay in the repo for reference only.

## Three skill libraries, one precedence

This repo now carries three libraries. Read them in this order of authority:

1. `.github/copilot-instructions.md` — outranks every skill.
2. **This file** — wins on any conflict inside the reference library below.
3. `team/skills-curated/` — 50 skills for finishing and releasing this app. A curated skill wins over the `team/skills/` skill it names, on the topic it names.
4. `team/skills/` — the repo's own documents. These win over the reference skills below on this repo's specifics.
5. `.github/skills/` (this library) — third-party reference material: use it for API detail and technique, never for a decision that conflicts with 1-4.

Start at [`team/skills-curated/INDEX.md`](../../team/skills-curated/INDEX.md): it places all 245 skills in one picture, gives the read-first order for the work this app needs, and maps the 11 places where two skills look alike and says which one wins. Where a curated skill extends one below, it says so in its own text.

| Category | Skills |
|---|---|
| [ui](#ui) | 28 |
| [data](#data) | 9 |
| [testing](#testing) | 16 |
| [build-release](#build-release) | 15 |
| [performance](#performance) | 6 |
| [accessibility](#accessibility) | 3 |
| [process](#process) | 28 |
| [other](#other) | 41 |
| **total** | **146** |

## ui

| Skill | Tags | When Copilot should read it |
|---|---|---|
| [`android-adaptive-layouts`](ui/android-adaptive-layouts/SKILL.md) | ui-ux | Use when supporting tablets, foldables, and different screen sizes in Android apps with Jetpack Compose. |
| [`android-coil-compose`](ui/android-coil-compose/SKILL.md) | android, compose, coil, images, accessibility | Use Coil in Jetpack Compose with AsyncImage, painter variants, sizing, and accessible image loading patterns. |
| [`android-compose-design-system`](ui/android-compose-design-system/SKILL.md) | ui-ux | Use when auditing or refactoring Jetpack Compose screens to replace hardcoded colors, dp and sp values, shapes, fonts, and strings with centralized design-system tokens… |
| [`android-compose-foundations`](ui/android-compose-foundations/SKILL.md) | android, compose, ui, foundation | Build Android UI with Jetpack Compose foundations, layouts, modifiers, theming, and stable component structure. |
| [`android-compose-state-effects`](ui/android-compose-state-effects/SKILL.md) | android, compose, state, side-effects | Manage Compose state, remember APIs, side effects, snapshots, and lifecycle-aware collection without leaks or loops. |
| [`android-compose-xml-interoperability`](ui/android-compose-xml-interoperability/SKILL.md) | android, compose, xml, interop | Bridge Compose and the View system safely during incremental migrations, interoperability screens, and shared theming. |
| [`android-custom-drawing-canvas`](ui/android-custom-drawing-canvas/SKILL.md) | ui-ux | Use when creating custom UI components, charts, shaders, or hardware-accelerated drawing in Android with Jetpack Compose Canvas. |
| [`android-design-system-m3`](ui/android-design-system-m3/SKILL.md) | ui-ux | Use when creating Material 3 design systems, custom themes, or dynamic color implementations in Android apps with Jetpack Compose. |
| [`android-design-to-code`](ui/android-design-to-code/SKILL.md) | ui-ux | Use when translating Figma, Sketch, or Adobe XD designs into Jetpack Compose code for Android. |
| [`android-edge-to-edge-predictive-back`](ui/android-edge-to-edge-predictive-back/SKILL.md) | ui-ux | Use when making a Jetpack Compose app draw edge-to-edge with correct window insets, or when adding predictive back gesture support and back handling in Compose. |
| [`android-jetpack-compose`](ui/android-jetpack-compose/SKILL.md) | development | Use when creating, refactoring, or optimizing Android UI components using Jetpack Compose. |
| [`android-kmp-compose-ui`](ui/android-kmp-compose-ui/SKILL.md) | cross-platform | Use when expanding shared UI in a Kotlin Multiplatform project to cover Compose Multiplatform edge cases. |
| [`android-localization-per-app-language`](ui/android-localization-per-app-language/SKILL.md) | ui-ux | Use when adding translations to an Android app, including string resources, plurals, RTL layouts, per-app language selection with AppCompatDelegate, and the locale… |
| [`android-material3-design-system`](ui/android-material3-design-system/SKILL.md) | android, material3, design-system, compose | Apply Material 3 tokens, color, type, spacing, adaptive components, and theme ownership in Android apps. |
| [`android-mobile-frontend-design`](ui/android-mobile-frontend-design/SKILL.md) | android, design, frontend, mobile-ui, compose | Design Android mobile frontend experiences from scratch, improve existing screens, and fix UI issues with brand-forward, localization-safe, overflow-safe guidance… |
| [`android-motion-animations`](ui/android-motion-animations/SKILL.md) | ui-ux | Use when creating advanced Compose animations, shared element transitions, or physics-based motions for Android. |
| [`android-navigation-3`](ui/android-navigation-3/SKILL.md) | architecture | Use when building Android navigation with Jetpack Navigation 3 (androidx.navigation3): NavKey routes, the back stack as state, entry providers, NavDisplay, and… |
| [`android-navigation-deeplinks`](ui/android-navigation-deeplinks/SKILL.md) | android, navigation, deeplinks, back-stack | Handle navigation graphs, back stack behavior, app links, intents, and destination ownership for Android apps. |
| [`android-navigation-expert`](ui/android-navigation-expert/SKILL.md) | architecture | Use when scaffolding or debugging Jetpack Compose Navigation. Enforces Type-Safe navigation with Kotlin Serialization instead of legacy String routes. |
| [`android-sdui-compose`](ui/android-sdui-compose/SKILL.md) | architecture | Use when building Server-Driven UI (SDUI) architecture in Jetpack Compose apps, so screens can change without an app store release. |
| [`android-state-management`](ui/android-state-management/SKILL.md) | android, state, ui-state, viewmodel | Model screen state, events, reducers, and side effects for Android UIs with predictable lifecycle-aware ownership. |
| [`android-tv-compose`](ui/android-tv-compose/SKILL.md) | hardware-form-factors | Use when building an Android TV or Google TV app with Compose for TV (androidx.tv), including D-pad focus, remote navigation, TV-safe layouts, launcher setup, and… |
| [`android-ui-engineering`](ui/android-ui-engineering/SKILL.md) | — | Use when building UI with Jetpack Compose. Covers component design, state hoisting, recomposition optimization, Material 3 theming, Navigation 3, adaptive layouts for… |
| [`android-view-compose-interop`](ui/android-view-compose-interop/SKILL.md) | ui-ux | Use when mixing Android Views and Jetpack Compose: hosting Compose in a View or Fragment with ComposeView, hosting a View in Compose with AndroidView or… |
| [`android-viewsystem-foundations`](ui/android-viewsystem-foundations/SKILL.md) | android, xml, views, fragments | Handle XML layouts, ConstraintLayout, Fragments, ViewBinding, DataBinding, and classic Android UI lifecycle patterns. |
| [`android-wear-os-compose`](ui/android-wear-os-compose/SKILL.md) ⛔ | hardware-form-factors | Use when building Jetpack Compose for Wear OS, including rotary input and ambient modes. |
| [`android-webview`](ui/android-webview/SKILL.md) | core-android | Use when embedding a WebView in an Android app, including Compose AndroidView wrappers, WebView security settings, Safe Browsing, URL allowlists, SSL error handling,… |
| [`android-xr-jetpack-compose`](ui/android-xr-jetpack-compose/SKILL.md) | hardware-form-factors | Use when building Android XR headset apps with the Jetpack XR SDK and Jetpack Compose for XR, including spatial panels, subspace layouts, spatial input, and XR… |

## data

| Skill | Tags | When Copilot should read it |
|---|---|---|
| [`android-data-persistence`](data/android-data-persistence/SKILL.md) | — | Use when implementing local data storage with Room, DataStore, or offline-first patterns. Covers entities, DAOs, migrations, Paging3, and the repository pattern for… |
| [`android-local-persistence-datastore`](data/android-local-persistence-datastore/SKILL.md) | android, datastore, preferences, local-storage | Persist lightweight user and app preferences with DataStore, schema-safe models, and migration-aware defaults. |
| [`android-networking-retrofit`](data/android-networking-retrofit/SKILL.md) | integrations | Use when building or fixing the HTTP/REST layer of an Android app with Retrofit, OkHttp, and kotlinx.serialization, including auth headers, token refresh, timeouts,… |
| [`android-networking-retrofit-okhttp`](data/android-networking-retrofit-okhttp/SKILL.md) | android, networking, retrofit, okhttp | Build Android networking stacks with Retrofit, OkHttp, interceptors, API contracts, and resilient error handling. |
| [`android-offline-first`](data/android-offline-first/SKILL.md) | architecture | Use when implementing local data persistence, offline synchronization, or background data fetching for Android. |
| [`android-room-database`](data/android-room-database/SKILL.md) | android, room, database, migrations | Model Room entities, DAOs, transactions, migrations, schema exports, and test-safe local persistence. |
| [`android-room-datastore`](data/android-room-datastore/SKILL.md) | architecture | Use when implementing local persistence in Android with Room databases (entities, DAOs, migrations, Flow queries) or DataStore (Preferences and Proto) for settings and… |
| [`android-serialization-offline-sync`](data/android-serialization-offline-sync/SKILL.md) | android, serialization, offline-first, sync | Coordinate serialization, caching, conflict handling, and offline-first sync flows in Android apps. |
| [`android-storage-media-access`](data/android-storage-media-access/SKILL.md) | development | Use when reading, picking, or saving user photos, videos, audio, and documents on Android, including the Photo Picker, MediaStore, scoped storage rules, and the Storage… |

## testing

| Skill | Tags | When Copilot should read it |
|---|---|---|
| [`agent-regression-analysis`](testing/agent-regression-analysis/SKILL.md) | ai-native | Use when an agent must identify what a code change could break, by finding its callers, public API changes, shared state, and the tests that cover the affected… |
| [`agent-verification-gates`](testing/agent-verification-gates/SKILL.md) | ai-native | Use when an agent is about to report a change as complete, fixed, or passing, so that the claim is backed by named checks that were actually run and whose results are… |
| [`android-build-verification`](testing/android-build-verification/SKILL.md) | quality | Use when you change any file in an Android project and need to confirm it still compiles. MANDATORY after every change: run an assembledDebug build to catch compilation… |
| [`android-compose-ui-testing`](testing/android-compose-ui-testing/SKILL.md) | testing | Use when writing or fixing Jetpack Compose UI tests with ComposeTestRule, including finders, semantics, test tags, synchronization, and Hilt-enabled instrumented tests. |
| [`android-device-testing`](testing/android-device-testing/SKILL.md) | — | Use when writing or debugging instrumented tests (Espresso, UI Automator, Compose test rules), using ADB, managing emulators, or inspecting UI with Layout Inspector. |
| [`android-e2e-verification`](testing/android-e2e-verification/SKILL.md) | — | Use when a feature slice needs proof it works end-to-end on a device, or when closing the implement → run → assert loop for any UI-facing change. Maestro YAML flows… |
| [`android-emulator-automation`](testing/android-emulator-automation/SKILL.md) | android, adb, uiautomator, emulator, automation | Use semantic ADB and UIAutomator workflows to inspect, launch, and interact with Android apps from agents. |
| [`android-hardware-testing`](testing/android-hardware-testing/SKILL.md) | testing | Use when writing automated UIAutomator tests or setting up hardware mocking for Android tests. |
| [`android-maestro-e2e`](testing/android-maestro-e2e/SKILL.md) | testing | Use when writing end-to-end Android UI flows with Maestro YAML, running them on emulators or devices, or adding them to CI alongside Compose and Espresso tests. |
| [`android-screenshot-testing`](testing/android-screenshot-testing/SKILL.md) | testing | Use when implementing visual regression tests, verifying UI layouts, or using Paparazzi/Roborazzi for Android. |
| [`android-test-strategy`](testing/android-test-strategy/SKILL.md) | testing | Use when deciding which layer of an Android app should test a behavior, which test tool fits each layer, how much coverage to aim for, and how to keep the suite fast… |
| [`android-testing-ui`](testing/android-testing-ui/SKILL.md) | android, testing, ui-tests, instrumentation, screenshot | Validate Android UI behavior with Compose UI tests, Espresso-style checks, screenshot assertions, and accessibility verification. |
| [`android-testing-unit`](testing/android-testing-unit/SKILL.md) | android, testing, unit-tests, verification | Write fast, focused Android unit tests for reducers, use cases, repositories, and lifecycle-safe state holders. |
| [`android-ui-states-validation`](testing/android-ui-states-validation/SKILL.md) | android, ui, validation, edge-cases | Review Android UI flows for empty, loading, error, offline, and edge-case behavior before release. |
| [`android-unit-testing`](testing/android-unit-testing/SKILL.md) | testing | Use when writing or fixing unit tests, mocking objects, or testing reactive flows in Android. |
| [`test-driven-development`](testing/test-driven-development/SKILL.md) | — | Use when implementing new features or fixing bugs. Write tests before implementation following Red-Green-Refactor. Covers JUnit5, MockK, Compose test rules, and the… |

## build-release

| Skill | Tags | When Copilot should read it |
|---|---|---|
| [`android-api-compatibility`](build-release/android-api-compatibility/SKILL.md) | core-android | Use when code calls Android APIs newer than the app's minSdk, when raising minSdk or targetSdk, or when fixing NewApi and ObsoleteSdkInt lint issues by guarding calls… |
| [`android-ci-cd-expert`](build-release/android-ci-cd-expert/SKILL.md) | devops | Use when setting up continuous integration/deployment (GitHub Actions), Gradle Play Publisher, Fastlane, or R8 Proguard rules for Release builds. |
| [`android-ci-cd-release-playstore`](build-release/android-ci-cd-release-playstore/SKILL.md) | android, ci, cd, release | Automate Android CI, versioning, signing boundaries, release channels, and Play-ready delivery workflows. |
| [`android-dependency-audit`](build-release/android-dependency-audit/SKILL.md) | quality | Use when auditing Gradle dependencies for outdated versions, known vulnerabilities, version conflicts, and unused libraries before a release or a dependency upgrade. |
| [`android-detekt-expert`](build-release/android-detekt-expert/SKILL.md) | quality | Use when performing logic-based static analysis, detecting code smells, or configuring Detekt for Android. |
| [`android-gradle-build-logic`](build-release/android-gradle-build-logic/SKILL.md) | android, gradle, build, toolchain | Shape Android build logic with Gradle, version catalogs, plugins, convention patterns, and toolchain compatibility. |
| [`android-gradle-expert`](build-release/android-gradle-expert/SKILL.md) | development | Use when configuring Gradle builds, managing dependencies, or modularizing Android applications. |
| [`android-in-app-updates-review`](build-release/android-in-app-updates-review/SKILL.md) ⛔ | operations | Use when prompting users to update an Android app with the Play In-App Updates API, or asking for a Play In-App Review, including flexible and immediate update flows,… |
| [`android-ktlint-formatting`](build-release/android-ktlint-formatting/SKILL.md) | quality | Use when formatting Kotlin code, enforcing the Android style guide, or configuring KtLint for Android. |
| [`android-lint-and-quality`](build-release/android-lint-and-quality/SKILL.md) | quality | Use when setting up static analysis, enforcing coding standards, or configuring Detekt/KtLint for Android. |
| [`android-modernization`](build-release/android-modernization/SKILL.md) | development | Use when migrating an existing Android project to newer tooling or architecture, such as Java to Kotlin, XML to Jetpack Compose, RxJava to Coroutines and Flow, Dagger… |
| [`android-modularization`](build-release/android-modularization/SKILL.md) | android, modules, gradle, repository-design | Design Android repositories with feature, core, and build-logic modules that scale without cyclic dependencies. |
| [`android-release-readiness`](build-release/android-release-readiness/SKILL.md) | devops | Use when preparing an Android app release for Google Play, checking version codes, release signing, release build behavior, native library alignment, staged rollout,… |
| [`ci-cd-and-automation`](build-release/ci-cd-and-automation/SKILL.md) | — | Use when setting up or improving CI/CD pipelines for Android. Covers sequential quality gates, Gradle caching, emulator testing in CI, feature flags, and automated… |
| [`shipping-and-launch`](build-release/shipping-and-launch/SKILL.md) | — | Use when preparing to release an Android app to production. Pre-launch checklist covering code quality, security, performance, accessibility, Play Store requirements,… |

## performance

| Skill | Tags | When Copilot should read it |
|---|---|---|
| [`android-compose-performance`](performance/android-compose-performance/SKILL.md) | android, compose, performance, profiling | Profile and improve Compose recomposition, layout, scrolling, startup, and rendering performance in Android apps. |
| [`android-gradle-build-performance`](performance/android-gradle-build-performance/SKILL.md) | android, gradle, build-performance, ci, ksp | Diagnose and improve Android and Gradle build performance with scans, cache checks, and bottleneck audits. |
| [`android-macrobenchmark`](performance/android-macrobenchmark/SKILL.md) | performance | Use when evaluating App Startup Time, frame timing, and writing Baseline Profiles. |
| [`android-performance-audit`](performance/android-performance-audit/SKILL.md) | performance | Use when profiling Android apps, debugging memory leaks, optimizing Compose UI, or improving app startup time. |
| [`android-performance-observability`](performance/android-performance-observability/SKILL.md) | android, performance, observability, profiling | Measure startup, rendering, memory, jank, vitals, logs, and crash signals for Android apps with actionable traces. |
| [`performance-optimization`](performance/performance-optimization/SKILL.md) | — | Use when measuring or improving Android app performance. Covers Android Vitals (startup, jank, ANR), Macrobenchmark, APK size, recomposition tracing, and profiling with… |

## accessibility

| Skill | Tags | When Copilot should read it |
|---|---|---|
| [`android-accessibility`](accessibility/android-accessibility/SKILL.md) | accessibility | Use when improving app accessibility, ensuring WCAG compliance, or fixing TalkBack navigation for Android. |
| [`android-accessibility-guillemroca`](accessibility/android-accessibility-guillemroca/SKILL.md) | — | Use when building or reviewing Android UI for accessibility. Covers TalkBack, content descriptions, touch targets, Compose semantics, focus order, and Accessibility… |
| [`android-compose-accessibility`](accessibility/android-compose-accessibility/SKILL.md) | android, compose, accessibility, a11y | Make Compose interfaces accessible with semantics, announcements, contrast, focus order, and adaptive touch targets. |

## process

| Skill | Tags | When Copilot should read it |
|---|---|---|
| [`agent-codebase-navigation`](process/agent-codebase-navigation/SKILL.md) | ai-native | Use when an agent must find the files relevant to a change and trace how a symbol, route, or data flow connects across modules, including its definitions, callers,… |
| [`agent-context-engineering`](process/agent-context-engineering/SKILL.md) | ai-native | Use when an agent must work in a large codebase or a long session and should retrieve only the context the current step needs, instead of loading every file or relying… |
| [`agent-task-planning`](process/agent-task-planning/SKILL.md) | ai-native | Use when breaking a requirement into ordered milestones before implementing it, so that each milestone has an exit condition that can be verified. |
| [`agent-technical-documentation`](process/agent-technical-documentation/SKILL.md) | ai-native | Use when an agent must write architecture or implementation documentation for a codebase, grounded in the code it has read, with file citations, explicit open… |
| [`android-architecture`](process/android-architecture/SKILL.md) | — | Use when designing module structure, choosing architecture patterns (MVVM/MVI), setting up dependency injection, or defining layer boundaries in an Android project. |
| [`android-architecture-clean`](process/android-architecture-clean/SKILL.md) | android, architecture, clean-architecture, layers | Apply clean architecture boundaries, use cases, repositories, and lifecycle-aware presentation models in Android projects. |
| [`android-clean-architecture`](process/android-clean-architecture/SKILL.md) | architecture | Use when designing the architecture, data layer, domain models, or business logic for Android apps. |
| [`android-code-review-expert`](process/android-code-review-expert/SKILL.md) | quality | Use when performing a code review for Android pull requests, focusing on architecture, memory safety, and UI excellence. |
| [`android-debugging-expert`](process/android-debugging-expert/SKILL.md) | quality | Use when diagnosing an Android crash, ANR, lifecycle bug, or coroutine or Flow failure, where the fix must start from logcat, stack traces, and a reproduction rather… |
| [`android-feature-implementation`](process/android-feature-implementation/SKILL.md) | development | Use when implementing a new Android feature end to end in an existing project: clarifying requirements, identifying affected modules, planning, implementing UI, domain,… |
| [`android-repo-exploration`](process/android-repo-exploration/SKILL.md) | architecture | Use when starting work in an unfamiliar Android repository and you need to identify modules, dependencies, navigation, architecture, conventions, or how a feature flows… |
| [`api-and-interface-design`](process/api-and-interface-design/SKILL.md) | — | Use when designing interfaces between layers (Repository, UseCase, API client) or defining data contracts. Covers Retrofit interfaces, Room DAOs, Kotlin sealed classes,… |
| [`code-review-and-quality`](process/code-review-and-quality/SKILL.md) | — | Use when reviewing Android code (own or others'). Five-axis review framework: Correctness, Readability, Architecture, Security, Performance. Categorized findings with… |
| [`code-simplification`](process/code-simplification/SKILL.md) | — | Use when code is harder to understand than it needs to be. Guides incremental simplification that preserves behavior exactly, following project conventions and Kotlin… |
| [`constraint-driven-development`](process/constraint-driven-development/SKILL.md) | — | Use when an Android project has no written quality bar, when the user says "set up constraints" or "define our standards", when coverage, performance, or accessibility… |
| [`context-engineering`](process/context-engineering/SKILL.md) | — | Use when setting up a project for AI-assisted development or when agent output quality is poor. Guides writing rules files, structuring context, and managing the… |
| [`debugging-and-error-recovery`](process/debugging-and-error-recovery/SKILL.md) | — | Use when encountering unexpected behavior, crashes, or test failures in Android. Six-step triage from reproduction to regression guard, using Logcat, Android Studio… |
| [`deprecation-and-migration`](process/deprecation-and-migration/SKILL.md) | — | Use when deprecating APIs, bumping minSdk, migrating libraries (AndroidX, Compose, Kotlin versions), changing an API contract or database schema, or removing legacy… |
| [`documentation-and-adrs`](process/documentation-and-adrs/SKILL.md) | — | Use when making architectural trade-offs, changing public APIs, shipping user-facing features, or onboarding developers. Guides writing ADRs, inline documentation, and… |
| [`doubt-driven-development`](process/doubt-driven-development/SKILL.md) | — | Use when a decision is high-stakes and hard to reverse — architecture choices, data migrations, dependency adoption, public API contracts. Adversarial self-review that… |
| [`git-workflow-and-versioning`](process/git-workflow-and-versioning/SKILL.md) | — | Use when managing branches, commits, versioning, and release workflows for Android projects, or when cutting a release, choosing a version bump, tagging, or writing a… |
| [`idea-refine`](process/idea-refine/SKILL.md) | — | Use when a feature idea, project concept, or product direction is vague and needs sharpening before spec or implementation. Guides divergent exploration, convergent… |
| [`incremental-implementation`](process/incremental-implementation/SKILL.md) | — | Use when building features incrementally. Each increment leaves the system in a working, testable state. Covers vertical slicing, feature flags, and rollback-friendly… |
| [`interview-me`](process/interview-me/SKILL.md) | — | Use when requirements are vague, contradictory, or thinner than the work deserves — before writing a spec or starting implementation. Iterative questioning that raises… |
| [`planning-and-task-breakdown`](process/planning-and-task-breakdown/SKILL.md) | — | Use when starting implementation of a feature or change that involves multiple files or steps. Produces a structured task list with vertical slices, acceptance… |
| [`source-driven-development`](process/source-driven-development/SKILL.md) | — | Use when implementing framework-specific code (Jetpack Compose, Room, Hilt, Navigation, etc.). Every API usage must be backed by official documentation, not memory or… |
| [`spec-driven-development`](process/spec-driven-development/SKILL.md) | — | Use when starting new Android projects, features, or changes with unclear requirements. Guides writing a structured spec (SPEC.md) that becomes the shared source of… |
| [`using-agent-skills`](process/using-agent-skills/SKILL.md) | — | Use when starting a session or selecting a skill for a task. Meta-skill defining five core agent behaviors: assumption surfacing, confusion management, constructive… |

## other

| Skill | Tags | When Copilot should read it |
|---|---|---|
| [`android-adb-terminal`](other/android-adb-terminal/SKILL.md) | operations | Use when interacting with Android emulators or physical devices via ADB (Android Debug Bridge). |
| [`android-appfunctions`](other/android-appfunctions/SKILL.md) | ai-native | Use when exposing app actions to AI agents and system assistants with AppFunctions (androidx.appfunctions): declaring functions and serializable types, registering the… |
| [`android-automotive-apps`](other/android-automotive-apps/SKILL.md) | hardware-form-factors | Use when building apps for Android Auto or Android Automotive OS, including Car App Library templates, car media apps with Media3, host validation, and… |
| [`android-background-execution`](other/android-background-execution/SKILL.md) | core-android | Use when implementing background work in Android apps (API 30+), including WorkManager tasks, foreground services, and exact alarms, while respecting Doze mode and… |
| [`android-background-work`](other/android-background-work/SKILL.md) | — | Use when work must run outside the visible UI — sync, uploads, periodic jobs, long-running tasks. Covers WorkManager constraints and expedited work, foreground service… |
| [`android-bluetooth-ble`](other/android-bluetooth-ble/SKILL.md) | hardware-form-factors | Use when implementing Bluetooth Low Energy features, wrapping BLE callbacks in Flows, or handling Android 12+ Bluetooth permissions. |
| [`android-camerax-mlkit`](other/android-camerax-mlkit/SKILL.md) ⛔ | ai-native | Use when integrating CameraX with Google ML Kit for vision tasks. |
| [`android-connectivity`](other/android-connectivity/SKILL.md) | core-android | Use when checking or observing network connectivity in Android apps with ConnectivityManager: detecting the online state, reacting to network changes with… |
| [`android-coroutines-expert`](other/android-coroutines-expert/SKILL.md) | performance | Use when enforcing safe concurrency, correct Dispatcher usage, and proper Channel vs StateFlow patterns in ViewModels. |
| [`android-coroutines-flow`](other/android-coroutines-flow/SKILL.md) | android, coroutines, flow, async | Use coroutines, Flow, structured concurrency, dispatchers, and cancellation-safe Android async pipelines. |
| [`android-deep-links-app-links`](other/android-deep-links-app-links/SKILL.md) | integrations | Use when adding deep links, verified App Links, or custom URI schemes to an Android app, including intent filters, Navigation Compose deep links, assetlinks.json… |
| [`android-dependency-injection-hilt`](other/android-dependency-injection-hilt/SKILL.md) | architecture | Use when setting up or changing dependency injection in an Android app with Hilt: Application and Activity setup, ViewModel injection, modules, bindings, scopes, and… |
| [`android-di-hilt`](other/android-di-hilt/SKILL.md) | android, hilt, dependency-injection, testing | Wire Android dependency injection with Hilt, scopes, testing overrides, and module ownership boundaries. |
| [`android-enterprise-security`](other/android-enterprise-security/SKILL.md) | security | Use when hardening Android release builds against reverse engineering and tampering, covering R8 and ProGuard keep rules, root and tamper detection with the Play… |
| [`android-firebase-engagement`](other/android-firebase-engagement/SKILL.md) ⛔ | integrations | Use when adding Firebase Cloud Messaging push notifications, Crashlytics crash reporting, Firebase Analytics events, or Remote Config flags to an Android app. |
| [`android-gemini-nano`](other/android-gemini-nano/SKILL.md) ⛔ | ai-native | Use when integrating Google Gemini Nano via AICore for on-device ML. |
| [`android-google-workspace-expert`](other/android-google-workspace-expert/SKILL.md) ⛔ | integrations | Use when integrating Google Workspace APIs (Calendar, Drive, Docs) or implementing Google Sign-In with OAuth Scopes. |
| [`android-health-connect`](other/android-health-connect/SKILL.md) ⛔ | integrations | Use when reading or writing fitness and health data on Android with Health Connect, including SDK availability, permissions, record types, time-range queries,… |
| [`android-kmp-platform-channels`](other/android-kmp-platform-channels/SKILL.md) | cross-platform | Use when bridging native iOS and Desktop APIs back into a Kotlin Multiplatform shared module. |
| [`android-kmp-shared`](other/android-kmp-shared/SKILL.md) | architecture | Use when building Kotlin Multiplatform (KMP) shared modules, integrating with iOS, or sharing business logic across platforms. |
| [`android-kotlin-core`](other/android-kotlin-core/SKILL.md) | android, kotlin, foundation, api-design | Use Kotlin idioms safely in Android apps, including nullability, data classes, sealed types, extension functions, and collection pipelines. |
| [`android-local-stt-tts`](other/android-local-stt-tts/SKILL.md) | ai-native | Use when adding on-device Speech-to-Text or Text-to-Speech without cloud latency. |
| [`android-location-maps`](other/android-location-maps/SKILL.md) ⛔ | hardware-form-factors | Use when integrating the Google Maps SDK, FusedLocationProvider, or background GeoFencing. |
| [`android-media-and-image-expert`](other/android-media-and-image-expert/SKILL.md) | ui-ux | Use when loading images with Coil/Glide, implementing video playback with Media3/ExoPlayer, or handling media metadata in Android. |
| [`android-media-files-sharing`](other/android-media-files-sharing/SKILL.md) | android, media, files, sharing | Use modern Android file, media, picker, FileProvider, and share-sheet APIs with minimal permissions. |
| [`android-media3-exoplayer`](other/android-media3-exoplayer/SKILL.md) | core-android | Use when implementing background playback, audio focus, or Picture-in-Picture mode for the playing Activity. |
| [`android-modernization-upgrade`](other/android-modernization-upgrade/SKILL.md) | android, modernization, upgrade, legacy | Bring very old Android projects to a current supported baseline with staged upgrades, deprecated API replacement, 16 KB alignment checks, and explicit handoff to… |
| [`android-notifications`](other/android-notifications/SKILL.md) | core-android | Use when posting notifications in Android apps: notification channels, the POST_NOTIFICATIONS runtime permission on Android 13+, PendingIntent mutability, notification… |
| [`android-passkeys-credential-manager`](other/android-passkeys-credential-manager/SKILL.md) ⛔ | security | Use when adding passkeys, saved passwords, or Sign in with Google to an Android app with Credential Manager, including Digital Asset Links setup and server-side… |
| [`android-permissions-activity-results`](other/android-permissions-activity-results/SKILL.md) | android, permissions, activity-result, capabilities | Use modern permission requests, Activity Result APIs, and capability-gated UX in Android flows. |
| [`android-play-billing`](other/android-play-billing/SKILL.md) ⛔ | integrations | Use when implementing in-app products or subscriptions with the Google Play Billing Library, including connection, product queries, purchase flow, acknowledgment,… |
| [`android-privacy-compliance`](other/android-privacy-compliance/SKILL.md) | security | Use when auditing or implementing privacy and data protection in an Android app: sensitive data storage, permission scope, logging of personal data, backup and export… |
| [`android-process-lifecycle`](other/android-process-lifecycle/SKILL.md) | core-android | Use when state must survive activity recreation or process death, when choosing between ViewModel, SavedStateHandle, rememberSaveable, and persistent storage, or when… |
| [`android-rag-local`](other/android-rag-local/SKILL.md) | ai-native | Use when implementing local Retrieval-Augmented Generation using Room and vector embeddings. |
| [`android-rxjava-to-coroutines-migration`](other/android-rxjava-to-coroutines-migration/SKILL.md) | android, rxjava, coroutines, flow, migration | Migrate Android RxJava code to Kotlin coroutines and Flow with safe lifecycle-aware replacements. |
| [`android-security-best-practices`](other/android-security-best-practices/SKILL.md) | android, security, privacy, hardening | Apply Android app security guidance around secrets, storage, network trust, exported components, and least privilege. |
| [`android-security-hardened`](other/android-security-hardened/SKILL.md) | security | Use when securing Android applications, implementing Biometric auth, or encrypting sensitive data locally. |
| [`android-sensors`](other/android-sensors/SKILL.md) | hardware-form-factors | Use when reading device hardware sensors with SensorManager: accelerometer, gyroscope, rotation vector, step counter, significant motion, and ambient sensors. Covers… |
| [`android-workmanager-notifications`](other/android-workmanager-notifications/SKILL.md) | android, workmanager, notifications, background-work | Schedule reliable background work, reminders, and notification delivery with WorkManager and Android execution limits. |
| [`observability-and-instrumentation`](other/observability-and-instrumentation/SKILL.md) | — | Use when adding logging, crash reporting, or performance monitoring, or before shipping a release that must be watched in production. Covers Crashlytics, Play Vitals… |
| [`security-and-hardening`](other/security-and-hardening/SKILL.md) | — | Use when handling sensitive data, authentication, network communication, or before shipping to the Play Store. Three-tier framework (Always Do, Ask First, Never Do)… |

## Blocked: needs Firebase / Google Play Services / ML Kit / Play Billing

Kept for reference only. Never copy their dependencies, Gradle setup or manifest entries into this app.

| Skill | Depends on |
|---|---|
| [`android-camerax-mlkit`](other/android-camerax-mlkit/SKILL.md) | Google ML Kit |
| [`android-firebase-engagement`](other/android-firebase-engagement/SKILL.md) | Firebase |
| [`android-gemini-nano`](other/android-gemini-nano/SKILL.md) | AICore (Gemini Nano), shipped through Google Play |
| [`android-google-workspace-expert`](other/android-google-workspace-expert/SKILL.md) | Google Play Services auth (play-services-auth) |
| [`android-health-connect`](other/android-health-connect/SKILL.md) | Health Connect, which is distributed through Google Play |
| [`android-in-app-updates-review`](build-release/android-in-app-updates-review/SKILL.md) | Play Core in-app updates |
| [`android-location-maps`](other/android-location-maps/SKILL.md) | Google Play Services location and the Maps SDK |
| [`android-passkeys-credential-manager`](other/android-passkeys-credential-manager/SKILL.md) | the Play Services Credential provider |
| [`android-play-billing`](other/android-play-billing/SKILL.md) | Google Play Billing (com.android.billingclient) |
| [`android-wear-os-compose`](ui/android-wear-os-compose/SKILL.md) | Wear OS / Google Play Services DataClient |
