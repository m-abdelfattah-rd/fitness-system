---
name: navigation-and-back-stack
description: Use when adding a tab, a screen, a dialog route or a deep entry in fitness-system, and when back behaves unexpectedly. Covers the nine-tab shell, back handling, state restore across process death, and the label-width trap.
---

# Navigation and the back stack

## When to use
- Adding or removing a tab or screen (`ui/Screens.kt`).
- Back does something surprising: exits the app, returns to the wrong tab, loses form state.
- A notification or intent opens the app in the wrong place.
- Before a release: the navigation sweep.

**Not for**: the visual design of a tab bar (theme-tokens-and-contrast), or the screen's state shape (viewmodel-state-contract).

## The state this skill exists to fix
The app is a single activity with nine tabs wired in `ui/Screens.kt`: اليوم، لوحة، يوميات، أهداف، أكل، الجسم، تمارين، مساعد، نسخ. The project has already hit the tab-count trap once: nav labels wrapped when the count reached nine (`adf39ed`, F-11). Screens behind tabs (food search and entry, exercise detail and player, water, fasting, settings, onboarding) are managed in the same file, and there is no Navigation library: the app navigates with state, not with a NavController.

## The rule
One place decides which screen is shown and what the back gesture does, and every screen declares whether it owns its own state. Adding a tab is a change to that one place plus a render of the tab bar at its widest label, not an addition to a list of ifs scattered across screens.

## Steps
1. Read the shell:
       grep -n "selectedTab\|when (tab)\|onBack\|BackHandler\|rememberSaveable\|currentScreen" app/src/main/java/com/mohammad/sport/ui/Screens.kt | head -40
2. Adding a tab: check the bar at nine plus one. Labels wrap at 411dp with Arabic text; render the bar with the longest label in `ar-rEG` before merging (rtl-render-matrix).
3. Back behaviour, explicitly:
   - inside a tab's sub-screen: back returns to the tab's root, not to the previous tab
   - on a tab root: back exits (Android convention) or asks to confirm if a draft exists
   - during a form with unsaved input: back asks before discarding (silent-input-contract covers the input side)
   Implement with `BackHandler` in the screen that owns the sub-state, not globally.
4. State restore: anything the user typed must survive a low-memory kill. Use `rememberSaveable` for small UI state and the ViewModel for data; test with "Don't keep activities" on the emulator, or `adb shell am kill com.mohammad.sport` while the app is backgrounded.
5. Deep entries: if a notification or intent opens a screen, route it through the same selection state so back has a coherent stack.
6. Test the navigation, not the visuals: a Compose test that clicks a tab, clicks into a sub-screen, presses back, and asserts the visible screen; plus a test that the tab bar shows all nine labels without truncation.

## Failure modes this prevents
- Back from the food search returning to the dashboard instead of the food tab.
- A tenth tab that truncates three labels.
- A half-filled form lost when Android kills the app in the background.
- Two code paths that both decide the current screen, disagreeing after a restore.

## Evidence required before done
- The navigation change in `Screens.kt`, quoted, and where back is handled.
- A navigation test name per path added.
- The tab-bar render at the widest label, in `ar-rEG`.
- A note on what survives process death, and how it was checked.

## Relation to the existing library
- Extends team/skills/navigation-3 and .github/skills/ui/android-navigation-3: they cover Jetpack Navigation 3, which this app does not use; **this skill wins** for this app's state-based shell. Read them only if the project decides to adopt Navigation 3, and then treat the migration as its own change.
- Extends .github/skills/ui/android-navigation-expert and .github/skills/other/android-deep-links-app-links for typed routes and deep links if they are added.
