# Design tokens — dark theme

The app's whole look now comes from one theme. No screen paints its own colours.

- Theme entry point: `app/src/main/java/com/mohammad/sport/ui/Theme.kt` (`SportTheme`)
- Token file: `app/src/main/java/com/mohammad/sport/ui/theme/Tokens.kt`
- Type scale: `app/src/main/java/com/mohammad/sport/ui/theme/Type.kt`
- Shapes: `app/src/main/java/com/mohammad/sport/ui/theme/Shape.kt`
- Components: `app/src/main/java/com/mohammad/sport/ui/theme/Components.kt`

## Where the colours come from

Not from memory. Two current sources, both read on 19 December 2026:

1. **The MyFitnessPal app's own colour catalogue**, version 26.47.0 (checked 13 Dec
   2026), as published by <https://234native.com/tools/color-check/myfitnesspal>. That
   page lists the app's named colours with their light and dark values; every hex below
   is copied from its dark column and the MFP token name is kept in the code comment so
   anyone can re-check it.
2. **myfitnesspal.com's palette** (Royal Blue `#0066EE`, Midnight Blue `#151824`,
   gradients `#0066EE → #9383FB`) from
   <https://www.colorfetch.com/palette/myfitnesspal.com> and
   <https://sitestyleguide.com/myfitnesspal.com>.

The site's `#151824` and the app's `bgSurfaceDefault` dark `#0B141E` are the same family;
the app values win where they disagree, because that is the surface the user actually
looks at.

## Colour roles

| Role | Dark value | MFP source token | Where it lands |
|---|---|---|---|
| Canvas | `#0B141E` | `bgSurfaceDefault` (dark) | `background`, `surfaceContainerLowest`, window background |
| Surface (cards) | `#141F2B` | `bgSurfaceSecondary` (dark) | `surface`, `surfaceContainer` |
| Raised surface | `#1C2836` | `bgSurfaceTertiary` (dark) | `surfaceVariant`, `surfaceContainerHigh` |
| Highest surface | `#24303F` | one step above tertiary | `surfaceContainerHighest`, `surfaceBright` (default M3 `Card`) |
| Inset / divider | `#2A3747` | `bgInfoDefault` / `borderDefault` (dark) | `outline`, chart track, card border |
| Soft divider | `#22303F` | — | `outlineVariant`, in-card dividers |
| Text | `#FFFFFF` | `contentDefault` (dark) | `onSurface`, `onBackground` |
| Secondary text | `#BCC4CD` | `contentSecondary` (dark) | `onSurfaceVariant` |
| Tertiary text | `#99A5B2` | `contentTertiary` (dark) | `contentTertiary` |
| Faded text | `#55606D` | `contentFaded` (dark) | disabled / placeholder |
| Brand / primary | `#4F9AFF` | `brandPrimary` (dark) | `primary`, links, selected tab |
| On primary | `#0B141E` | `contentDefault` (light) | text on blue fills |
| Primary container | `#052B5C` | `bgActionDefault` (dark) | `primaryContainer`, pills |
| On primary container | `#B8D5F9` | `contentActionDefault` (dark) | `onPrimaryContainer`, pill text |
| Secondary | `#9D95FF` | `contentPremiumPlusAccent` (dark) | `secondary` |
| Premium gold | `#FFC245` | `contentPremiumAccent` / `borderPremiumDefault` | `tertiary`, `premium` |
| Premium gold strong | `#FFC600` | `brandPremium` (dark) | locked-feature accents |
| Error | `#F4776A` | `borderDangerDefault` (dark) | `error`, `danger` |
| Error container | `#4D0B0A` | `bgDangerDefault` (dark) | `errorContainer` |
| Success | `#36C682` | `brandTertiary` (dark) | `success` |
| Warning | `#E8B931` | `borderWarningDefault` (dark) | `warning` |
| Carbs | `#2BB9B0` | `bgBrandCarb` (same both modes) | `macroCarb` |
| Protein | `#FEB13D` | `bgBrandProtein` (same both modes) | `macroProtein` |
| Fat | `#C576E1` | `bgBrandFat` (dark) | `macroFat` |

