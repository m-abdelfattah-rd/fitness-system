---
name: rtl-render-matrix
description: Use when adding a screen, changing the theme, or claiming the app is RTL-correct: renders every screen in an Arabic locale qualifier and keeps the LTR render only as a control, so a mirroring or truncation regression is visible before a device run.
---

# The RTL render matrix

## When to use
- A new screen or a theme change.
- Before claiming "the app is RTL" or "Arabic is done".
- When a string change could truncate (arabic-ui-copy-review found the new text).
- Before the device capture decision (device-capture-budget): renders are the cheap layer.

**Not for**: reading-order assertions on a single line (rtl-reading-order-test), or device screenshots.

## The state this skill exists to fix
`docs/ui/captures/render/` holds 24 renders produced by `ScreenRendersTest.kt` through the `android` workflow, and `docs/ui/captures/README.md` is explicit that a render proves layout and text for a fake state, not behaviour. What the set does not do is run in an Arabic qualifier by default: the class renders in the JVM default configuration, so direction comes from the theme's forced RTL rather than from a locale, and truncation at Arabic string lengths is not measured.

## The rule
Every screen has a render in `ar-rEG` at a fixed width. An LTR render exists only as a control for direction-specific code. Both come from the same state, and the pair is reviewed together.

## Steps
1. Read the existing harness before adding:
       sed -n '1,60p' app/src/test/java/com/mohammad/sport/ScreenRendersTest.kt
       ls docs/ui/captures/render | head -30
       sed -n '1,40p' docs/ui/captures/README.md
2. Parameterise the class over two configurations, `ar-rEG-w411dp-h891dp-xhdpi` and `en-rUS-w411dp-h891dp-xhdpi`, and capture with a name that carries the locale:
       @Config(qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
       fun dashboard_ar() { compose.setContent { SportTheme { DashboardContent(state) } }; onRoot().captureRoboImage(".../dashboard-ar.png") }
3. Drive the theme from the locale in the test, not from the forced RTL in `ui/Theme.kt`, so the render proves what a user with an Arabic phone sees. If the app forces RTL regardless of locale (it does, from #70), say so in the README and keep one render that proves the forcing.
4. Cover the states that change layout: empty, filled, long value, long label, dialog. A render of the happy path only hides truncation.
5. Name files `<screen>-<state>-<locale>.png` and keep an index row per file, as `docs/ui/captures/README.md` already does for device captures.
6. Diff the pair in review: a mirrored layout that loses a leading icon, or a label that truncates in Arabic and not in English, is the finding.
7. Assert what a render cannot: pair each render with one semantics assertion (text present, order per rtl-reading-order-test) so the render is not the only evidence.

## Failure modes this prevents
- RTL that "works" because the theme forces direction, while an Arabic phone with a different locale shows something else.
- Arabic labels that truncate because the English string was the design target.
- A screen added with no render at all, so the visual set silently stops covering the app.
- A render set treated as behaviour proof (it is not).

## Evidence required before done
- The render file names added, with their locale suffix.
- The index rows in `docs/ui/captures/README.md`.
- One semantics assertion per new screen.
- The workflow step or task that produces the set, and the run id.

## Relation to the existing library
- Extends team/skills/android-screenshot-testing and .github/skills/testing/android-screenshot-testing: they cover producing renders; **this skill wins** on the RTL matrix and the locale qualifier for this app. Use theirs for Roborazzi API details.
- Extends .github/skills/ui/android-adaptive-layouts for other widths and form factors.
