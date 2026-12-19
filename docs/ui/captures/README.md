# UI captures

These PNGs are **Roborazzi renders produced by CI from this branch**, not device
screenshots. They are the review artifact for the dark-theme change; the device proof
for the finished build comes from the APK run on the phone.

- `renders-before/` — the branch before the theme commit: same tests, old theme.
- `renders-after/` — the branch with the theme applied.

Both runs use the same qualifiers (`ar-rEG-w411dp-h891dp-xhdpi`, sdk 34) and the same
test file (`app/src/test/java/com/mohammad/sport/ScreenshotTest.kt`), so the only
difference between the two sets is the theme.

| File | Screen |
|---|---|
| `02-today.png` | Today |
| `20-dashboard.png` | Dashboard |
| `21-assistant.png` | Assistant |
| `22-nine-tab-bar.png` | the nine-tab bottom bar on its own |
| `01`, `03`–`10`, `18` | the rest of the existing screen tests |
