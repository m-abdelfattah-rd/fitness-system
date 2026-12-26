---
name: evidence-bundle-and-handoff
description: Use when handing work to another person or agent, reporting a slice as complete, or asking someone to continue where you stopped. Produces one bundle of run ids, file paths, captures and open questions that the next person can act on without re-deriving anything.
---

# Evidence bundle and handoff

## When to use
- Ending a work session with work in flight.
- Reporting a slice as done.
- Asking another agent or person to continue.
- Reviewing a report that says "done" without artefacts.

**Not for**: the final gate before release (definition-of-done), or CI gate design (ci-gate-fail-closed).

## The rule
A handoff contains what the next person cannot re-derive cheaply: the claim, the evidence for it, the exact commands, the paths, what is not done, and the decisions already made with their reasons. A summary of your thinking is not a handoff.

## Steps
1. State the claim in one line, then the evidence that decides it:
       Claim: the backup now restores v3 and v4 files.
       Evidence: run 12345678 job test, BackupMatrixTest (5 tests, 0 failures); fixtures app/src/test/resources/backups/backup-v3.json, backup-v4.json.
2. Include the commands a successor runs first, in order, with expected output:
       ./gradlew :app:prepareRobolectricSdk --no-daemon
       ./gradlew :app:testDebugUnitTest --offline --rerun-tasks
       # expect tests=NNN failures=0
3. List the paths that matter: files changed, files that must not be touched (ownership), fixtures added.
4. List what is not done, with the next action and the blocker: "burned line on Diary not wired; needs #98's budget hook; blocked on the net-remaining decision".
5. Record the decisions made, with the reason, so they are not re-litigated: "kept both workout table pairs; gym_sessions is written by the gym screen, exercise_entries by the log screen".
6. Attach the visuals: renders or captures with their file names and what they show. A path is not an attachment.
7. Mark the evidence class honestly: verified on device, verified in CI, verified locally, or unverified. Never upgrade a local run to "works".
8. Keep it in the repo when it is durable (`team/reports/<name>-<date>.md`) and in the message when it is transient. A handoff that exists only in chat dies with the chat.

## Failure modes this prevents
- The next agent re-running everything to learn what you already knew.
- A "done" claim with no run id, which the reviewer has to trust.
- A decision re-made differently by the next person, because the reason was not written.
- A capture referenced by a path that the recipient cannot open.

## Evidence required before done
- One claim per line, each with its run id or artefact.
- The command list, in order.
- The open items with blockers.
- The decisions with reasons.
- The attachment list.

## Relation to the existing library
- Extends team/skills/agent-evidence-bundle and team/skills/mobile-feature-verification-loop: they define what evidence is required before claiming done; **this skill wins** on the shape of the handoff itself and the verified-versus-unverified label. Use theirs for the verification loop content.
- Extends docs/swarm/skills/handoff.SKILL.md for the swarm-era handoff format, which this skill keeps compatible.
