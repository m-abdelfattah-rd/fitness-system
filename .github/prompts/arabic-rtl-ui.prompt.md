---
mode: agent
description: Build or fix an Arabic RTL Compose screen in this app
---
Read `team/skills/arabic-rtl-mobile/SKILL.md` and `team/skills/arabic-rtl-best-practices/SKILL.md` before you start; add `team/skills/rtl-localization/SKILL.md` and `team/skills/android-compose-accessibility/SKILL.md` when the screen is part of the design system or carries interactive controls.

Screen: <name and purpose>.

Do this:
1. Use `start`/`end` instead of `left`/`right`; use `LocalLayoutDirection`-aware alignment; mirror icons that carry direction (arrows, progress) and never mirror numbers or logos.
2. Every numeric field accepts Eastern-Arabic digits and normalises them; label, unit and error text sit in the layout without clipping at large font scale.
3. Add semantics where a screen reader needs it, and keep touch targets at least 48dp.
4. Add a Roborazzi screenshot of the finished screen and check the PNG yourself before you report.
5. Report: screen file, screenshot file, what you checked visually, and any place RTL still looks wrong.

Rules: no silent default values in the UI (no pre-filled weight or portion the user did not enter); strings that a person reads are Arabic and live where the rest of the app's strings live.
