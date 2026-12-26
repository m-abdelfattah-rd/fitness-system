---
name: theme-tokens-and-contrast
description: Use when changing colours, shapes, typography or the dark theme, or when a screen hardcodes a colour or a dp. Keeps the Sparky tokens authoritative, keeps contrast readable in Arabic, and stops the shell from swallowing screen content.
---

# Theme tokens and contrast

## When to use
- Adding or changing a colour, shape, spacing or type style.
- A screen sets `Color(0xFF...)`, `.dp`, or `fontSize` directly.
- Dark mode looks wrong on one screen.
- The theme shell changed and a screen lost content (F-17).

**Not for**: the Arabic typeface licence (licensing-and-attribution), or layout direction (team RTL skills).

## The state this skill exists to fix
The theme is `ui/theme/Tokens.kt`, `Shape.kt`, `Type.kt`, `Components.kt` and the shell merged in #91, with a dark scheme by default (#67, #68) and the Noto Sans Arabic font (#103). #66 and #113 carry the MyFitnessPal-style dark theme work. The known regression: when the shell landed, the add-food empty states disappeared, and the fix was made in `Content.kt` rather than in the tests (F-17). The lesson is that a theme change can remove content, and nothing caught it.

## The rule
A screen takes colours, type and spacing from the theme. A literal colour or size in a screen is a defect unless it is a token definition. Every theme change is proved by a render of at least one content-heavy screen plus a contrast check on the primary text and the accent.

## Steps
1. Find the literals:
       grep -rnE 'Color\(0x|\.sp\b|fontSize =|Color\.(White|Black|Gray)' app/src/main/java/com/mohammad/sport/ui --include=*.kt | grep -v theme/ | head -40
2. Replace them with tokens from `ui/theme/Tokens.kt`. If the token does not exist, add it there with a name that says what it is for (`surfaceMuted`, `kcalAccent`), not what it looks like (`gray700`).
3. Contrast: primary text on background at least 4.5:1, large text and icons at least 3:1, in both the light and dark schemes. Check with a contrast calculator on the actual hex values from the tokens, and record the pair and the ratio.
4. Arabic text needs its own check: the font is Noto Sans Arabic, which is taller than Roboto at the same size. Verify line height and clipping on a screen with two lines of Arabic and a number (rtl-reading-order-test covers order, this covers clipping).
5. Theme changes land with renders, not with a promise: capture at least one content-heavy screen (dashboard, diary, add food) before and after, in `ar-rEG`, and compare them (roborazzi-verify-not-record).
6. Never let the shell draw over content: if a scaffold, a surface or a background is added, the content must be inside it. F-17 is the precedent: an empty state vanished because the shell painted over it.
7. Keep one dark scheme: the app is dark by default (#67). A screen that assumes light mode is a defect; check it in the default scheme, not in a preview.

## Failure modes this prevents
- A theme change that silently removes an empty state (F-17).
- Hardcoded greys that fail contrast in dark mode.
- Arabic text clipped because the line height was tuned for Latin.
- Two dark palettes (theme tokens and MFP colours) drifting apart.

## Evidence required before done
- The list of literals replaced, with the token names.
- Contrast ratios for the main pairs, with the hex values.
- Before/after renders of one content-heavy screen.
- The font and line-height note for the Arabic case.

## Relation to the existing library
- Extends .github/skills/ui/android-compose-design-system, .github/skills/ui/android-design-system-m3 and .github/skills/ui/android-material3-design-system: they cover token architecture in general; **this skill wins** on this app's tokens, the dark default and the Arabic type constraints. Use theirs for Material 3 theming mechanics.
- Extends team/skills/android-compose-accessibility for contrast and touch targets from the accessibility side.
