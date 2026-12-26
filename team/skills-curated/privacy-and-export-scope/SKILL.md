---
name: privacy-and-export-scope
description: Use when adding a permission, an export, a log line, a screenshot or any outbound call, and before sharing a build or a capture. Keeps health data on the phone, keeps secrets out of CI, and makes every export's scope explicit.
---

# Privacy and export scope

## When to use
- Adding a permission, a service, or a network caller.
- Changing CSV/JSON export, the backup file, or the share sheet.
- Adding logging that could contain personal data.
- Sharing a screenshot, an artifact, or a build outside the phone.

**Not for**: licensing of code and assets (licensing-and-attribution), or the network gate mechanics (offline-and-no-gms-constraints).

## The rule
The data is one person's health record. It stays on the device unless the user exports it, and every export states what it contains. No secrets, no real health data, and no personal identifiers in the repo, in CI logs, or in test fixtures and screenshots.

## Steps
1. Inventory what leaves the device:
       grep -rn "FileProvider\|ACTION_SEND\|createChooser\|startActivity(.*Intent" app/src/main --include=*.kt | head -20
       grep -rn "Log\.\|println(" app/src/main --include=*.kt | head -30
   Each hit is either an export, a log, or nothing: classify it.
2. For every export (CSV in `data/CsvExport.kt`, JSON backup in `data/Backup.kt`, share sheet): state the scope in the UI text and in the file itself. A backup that carries 37 tables is not "your meals": say "كل بياناتك" and list the groups.
3. Logs: no values from the health tables, no file paths with the user's name, no full backup content. Log identifiers, counts and outcomes. A `Log.d` of a meal entry is a leak into logcat and into any bug report.
4. Permissions: each one is requested at the moment of use, with a reason the user can read, and none is requested at startup. The manifest currently declares Bluetooth scan/connect, legacy Bluetooth, legacy fine location, notifications, boot-completed and a connected-device foreground service: every one needs a feature that uses it, and the feature must degrade gracefully if the permission is denied.
5. Screenshots and captures: check for personal data before filing one in `docs/ui/captures/`. A render uses fake state (safe); a phone capture uses the user's real meals (not safe unless it is his own device and he is fine with it, and even then prefer a fresh install).
6. CI: no secrets in the repo, no keystore, no real data in fixtures. The release workflow injects the keystore from secrets and removes it in an `if: always()` step; keep that pattern.
7. The outbound exception: Open Food Facts search sends a query string and nothing else. Confirm the transport sends no identifiers, no device id, and sets a user agent. The laptop LLM bridge is not built; when it is, it must be the second named caller and go through the same gate.

## Failure modes this prevents
- A backup shared over WhatsApp that turns out to contain everything.
- A crash report or logcat line with a meal, a weight and a name.
- A permission requested at startup with no explanation, denied forever.
- A screenshot of the real dashboard in the repo.

## Evidence required before done
- The list of data flows off the device, with the file that performs each.
- The export scope text, quoted.
- The log lines changed or removed, listed.
- The permission list with the feature that justifies each.

## Relation to the existing library
- Extends .github/skills/other/android-privacy-compliance and .github/skills/other/android-security-best-practices: they cover privacy and security practice in general; **this skill wins** on this app's data flows and export wording. Use theirs for permission and storage APIs.
- Extends .github/skills/other/android-media-files-sharing for FileProvider and share-sheet mechanics.
