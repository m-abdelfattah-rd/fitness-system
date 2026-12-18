---
mode: agent
description: Add or repair unit tests and Roborazzi screenshots for a change in this repo
---
Read `team/skills/roborazzi/SKILL.md` and `team/skills/setting-up-host-vs-device-tests/SKILL.md` before you start, and `team/skills/compose-ui-testing-patterns/SKILL.md` if the test drives Compose.

Change under test: <describe the change, or name the files>.

Do this:
1. Decide host vs device: pure logic goes in `app/src/test` (JUnit + Robolectric); anything needing a real device stays out of this repo's CI path unless the workflow already runs it.
2. Write or extend the unit test first, run `gradle :app:testDebugUnitTest --no-daemon`, and paste the test counts.
3. If the change is visible, add or update a Roborazzi capture in `ScreenshotTest` and run it so a PNG is produced under `app/build/outputs/roborazzi/`.
4. Report: test file paths, tests added, pass/fail counts, and the screenshot file names. No claim without one of those.

Rules: do not weaken an assertion to make a test pass; do not delete a test to fix a failure; do not add a dependency without saying why in the pull request body.
