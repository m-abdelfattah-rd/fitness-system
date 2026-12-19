# Design tokens — ported from SparkyFitness

Checked 19 Dec 2026 against `github.com/CodeWithCJ/SparkyFitness`, commit
`cd9c196ee6fb6671d2b3743ffb8b31488315bac8` (2026-12-19). Every value below has the
file and line it came from. Nothing here is invented; where our app has to differ,
the deviation is listed at the end with its reason.

The MyFitnessPal palette that earlier revisions of this file carried is gone. MFP is
now used only as a feature/IA reference (see `feature-parity.md`).

## Colour

Dark theme only (the app is dark by default). Source of truth is
`SparkyFitnessMobile/global.css` `@variant dark` (lines 150–215); the same values
appear as hex in `SparkyFitnessMobile/DESIGN.md` where noted.

| Token (`SparkyColor`) | Value | Source |
| --- | --- | --- |
| `Canvas` | `#0C0E12` | global.css:151 `--color-background`; DESIGN.md:37 |
| `Surface` | `#13161B` | global.css:152 `--color-surface`; DESIGN.md:38 |
| `Raised` | `#1C1F26` | global.css:153 `--color-raised`; DESIGN.md:39 |
| `Control` | `#2A2E37` | global.css:154 `--color-control`; DESIGN.md:40 |
| `Chrome` | `#0E1116` | global.css:155 `--color-chrome`; DESIGN.md:41 |
| `BorderSubtle` | `#1E2229` | global.css:157 `--color-border-subtle` |
| `Border` | `#272C35` | global.css:158 `--color-border`; DESIGN.md:50 |
| `BorderStrong` | `#303541` | global.css:159 `--color-border-strong` |
| `ChromeBorder` | `#212630` | global.css:160 `--color-chrome-border`; DESIGN.md:52 |
| `TextPrimary` | `#E8EAEE` | global.css:162; DESIGN.md:59 |
| `TextSecondary` | `#C7CAD1` | global.css:163; DESIGN.md:60 |
| `TextMuted` | `#737B8C` | global.css:164; DESIGN.md:61 |
| `Accent` | `#427CF0` | global.css:167 `--color-accent-primary`; DESIGN.md:68 |
| `AccentMuted` | `#7096E1` | global.css:168 |
| `AccentText` | `#F0F5FF` | global.css:170 |
| `OnAccent` | `#081430` | global.css:171; DESIGN.md:70 |
| `Link` | `#5E8EED` | global.css:173; DESIGN.md:62 |
| `TabActive` | `#427CF0` | global.css:175; DESIGN.md:73 |
| `TabInactive` | `#7B899D` | global.css:176; DESIGN.md:74 |
| `Calories` | `#8792E3` | global.css:180 `--color-calories` |
| `Protein` | `#E3AE63` | global.css:181 `--color-macro-protein` |
| `Carbs` | `#89C88D` | global.css:182 `--color-macro-carbs` |
| `Fat` | `#78C4DD` | global.css:183 `--color-macro-fat` |
| `Fiber` | `#568F5C` | global.css:184 `--color-macro-fiber` |
| `Hydration` | `#4799C2` | global.css:186 `--color-hydration` |
| `Exercise` | `#3EB68A` | global.css:187 `--color-exercise` |
| `ProgressTrack` | `#233453` | global.css:205; DESIGN.md:154 |
| `ProgressRail` | `#18243A` | global.css:206; DESIGN.md:155 |
| `Overfill` | `#E16B71` | global.css:207; DESIGN.md:156 |
| `BgSuccess` | `#1F4136` | global.css:209 |
| `BgInfo` | `#1B2741` | global.css:210 |
| `BgWarning` | `#574223` | global.css:211 |
| `BgDanger` | `#913639` | global.css:212 |
| `BgDangerSubtle` | `#441819` | global.css:213 |
| `TextSuccess` | `#C8F9E9` | global.css:215 |
| `TextInfo` | `#D1E5FF` | global.css:218 |
| `TextWarning` | `#FAE9BD` | global.css:219 |
| `TextDanger` | `#FAE5E6` | global.css:221 |
| `IconSuccess` | `#3ECC7B` | global.css:216 |
| `IconWarning` | `#F5B13D` | global.css:220 |
| `IconDanger` | `#ED5E63` | global.css:223 |
| `Pr` | `#F4C452` | global.css:224; DESIGN.md:89 |

