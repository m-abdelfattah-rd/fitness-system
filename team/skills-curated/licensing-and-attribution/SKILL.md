---
name: licensing-and-attribution
description: Use before adding a dependency, copying code, bundling a font, a video or a dataset, or publishing a build. Checks what the licence allows, records the attribution the licence requires, and keeps GPL and AGPL source out of the app.
---

# Licensing and attribution

## When to use
- Adding a library, a snippet, a font, a video, an icon or a dataset.
- Porting code from another project (this app ports ideas from SparkyFitness).
- Before publishing a release or sharing the APK.
- When a file's provenance is unclear.

**Not for**: dependency version policy (dependency-and-sdk-policy), or privacy (privacy-and-export-scope).

## The rule (`.github/copilot-instructions.md`, which outranks every skill)
Forbidden: paid services, ads, subscriptions, mandatory accounts, and copied GPL or AGPL code (ideas and design only). Every bundled asset carries its licence and attribution where the user can find it.

## The state this skill exists to fix
The app bundles:
- 28 exercise videos under `app/src/main/res/raw/exercise_*.mp4`, with credits tracked in the repo (PR #7 added them with credits; `ExerciseCatalog.kt` and the credits screen reference the sources).
- Noto Sans Arabic as the app font (#103), whose licence must ship with the app.
- The Egyptian food catalog as JSON, with per-row `source`, `sourceNote` and `sourceLabel`, seeded from FAO and Open Food Facts data.
- Ideas and structure ported from SparkyFitness, which is source-available for non-commercial use: the README says so, and that sentence is load-bearing, not decorative.
`docs/ui/captures/README.md` and #113 mention a font licence document that was part of the MFP stream.

## Steps
1. List what is bundled and where its licence lives:
       ls app/src/main/res/raw | head
       grep -rn "license\|Licence\|ترخيص\|attribution\|credit" app/src/main/java/com/mohammad/sport --include=*.kt | head -20
       ls app/src/main/assets
2. For each item, record four facts in `docs/ATTRIBUTION.md`: what it is, where it came from (URL), its licence, and where the attribution is shown to the user. If any of the four is unknown, the item is not ready to ship.
3. Fonts: ship the OFL text with the app (an `assets/` licence file and a line in the about/credits screen). A font without its licence file is a distribution defect.
4. Videos: each clip needs its source page, its licence (most free stock libraries require attribution or forbid redistribution), and a visible credits entry. A bundled video that cannot be redistributed must be removed, not credited.
5. Data: the catalog rows carry `source` and `sourceNote`; keep them, and keep the FAO licence line correct (the project already fixed a wrong FAO line once, F-02).
6. Code: GPL and AGPL source may not be copied in. Ported ideas are fine; copied functions are not. When in doubt, rewrite from the behaviour, not from the file.
7. SparkyFitness: the app is personal and non-commercial, which the README states. If that ever changes (a store listing, a paid feature), the ported parts need a new decision before publishing.
8. Re-check the list before every release, and put the attribution file in the release notes link set.

## Failure modes this prevents
- Shipping a font without its licence.
- A bundled video that the licence does not allow to be redistributed.
- A GPL snippet pasted into a file, which would force the whole app's licence.
- A "personal use" claim that stops being true the moment the app is distributed.

## Evidence required before done
- The `docs/ATTRIBUTION.md` table with four facts per item.
- The licence files committed (font, dataset).
- The screen where the user sees the credits, with a render or capture.
- A statement about the SparkyFitness relationship and what was ported (ideas or code).

## Relation to the existing library
- Extends .github/skills/other/android-privacy-compliance only where distribution obligations overlap; **this skill wins** on licences and attribution for this app.
- Extends .github/skills/build-release/android-release-readiness for the pre-release checklist, and .github/skills/process/documentation-and-adrs for where the attribution file lives.
