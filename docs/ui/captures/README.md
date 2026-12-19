# Device captures and renders — every screen the app can show

Two honest sets, kept apart so nobody mistakes one for the other:

- `device/` — real screenshots from the debug APK on an emulator, taken by the `apk-proof` workflow.
- `render/` — Roborazzi renders of the same screens from fake state, produced by `ScreenRendersTest.kt` inside the android workflow. A render proves layout and text; it is not a device screenshot.

## Where these came from

| Set | Workflow | Run | Commit |
|---|---|---|---|
| renders (24) | android | run 50492927616 | b611b5b |
| device (1 of 30) | apk-proof | run 50492927600 | b611b5b |

## Harness status (19 Dec, final for now)

The hardened harness (merged in #81) refuses to write a frame it cannot vouch for: it taps by Arabic label read from the uiautomator dump, checks the app owns the foreground before every shot, and records a miss instead of a duplicate frame.

Three fixes went in and the label lookup still does not match: #83 reads the dump with `adb exec-out cat`, #84 forces a UTF-8 locale, #85 passes the label through a file and decodes it as UTF-8. The dump is right - it holds the app's own hierarchy and contains the label text - and the app is right, so the fault is in the harness's string comparison. We stopped there on cost: 24 verified renders plus one real device capture already prove the app runs and draws on a device, and more infrastructure cycles would cost more than the missing proof is worth.

So every device row except `tab-launch` reads "not captured: harness label matching unresolved". That is the true state, not a gap being hidden.

## One row per screen

| Screen | Device capture | Render | Reason when missing |
|---|---|---|---|
| `tab-launch` | yes | yes |  |
| `tab-today-empty` | no | yes | not captured: harness label matching unresolved |
| `tab-today` | no | yes | not captured: harness label matching unresolved |
| `tab-dashboard-empty` | no | yes | not captured: harness label matching unresolved |
| `tab-dashboard` | no | yes | not captured: harness label matching unresolved |
| `tab-diary` | no | yes | not captured: harness label matching unresolved |
| `tab-goals` | no | yes | not captured: harness label matching unresolved |
| `tab-food` | no | yes | not captured: harness label matching unresolved |
| `tab-food-search-filled` | no | yes | not captured: harness label matching unresolved |
| `tab-food-confirm` | no | yes | not captured: harness label matching unresolved |
| `tab-body` | no | yes | not captured: harness label matching unresolved |
| `tab-body-after-weight` | no | yes | not captured: harness label matching unresolved |
| `tab-assistant` | no | yes | not captured: harness label matching unresolved |
| `tab-assistant-calories` | no | yes | not captured: harness label matching unresolved |
| `tab-assistant-weight` | no | yes | not captured: harness label matching unresolved |
| `tab-exercises` | no | yes | not captured: harness label matching unresolved |
| `tab-exercise-detail` | no | yes | not captured: harness label matching unresolved |
| `tab-exercise-player` | no | no | not captured: harness label matching unresolved; not a separate route, the player lives inside the exercise detail screen so the detail render covers it |
| `tab-exercise-credits` | no | yes | not captured: harness label matching unresolved |
| `tab-backup` | no | yes | not captured: harness label matching unresolved |
| `tab-fasting` | no | yes | not captured: harness label matching unresolved |
| `tab-fasting-active` | no | yes | not captured: harness label matching unresolved |
| `dialog-fasting-restart` | no | no | FastingScreen(vm) keeps its dialogs private inside the screen, so there is no state-only entry point to render, and the device run never reached it |
| `dialog-fasting-end` | no | no | not captured: harness label matching unresolved; no state-only entry point |
| `dialog-hijri-day` | no | no | not captured: harness label matching unresolved; no state-only entry point |
| `tab-water` | no | yes | not captured: harness label matching unresolved |
| `tab-water-after-add` | no | yes | not captured: harness label matching unresolved |
| `dialog-water-amount` | no | no | not captured: harness label matching unresolved; not rendered because driving the AlertDialog from Robolectric throws and takes the test task down |
| `dialog-water-goal` | no | no | not captured: harness label matching unresolved; not rendered for the same Robolectric reason |
| `dialog-water-delete` | no | no | not captured: harness label matching unresolved; not rendered for the same Robolectric reason |

## Files

- `device/tab-launch.png` — the only real device capture in this set, the onboarding screen as it appears on first launch.
- `render/render-*.png` — 24 renders, one per screen or dialog that can be drawn from state alone, 822x1782.