Light-theme values (`LightCanvas` `#F2F4F7`, `LightSurface` `#F9FAFB`,
`LightRaised` `#FFFFFF`, `LightTextPrimary` `#0F1729`, `LightTextSecondary`
`#536379`, `LightAccent` `#5087F7`) come from global.css:17–40 and DESIGN.md:37–59.
They are kept but not used: the app ships dark.

## Type

Scale from `SparkyFitnessMobile/DESIGN.md`:231–262. Tailwind default sizes are the
real ones SparkyFitness renders (DESIGN.md:231): 12, 14 and 16 carry the UI.
Semibold is the default emphasis, then medium, then bold (DESIGN.md:234). No
letter-spacing anywhere.

| Role | Size / line | Weight | Used for | Source |
| --- | --- | --- | --- | --- |
| displayLarge | 36 / 44 | Bold | max display | DESIGN.md:231 |
| displayMedium | 30 / 38 | Bold | detail hero | DESIGN.md:242 |
| displaySmall | 24 / 32 | Bold | — | DESIGN.md:231 |
| headlineLarge | 30 / 38 | Bold | screen detail title | DESIGN.md:242 |
| headlineMedium | 24 / 32 | Bold | ring centre value | DESIGN.md:261 |
| headlineSmall | 24 / 32 | Bold | tab-root hero title | DESIGN.md:241 |
| titleLarge | 20 / 28 | SemiBold | stat tile value | DESIGN.md:262 |
| titleMedium | 16 / 24 | SemiBold | row title, button label | DESIGN.md:250, 286 |
| titleSmall | 14 / 20 | SemiBold | dashboard card title | DESIGN.md:246 |
| bodyLarge | 16 / 24 | Normal | input text | DESIGN.md:255 |
| bodyMedium | 14 / 20 | Normal | body copy | DESIGN.md:253 |
| bodySmall | 12 / 16 | Normal | caption / footnote | DESIGN.md:257 |
| labelLarge | 14 / 20 | Medium | form field label | DESIGN.md:254 |
| labelMedium | 12 / 16 | Medium | overline, tab label | DESIGN.md:258 |
| labelSmall | 11 / 14 | Medium | micro caption (10–11px) | DESIGN.md:259 |

## Spacing and radii

- Spacing `4 / 8 / 12 / 16` — global.css:6–9.
- Radii: `8` small, `12` inputs and controls, `16` cards, buttons, sheets, menus;
  fully round for chips, pills and the add button — DESIGN.md:282.
  The old 20/28 steps were not in the source, so they now resolve to 16.
- Card: `bg-surface rounded-xl p-4 shadow-sm`, dashboard cards add `mb-3`
  (16 dp bottom gap) — DESIGN.md:308. No border; dark depth comes from surface
  steps, not shadows (DESIGN.md:21).
- Button: 14 dp vertical and 16 dp horizontal padding, 16 dp radius, 16 px
  semibold label — DESIGN.md:286, 295.

## Components ported

| Component | Source |
| --- | --- |
| `SportRing` — 160 dp, 12 dp stroke, round cap, starts at −90° | `SparkyFitnessMobile/src/components/ProgressRing.tsx:31–99`; sizes from `CalorieRingCard.tsx:63–69` |
| `SportMacroTile` — compact: 12 label, 11 value, 6 dp bar, 3 dp radius, 11 caption | `SparkyFitnessMobile/src/components/MacroCard.tsx:90–175` |
| `SportCard` / `SportCardTitle` | DESIGN.md:308, 246 |
| `SportPrimaryButton` | DESIGN.md:286, 295 |
| `SportProgressBar` | `MacroCard.tsx:119–159` |
| `sparkyTabColors` + nav chrome | `SparkyFitnessMobile/src/components/CustomTabBar.tsx:31–46, 141`; DESIGN.md:73–74 |

## Deviations from the source, and why

1. **Font family.** SparkyFitness uses the platform system font (DESIGN.md:231).
   We ship Noto Sans Arabic (`res/font/noto_sans_arabic.ttf`, SIL OFL) because the
   app is Arabic-first and the weights must match across Arabic and digits. Sizes
   and weights are unchanged.
2. **Tab label size 10 sp instead of 12** (DESIGN.md:258). Nine Arabic tab labels
   in a 411 dp bar do not fit at 12 without wrapping or ellipsis; the user's
   constraint is that the nine-tab bar survives with no wrapped labels.
3. **Premium pill.** SparkyFitness has no Premium token. The pill uses Sparky's
   own `--color-raised` surface with `--color-pr` gold text, both from the source.
4. **RTL.** The whole app is Arabic, so layout direction is RTL from the theme
   (`Theme.kt`). Padding and alignment use symmetric or start/end values only;
   no left/right in layout code.
