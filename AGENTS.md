# Agent rules — fitness-system

Read `.github/copilot-instructions.md` first. It is the single source of truth for this repo: stack, behaviour rules, and how work ships.

Short version:
- Kotlin + Compose, offline-first: no network is required for core features (videos, logging, totals). No Google Play Services and no Firebase. ML Kit is allowed only as Mohammad approved on 2026-12-21: the bundled-model `com.google.mlkit:text-recognition` artifact for weight-report OCR, because the bundled model runs on the Huawei phone without Google Play Services; do not use the Play Services-delivered ML Kit variant or add other ML Kit features without a new owner decision. The `INTERNET` permission **is** declared in the manifest and is reserved for the laptop LLM bridge (not built yet); what may use the network, and how that list stays closed, is decided in #125.
- Room (KSP) for data, DataStore for settings, framework `VideoView` for exercise videos (never Media3), LiteRT-LM for on-device LLM, Glance for widgets, Roborazzi for screenshots.
- Arabic first, RTL correct, Eastern-Arabic digits accepted, no silent defaults.
- Network: `INTERNET` is declared for two callers only, the Open Food Facts search and the laptop LLM bridge (not built yet). Every outbound call goes through `data/HttpUrlTransport.kt` after `domain/NetworkGate.kt` allows it, and `NetworkPolicyTest` fails the build if any other file opens a connection. Adding a caller means changing that test on purpose and naming the caller here. Decision: #125.
- Never push to `main`: branch, pull request, CI green on the merge result, then merge.
- Every claim carries evidence: CI run number, test counts, file path, or screenshot.
- Forbidden: money, ads, subscriptions, mandatory accounts, copied GPL/AGPL code.

Full skill documents: `team/skills/<name>/SKILL.md`. Read the matching skill before writing code in its area; `.github/copilot-instructions.md` has the area-to-skill table.

## New skill registry

Use the matching skill before starting work in its area:
- `mobile-feature-verification-loop` (`team/skills/mobile-feature-verification-loop/SKILL.md`): before claiming a user-visible change works or is done, follow the test, build, device-proof, and review loop.
- `silent-input-contract` (`team/skills/silent-input-contract/SKILL.md`): for numeric, date, or free-text fields; require explicit parse failures, Arabic-digit handling, and ranges sized for stored data.
- `room-schema-change-gate` (`team/skills/room-schema-change-gate/SKILL.md`): before changing a Room entity, DAO, index, trigger, or column; verify the migration path, exported schema, and tests.
- `compose-state-integrity` (`team/skills/compose-state-integrity/SKILL.md`): when writing or reviewing ViewModel state, Compose state holders, or effects; derive values and fire one-shot effects from the event.
- `agent-evidence-bundle` (`team/skills/agent-evidence-bundle/SKILL.md`): before claiming done, fixed, passing, or blocked, or investigating repeated failures; include relevant run, test, and build evidence.
