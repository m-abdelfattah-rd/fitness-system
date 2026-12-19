# Device captures and renders — every screen the app can show

Two honest sets, kept apart so nobody mistakes one for the other:

- `device/` — real screenshots from the debug APK on an emulator, taken by the `apk-proof` workflow.
- `render/` — Roborazzi renders of the same screens from fake state, produced by `ScreenRendersTest.kt` inside the android workflow. A render proves layout and text; it is not a device screenshot.

## Where these came from

| Set | Workflow | Run | Commit |
|---|---|---|---|
| renders (24) | android | run 50492927616 | b611b5b |
| device (1 of 30) | apk-proof | run 50492927600 | b611b5b |

## The device set is one screen, and why

The hardened harness (merged in #81) refuses to write a frame it cannot vouch for: it taps by Arabic label read from the uiautomator dump, checks the app owns the foreground before every shot, and records a miss instead of a duplicate frame. On this run the very first label, `يلا نبدأ` on onboarding, was not found even though the dump contains it, so the harness stayed on onboarding and recorded 47 misses rather than 29 fake screenshots. That is the correct behaviour for a harness, but it means only `tab-launch` is a real device capture in this set. The lookup bug is in the harness, not in the app.

## One row per screen

| Screen | Device capture | Render | Reason when missing |
|---|---|---|---|
| `tab-launch` | yes | yes |  |
| `tab-today-empty` | no | yes | device: the harness never left onboarding |
| `tab-today` | no | yes | device: the harness never left onboarding |
| `tab-dashboard-empty` | no | yes | device: the harness never left onboarding |
| `tab-dashboard` | no | yes | device: the harness never left onboarding |
| `tab-diary` | no | yes | device: the harness never left onboarding |
| `tab-goals` | no | yes | device: the harness never left onboarding |
| `tab-food` | no | yes | device: the harness never left onboarding |
| `tab-food-search-filled` | no | yes | device: the harness never left onboarding |
| `tab-food-confirm` | no | yes | device: the harness never left onboarding |
| `tab-body` | no | yes | device: the harness never left onboarding |
| `tab-body-after-weight` | no | yes | device: the harness never left onboarding |
| `tab-assistant` | no | yes | device: the harness never left onboarding |
| `tab-assistant-calories` | no | yes | device: the harness never left onboarding |
| `tab-assistant-weight` | no | yes | device: the harness never left onboarding |
| `tab-exercises` | no | yes | device: the harness never left onboarding |
| `tab-exercise-detail` | no | yes | device: the harness never left onboarding |
| `tab-exercise-player` | no | no | not a separate route: the player lives inside the exercise detail screen, so the detail render covers it, and the device run never reached it |
| `tab-exercise-credits` | no | yes | device: the harness never left onboarding |
| `tab-backup` | no | yes | device: the harness never left onboarding |
| `tab-fasting` | no | yes | device: the harness never left onboarding |
| `tab-fasting-active` | no | yes | device: the harness never left onboarding |
| `dialog-fasting-restart` | no | no | FastingScreen(vm) keeps its dialogs private inside the screen, so there is no state-only entry point to render, and the device run never reached it |
| `dialog-fasting-end` | no | no | same as dialog-fasting-restart |
| `dialog-hijri-day` | no | no | same as dialog-fasting-restart |
| `tab-water` | no | yes | device: the harness never left onboarding |
| `tab-water-after-add` | no | yes | device: the harness never left onboarding |
| `dialog-water-amount` | no | no | driving the AlertDialog from a Robolectric test throws an AssertionError on the click and takes the whole test task down, so it is not rendered; the device run never reached it |
| `dialog-water-goal` | no | no | same as dialog-water-amount |
| `dialog-water-delete` | no | no | same as dialog-water-amount |

## Files

- `device/tab-launch.png` — the only real device capture in this set, the onboarding screen as it appears on first launch.
- `render/render-*.png` — 24 renders, one per screen or dialog that can be drawn from state alone, 822x1782.