The macro trio is deliberately **not** in the Material colour scheme: MFP keeps carbs,
protein and fat fixed so the same colour means the same macro everywhere. It lives in
`SportExtendedColors` and is read with `SportTheme.colors.macroProtein` and friends.

## Typography

One Arabic family for everything: **Noto Sans Arabic** (SIL Open Font License), bundled at
`app/src/main/res/font/noto_sans_arabic.ttf` with the licence next to it. It carries
Arabic, Latin and the digits, so a line that mixes "1240 سعرة" has no weight or height
jump.

| Style | Size / line height | Weight | Used for |
|---|---|---|---|
| displaySmall | 34 / 44 | Bold | hero numbers |
| headlineLarge | 30 / 40 | Bold | today's calorie number |
| headlineMedium | 28 / 38 | Bold | app title |
| headlineSmall | 24 / 34 | SemiBold | screen titles |
| titleLarge | 22 / 30 | SemiBold | section titles |
| titleMedium | 18 / 26 | Medium | card values |
| titleSmall | 16 / 24 | Medium | list headers |
| bodyLarge | 16 / 26 | Normal | body |
| bodyMedium | 14 / 22 | Normal | list rows, labels |
| bodySmall | 12 / 20 | Normal | metadata |
| labelLarge | 14 / 20 | Medium | buttons, pills |
| labelMedium | 12 / 18 | Medium | badges |
| labelSmall | 11 / 16 | Medium | the nine tab labels |

Arabic is never letter-spaced: every style sets `letterSpacing = 0`.

## Spacing, radii, elevation

- Spacing is a 4dp grid: 2, 4, 8, 12, 16, 20, 24, 32 (`SportSpacing`).
- Direction: the app is Arabic RTL. Every offset in the theme work uses symmetric
  horizontal padding or `start`/`end`, never `left`/`right`, so the layout direction
  carries the whole theme. Nothing in the token layer pins a side.
- Radii: 8 / 12 / 16 / 20 / 28, and `pill = 999dp` (`SportRadius`, `SportShapes`). Cards
  use 20dp, matching MFP's 20px card corners.
- Elevation: 0 / 1 / 3 / 6 (`SportElevation`). Dark surfaces separate themselves with a
  tonal step plus a 1dp `#2A3747` border, not with a shadow.

## Component patterns

`Components.kt` holds the three patterns every screen needs:

- `SportCard` — `#141F2B` surface, 20dp corners, 1dp border, 16dp padding.
- `SportPill` — fully round, `#052B5C` fill, `#B8D5F9` label, single line.
- `SportPremiumPill` — gold container with gold text, used to mark a locked Premium
  feature. Never a primary action: gold is a gate, not a button.
- `SportProgressBar` — round track `#2A3747`, fill in the role colour.

## What changed in the screens

Only where a screen had its own colours or sizes:

- `ui/Content.kt` — the progress bar's two hardcoded colours (`#E0E0E0`, `#1B6B4A`) now
  come from the theme, and its 30 hardcoded `fontSize` literals now use the type scale.
- `ui/Exercises.kt` — the video surface's `Color.Black` / `Color.White` became
  `videoSurface` / `onVideoSurface`.
- `ui/screens/DashboardScreen.kt` — the three macro colours now use the macro trio
  instead of `primary` / `tertiary` / `secondary`, and its action pill uses the pill
  tokens.
- `ui/Screens.kt` — the nine-tab bar moved into `AppNavBar` unchanged in behaviour so it
  can be screenshotted on its own.

Everything else (Today, Diary, Goals, Settings, food search, workouts, water, fasting,
backup) inherits the new scheme, type and shapes with no per-screen edit.

## Verification

CI renders the real screens with Roborazzi on the branch; the PNGs are committed under
`docs/ui/captures/`:

- `docs/ui/captures/renders-before/` — one capture of the old light theme, taken before
  the rebase onto main `2c8e153`; not a current baseline
- `docs/ui/captures/renders-after/` — regenerated on every push to this branch

Same tests, same device qualifiers (`ar-rEG-w411dp-h891dp-xhdpi`).
