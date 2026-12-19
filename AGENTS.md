# Agent rules — fitness-system

Read `.github/copilot-instructions.md` first. It is the single source of truth for this repo: stack, behaviour rules, and how work ships.

Short version:
- Kotlin + Compose, offline-first: no network is required for core features (videos, logging, totals). No Google Play Services, no Firebase, no ML Kit. The `INTERNET` permission **is** declared in the manifest and is reserved for the laptop LLM bridge (not built yet); what may use the network, and how that list stays closed, is decided in #125.
- Room (KSP) for data, DataStore for settings, framework `VideoView` for exercise videos (never Media3), LiteRT-LM for on-device LLM, Glance for widgets, Roborazzi for screenshots.
- Arabic first, RTL correct, Eastern-Arabic digits accepted, no silent defaults.
- Never push to `main`: branch, pull request, CI green on the merge result, then merge.
- Every claim carries evidence: CI run number, test counts, file path, or screenshot.
- Forbidden: money, ads, subscriptions, mandatory accounts, copied GPL/AGPL code.

Full skill documents: `team/skills/<name>/SKILL.md`. Read the matching skill before writing code in its area; `.github/copilot-instructions.md` has the area-to-skill table.
