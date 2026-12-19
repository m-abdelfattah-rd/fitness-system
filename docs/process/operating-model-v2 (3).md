# fitness-system — Operating Model v2

**Status:** proposed · **Date:** 19 December 2026 · **Author:** the instinct seat
**Supersedes:** `docs/swarm/SWARM.md` §1–§4, `docs/swarm/owners.tsv`, `docs/swarm/scope-guard.sh`, `.github/workflows/swarm-scope.yml`.
**Relation to other files:** this file wins on how work is divided, reviewed and merged. `AGENTS.md` and `.github/copilot-instructions.md` still own stack, language and product rules. `docs/process/agent-prompt-v2.md` is the single prompt every seat runs.

---

## الملخص العربي

- **الوحدة:** شريحة رأسية واحدة = issue واحد + PR واحد، مش أكتر من 400 سطر و15 ملف، بنتيجة يمكن اختبارها أو رؤيتها.
- **مفيش ملكية ملفات.** الشغل بيتحجز على الـissue: تعليق `CLAIM` فيه هوية الوكيل والتوقيت والمسارات اللي هيلمسها. أول واحد يحجز يكسب؛ اللي يلاقي البند محجوز ياخد اللي بعده. الحجز بيخلص بعد 4 ساعات لو مفيش دفع.
- **سلسلة الأدلة:** spec ← plan ← اختبار فاشل ← كود ← تحقق ← توثيق. كل واحدة ليها ملف ومكان محدد في الريبو (القسم 2)، ومفيش كود قبل الاختبار الفاشل.
- **القواعد مش في الـprompt:** الـCI هو الحارس — حجم الشريحة، المسارات المعلنة، عدد الاختبارات، أخضر على نتيجة الدمج، واستقلال المراجعة. أي قاعدة مش في الـCI مش موجودة.
- **المراجعة مستقلة:** مراجع تاني غير الكاتب، بسياق جديد، بيقرأ الـspec والفرق والأدلة بس، بـ8 بنود، وجولتين كتير.
- **أرقام صريحة:** بوابة لكل مرحلة من G0 لـG7، وSLOs أسبوعية: أحمر CI أقل من 10%، تحقق merge-result لكل عملية دمج، مفيش أكتر من 5 PRs مفتوحة، ومفيش أكتر من 5 فروع مفتوحة، والدمج في 48 ساعة أو أقل.
- **الترحيل 8 خطوات:** owners.tsv يتشال، 46 فرع يتسجلوا ويتجمّدوا، #33 و#61 يتفككوا لشرائح، والـ11 PR المفتوحين قرار لكل واحد (القسم 10).
- **الأدوات:** rg وfd وast-grep وtokei وhyperfine بتتثبت مرة واحدة في ~/toolchain/bin (خطوة 0 في الـprompt)، وأي رقم أداء لازمه تشغيل hyperfine.
- **الـprompt الواحد شغال** لأن الانقسام جاي من الطابور والحجز والـCI، مش من سكربت لكل مقعد. الوكيل مش محتاج يعرف "دوره في الملفات"، محتاج يعرف يقرأ حالة الريبو.

---

## 0. What the old model got wrong, from the repo

| # | Old rule | What it did | Evidence |
|---|---|---|---|
| 1 | One owner per file path (`owners.tsv`, longest prefix wins) | The guard failed correct work on a missing map line, then the map was rewritten twice in one day to unblock it | #77, #92, #96 failed only on a missing owners line; #104 added six lines and unblocked #77 and #89; map rewritten in #79 and `dd2efbf` (F-27, F-30) |
| 2 | The guard was the only collision control | It did not stop the collision it existed for: #77 merged carrying 17 files from another lane, repaired by two reverts | `7ed5f97`, `c909ca3`, merge `ed5e461` (F-16, F-26) |
| 3 | Cross-lane work becomes a handoff issue | Ten handoffs were filed and none was picked up | #87, #89, #94–#101 open at the stop (F-24) |
| 4 | One seat held the Allow gate and every merge | Work queued behind one seat; the gate itself blocked CI and forced manual runs | 46 `workflow_dispatch` runs on 18 Dec against 4 on 17 and 4 on 19 (O2) |
| 5 | No written order, no live log | The same problem was solved five times; the record stops 41 h before the stop | five calorie-engine PRs in 2 h 23 m (#65, #69, #71, #72, #74); `team/log.md` last line 18 Dec 01:56; no `ORD-###` anywhere (O5, O6, F-29) |
| 6 | Big-bang integration branches allowed | 20,163 added lines stranded in five pre-guard PRs; #33 and #61 never landed | §4.3 item 11; #33 = 49 files / 5,837 lines, #61 = 6 / 604 |
| 7 | No merge-result gate | Three verification branches created and abandoned; merges went in on head CI | `verify/merge-result-pr18/19/20` (O3) |
| 8 | Workflow experiments outside the queue | A whole day went into `ui-apply`: 15 runs, 7 failures, six rewrites, never on `main` | O1 |
| 9 | Throughput as the goal | 99 PRs in 48 h, 23 never merged, CI red 30% of the time | 76 / 11 / 12 ledger; 163 of 543 runs failed (F-25) |
| 10 | Process kept in prompts and in a doc nothing enforced | The rule set contradicted itself and drifted from the repo | `SWARM.md` still calls the repo private and still lists the first role split (F-27, F-28) |

Source: `team/reports/instinct-2026-12-19-project-investigation.md` and `team/reports/instinct-audit-of-investigation-2026-12-19.md`. Neither report is edited by this document.

---

## 1. The unit of work: the slice

1.1 **A slice is one outcome a person or a test can check**, delivered by one PR and closed by one issue. Not a layer, not a file, not a seat's turn.
1.2 **Size:** ≤400 changed lines and ≤15 files. Median target ≤200 lines. A slice must be reviewable in 30 minutes; if it cannot be verified in 30 minutes it is two slices. Split along **review boundaries**, not code boundaries: each part ends in a state that can be checked and rolled back on its own [S5].
1.3 **A slice has one claimant at a time**, never a directory. The claimant may change between slices, and two slices by the same agent may touch the same file on different days.
1.4 **Not a slice:** a refactor with no observable outcome, a workflow rewrite, a "wire everything" branch, a docs sweep. Each must ride inside a slice that needs it, or justify itself with a metric.
1.5 **Priority:** P0 = `main` is broken or a user-visible defect; P1 = finish a started feature; P2 = new capability; P3 = polish. Ties go to the oldest issue.
1.6 **Declared surfaces:** at claim time the agent declares the paths it expects to touch. The declaration is a forecast for this change, not a permanent right. CI enforces it per PR (§4).
1.7 **Contracts.** Room schema, domain models, navigation routes, theme tokens and string keys are shared surfaces. A change to one is its own slice labelled `contract`, merged first, and every open PR rebases. This is the only ownership-like rule left, and it is about sequencing, not about people.

---

## 2. The artefact chain

Every stage commits an artefact the next stage reads; the chain is the audit trail [S2].

| # | Artefact | Where | Who writes it | Must contain |
|---|---|---|---|---|
| 1 | Issue | GitHub issue, label `slice` | the queue owner, or the claimant if thin | outcome sentence, ≥3 testable acceptance criteria, priority, surfaces, estimate |
| 2 | Spec | `docs/work/<issue>/spec.md` | claimant, before code | Problem · Outcome · Non-goals · Acceptance criteria (one line per testable claim) · Evidence · Rollback |
| 3 | Plan | `docs/work/<issue>/plan.md` | claimant, before code | files to change (≤15), order of work, the test that proves each criterion, risks |
| 4 | Failing test | the test file named in the plan, committed red | claimant | one test per acceptance criterion, failing for the stated reason |
| 5 | Implementation | `app/src/**` | claimant | smallest change that turns the tests green, inside the declared surfaces |
| 6 | Verification | PR body evidence block + CI | claimant writes, CI proves | red output, green run id + SHA, test counts, APK bytes or screenshot for UI |
| 7 | Review | one structured PR comment | independent reviewer (§5) | 8 checklist items, each PASS/FAIL with evidence, verdict |
| 8 | Documentation | `spec.md` "Shipped" section; an ADR in `docs/decisions/` if a choice was made | claimant, after merge | what shipped, what did not, the decision and its alternatives |

Rules: no code before artefact 4. If implementation departs from the plan, the plan is updated in the same PR [S2]. A spec that cannot state its rollback is not a spec [S5]. Kiro's three-file shape (requirements / design / tasks) is the model; we keep it to two files because our slices are one PR [S7].

---

## 3. Division of work without file ownership

**3.1 The queue is the plan.** Only open issues labelled `slice` are work. There is no other assignment mechanism.

**3.2 The claim.** Before touching anything, the agent posts this comment on the issue and assigns itself:

```
CLAIM <agent-id> #<issue> <UTC ISO-8601> surfaces: <path>, <path>
```

- The **GitHub server timestamp** of the comment decides ties, not the agent's own clock. First claim wins.
- An issue that is assigned, or that already has a `CLAIM` comment, is taken. **The agent moves to the next item. No waiting, no negotiating, no "I was here first".**
- The claim is a **lease of 4 hours**. No push by then and any agent may post `CLAIM-TAKEOVER <agent-id> <timestamp>` and proceed; the previous claimant stops and reports.
- Abandoning is explicit: `RELEASE <agent-id> <reason>`. Silence is not release, but it is not a hold either.

**3.3 Flight-time exclusivity.** `claim-check` (CI) compares the PR's changed files against its own declared surfaces and against the surfaces of every other open PR. Two PRs in flight may not touch the same file. If they genuinely must, one of them becomes a `contract` slice (§1.7) and lands first.

**3.4 Isolation.** Each agent works on its own branch in its own checkout; nobody shares a working copy [S2][S8]. Isolation prevents overwritten edits, and it is why the claim only has to cover *starting* work, not editing files.

**3.5 Merge is serialised by GitHub, not by a person.** Any agent may merge a PR it did not author once G4–G6 pass (§6). No seat holds an Allow gate or a merge monopoly; the merge queue serialises the actual merge.

**3.6 Duties are issues too.** Merge train, queue hygiene, weekly garbage collection and review rotation are recurring issues with the same claim protocol. `docs/process/roster.md` records which seat holds which duty this week. A seat with no duty builds.

**3.7 The objection: one identical prompt, five agents — how does the work stay divided?**
It stays divided because the division lives in repo state that every agent reads before it acts, not in five different prompts:

1. **The queue** decides what exists (issues, priority, acceptance criteria).
2. **The claim** decides who is doing what right now, and it is exclusive by server timestamp.
3. **The surfaces** decide which two changes may not be in flight together.
4. **The size cap** keeps merges small, so the integration conflict that file ownership was invented to prevent does not accumulate.
5. **The roster** decides who is on duty, so five identical agents do not all try to run the merge train.
6. **The gates** decide when a thing is done, so no agent has to trust another agent's word.

An agent that finds its first choice claimed moves to the next item; that is a one-line rule, not a negotiation. The failure the old model produced was not "two agents wanted the same file", it was "no agent could tell what was already being done". The claim and the queue are that record.

---

## 4. Where the constraints live

Prompts are suggestions; CI is a gate. If an agent can break a rule and still pass the pipeline, the rule does not exist [S1][S8].

| Rule | Old home | New home | What fails |
|---|---|---|---|
| seat ↔ branch prefix | `scope-guard.sh` | deleted | — |
| file lane ownership | `owners.tsv` | deleted; per-claim surfaces | `claim-check`: a file outside the declared surfaces |
| two PRs on one file | nothing | `claim-check` | red until one lands or becomes a contract |
| slice size | prose in `SWARM.md` | `slice-gate` | >400 lines or >15 files |
| test integrity | prose | `test-count` + review item 4 | test count decreases, or a test file loses assertions |
| PR ↔ issue link | prose | `claim-check` | no `Closes #n` or no `CLAIM` comment |
| green on the merge result | nothing | `merge-result` on the merge queue | merge blocked until the merge commit is green |
| review independence | rotation prose | `review-gate` | reviewer id = author id, or no structured verdict |
| secrets, licences, forbidden SDKs | prose | existing scans + licence allowlist | red |
| build and tests | `android.yml` | unchanged | red |

`swarm-scope.yml`, `scope-guard.sh` and `port-guard.sh` are removed with the model. `PORT-MAP.tsv` stays as documentation of where each screen came from; it stops being a gate.

---

## 5. Review protocol

**5.1 Who reviews.** The next seat in the ring after the author (R1→R2→R3→R4→R5→R1) that has not declared a block. The reviewer writes `REVIEWER: <agent-id>` on the PR when they start, so a second reviewer does not duplicate the work.

**5.2 What makes a review independent** (all four, checked by `review-gate`):
1. Different agent id from the author and from every commit author on the branch.
2. No commits by the reviewer on that branch.
3. A fresh context: the reviewer reads the issue, the spec, the plan, the diff and the evidence block — not the author's session, notes or reasoning [S3][S8].
4. The verdict is written before the merge, and the merger is never the author.

**5.3 The checklist — 8 items, each PASS or FAIL with the evidence that decides it:**
1. Every acceptance criterion maps to a test or an evidence line (item-by-item table in the review).
2. The named test fails without the change; the red evidence is present and plausible.
3. The diff stays inside the declared surfaces, ≤400 lines, ≤15 files.
4. No test deleted, skipped, weakened, or assertion loosened.
5. No new silent default, no invented number, no hardcoded user-facing string outside resources.
6. Every claim in the PR body carries evidence: run id + SHA, test counts, APK bytes, screenshot for UI.
7. No secret, no new dependency without a licence check, no GPL/AGPL, no Play Services.
8. The spec's "Shipped" section and an ADR exist if behaviour or a rule changed.

**5.4 Limits.** At most 5 nits, summarised as a count; style is not a blocker because the linter owns it [S8]. At most two review rounds. A third round means the slice is too big or the spec was wrong: split it or close it.

**5.5 Verdict format.**
```
REVIEW <agent-id> <APPROVE|REQUEST CHANGES> blockers=<n> nits=<n>
1..8: PASS/FAIL — evidence
```

**5.6 What the reviewer does not do:** rewrite the code (comments only, or a fix commit explicitly attributed to the reviewer, which then needs a third seat to approve), approve their own work, or merge before the merge result is green.

---

## 6. Gates and metrics

**6.1 Stage gates.** Each is binary; a FAIL stops the slice at that stage.

| Gate | Stage | Passes only when |
|---|---|---|
| G0 | Claim | issue has an outcome, ≥3 testable criteria, priority, surfaces, estimate ≤400 lines; unassigned and unclaimed; no open PR on the same surface |
| G1 | Spec | `spec.md` exists with all six headings; every criterion is testable |
| G2 | Plan | `plan.md` lists files (≤15), order, one test per criterion, risks |
| G3 | Red | one committed failing test per criterion; red output in the PR body; test count not decreased |
| G4 | Green | `android` green on the PR head; `slice-gate` and `claim-check` green; ≤400 lines, ≤15 files |
| G5 | Merge result | `merge-result` green on the commit that lands |
| G6 | Review | one independent APPROVE, 8/8 items PASS, 0 blockers, ≤2 rounds |
| G7 | Landed | `main` green within 30 minutes; "Shipped" section written; ADR if a choice was made |

**G4 detail — `android` is the only gate that runs the tests.** `apk-proof` assembles the debug APK and boots an emulator; it never runs `:app:testDebugUnitTest`. So `apk-proof` green **never** authorises a merge on its own, and "green on apk-proof" is not evidence that the tests pass — the only test evidence is the `android` job's run id with its test count and failure count. Two PRs on 19 December (#120, #123) showed `apk-proof` successful beside `android / build` failing, which is exactly the reading error this line exists to prevent. The evidence block's shape, and the slice that fixes the template, are in #128.

**6.2 Weekly SLOs.** Baseline measured from the repo on 19 December 2026 at `836240f`.

| Metric | Baseline | Target |
|---|---|---|
| CI red share of runs | 30% (163/543) | ≤10% |
| Merges verified on the merge result | 0 of 76 (3 verify branches abandoned) | 100% |
| Open PRs at any moment | 12 | ≤5 (one per agent) |
| Unmerged branches at week end | 46 | ≤5 |
| PRs opened that never merge | 23% (23/99) | ≤10% |
| Median slice size | 1–81 files, no median on record | ≤200 lines, p90 ≤400 |
| Claim → merge | not tracked | ≤48 h |
| Review first response | "5 minutes" target, never met | ≤30 min |
| Issues unclaimed for 72 h | 10 handoffs, never picked up | 0 |
| Reverts | 2 of 99 | ≤2% |

**6.3 What we stop measuring:** PRs per day. 99 PRs in 48 hours with 30% red CI is throughput theater, not delivery.

---

## 7. Branch and merge policy

7.1 Branch name `slice/<issue>-<slug>`; one branch per issue; deleted automatically on merge. Seat prefixes (`m1/`, `m2/`, `m3/`, `sw/`) disappear.
7.2 No stacks between agents. A stack inside one agent's own work is allowed only with `base:` in the PR body, and the base must merge first.
7.3 Merge: squash, title `slice(<issue>): <outcome>`, through the merge queue, rebase before merge. Never force-push `main`.
7.4 **The 46 unmerged branches** are registered in `docs/process/branch-register.md` with tip SHA, purpose and disposition (port / decline / archive). They are frozen: no pushes. **Nothing is deleted without the user's explicit yes** — deletion is his call, and the register is the record that makes the decision cheap.
7.5 **#33 and #61 are not merged as they stand.** Each is diffed against `main`, its content becomes a capability manifest, every capability becomes an issue with acceptance criteria, and the branch is deleted after the last capability is ported or declined. #33 (49 files, 5,837 lines) is the older, larger slice; #61 (6 files, 604 lines) is the current-base integration branch and goes first.

---

## 8. Failure handling

**8.1 Being stuck is a result, not a failure.** `no-op` and `escalate` are legitimate terminal states; an agent that may not stop will report plausible work instead of reporting that it is stuck [S5].

**8.2 The BLOCKED report**, posted on the issue:
```
BLOCKED <agent-id> #<issue>
tried: <commands and what they returned>
output: <the exact error, trimmed>
category: spec-gap | environment | permission | conflict | upstream-defect | decision
question: <one question, with the options you already know>
```

**8.3 Timeboxes.** 20 minutes without progress, or the same failure twice, means stop and report [S4]. The lease (4 h) covers the case where the agent disappears entirely.

**8.4 The ladder.** Peer in the issue thread → the integrator seat → the user. Each step only if the previous one cannot answer, and each step carries what the previous one found.

**8.5 What the user is asked.** Only what the repo cannot answer: a product choice, money, permissions, deletion, scope change, or an install on his phone. Every question carries: what was checked, what the repo says, the options, and a recommendation. "What should I do?" with no evidence is not a question, it is a handoff of the work.

**8.6 Failure classes and owners.** Implementation/test failure → the claimant retries once with the new evidence, then reports. Unclear requirement → the spec steward, then the user. Environment or dependency → report as infrastructure, never rewrite application code to compensate. Permission or workflow → stop, preserve the log, fix the configuration, never widen access as a workaround [S4].

---

## 9. The five seats

Seats are capacity, not territory. Any seat may claim any slice; duties rotate weekly and are recorded in `docs/process/roster.md`.

| Seat | Duty this model assumes | Answers for | May not |
|---|---|---|---|
| S1 Integrator | merge train, queue hygiene, `main` green, weekly GC | the board and the merge order | merge its own work without review |
| S2 Spec steward | queue quality, acceptance criteria, red-test standard | that every issue is claimable and testable | build a slice it also reviews |
| S3 Verifier | review rotation, evidence audit, device and screenshot proof | that reviews are independent and evidence is real | approve its own work |
| S4 Builder | slices | throughput of finished slices | merge work it authored |
| S5 Builder | slices | throughput of finished slices | merge work it authored |

Why one prompt and not five: a seat's identity matters for exactly three things — never reviewing its own work, the duty roster, and the audit trail. Everything else the agent needs is in the repo, and a prompt that encodes a role in files would recreate the model this document replaces.

---

## 10. Migration from today's state

Each step is a slice with its own acceptance criteria. Nothing here restarts build work; the project stays stopped until the user says otherwise.

| # | Step | Done when |
|---|---|---|
| M1 | Land this document and `agent-prompt-v2.md` | merged, `main` green |
| M2 | Freeze and register the 46 branches in `docs/process/branch-register.md` | every branch has a tip SHA, a purpose and a disposition |
| M3 | Build the queue: one issue per remaining item, with criteria and surfaces. Sources: #93 (7 RTL items), #111, #107, #112, #75+#87, #98–#101, #110 vs #92, #24–#26, #66/#113, #105, the stray files (F-20), and the device install | 20–25 issues, each ≤400 lines, priority-ordered |
| M4 | Replace the guards: delete `swarm-scope.yml`, `scope-guard.sh` and `owners.tsv` enforcement; add `claim-check`, `slice-gate`, `test-count`, `merge-result`, `review-gate`; point `AGENTS.md` at this file; turn on the merge queue and branch protection | one test PR per gate, each seen red before green. Branch protection needs the user's approval |
| M5 | Second wave: diff #33 and #61 against `main`, write the capability manifest, file one issue per capability | #33 and #61 have a manifest and no unported capability without an issue |
| M6 | Triage the 11 open PRs: land as-is if green, small and reviewed; re-cut as slices if large; close if superseded | every open PR has a decision recorded on it |
| M7 | Roster and dry run: assign duties, run one slice end to end with one agent | one slice through G0–G7, with the evidence block |
| M8 | Baseline and first weekly review (Sunday, per the constitution) | the §6.2 table is filled from the repo, not from memory |

What happens to `owners.tsv`: it stops being a gate and becomes a historical file with a one-line header pointing here; the directory map it encoded survives as documentation in `docs/process/contracts.md`. What happens to the 46 branches: registered, frozen, and deleted only on the user's word. What happens to #33 and #61: they become manifests, then issues, then small PRs, then history.

---

## 11. Tools

Five small tools are installed once per environment by step 0 of the prompt, into `~/toolchain/bin`, with no root and no package manager, at pinned versions. They are not optional: each answers a question this model asks on every slice.

| Tool | Used for | Where it shows up |
|---|---|---|
| `rg` (ripgrep 16.0.0) | text search across the Kotlin sources, docs and workflows | the first move before a claim; finding every call site a change will break |
| `fd` (10.5.2) | file discovery by name, extension or pattern, gitignore-aware | locating the files a plan will touch, faster and more predictable than `find` |
| `ast-grep` (0.51.4) | structural search and rewrite on Kotlin syntax: composables, DAO annotations, `when` branches | edits where a regex is guesswork, and the "what else calls this?" check |
| `tokei` (12.1.2) | lines of code by language and by file | the `CHANGED` line in the report block, and the size metrics in §6.2 |
| `hyperfine` (2.0.0) | repeatable timing with warmup and statistics | every performance claim: startup, query, render. A timing without a hyperfine run is not evidence |

Rules: a tool that fails to install is a BLOCKED with its URL and the HTTP status, never a silent fallback to working without it. A version bump is a slice like any other, with the new version pinned in the prompt and in this table.

---

**Pushing without a git credential.** An agent with no token or SSH key in its environment still has two ways in, and they are not interchangeable:

- **Existing files are edited in the web editor** (`/<owner>/<repo>/edit/<branch>/<path>`), which replaces the file's content and commits the diff.
- **New files are uploaded** through the upload page (`/<owner>/<repo>/upload/<branch>/<dir>`), which takes the file's bytes and its name.

The upload page **renames on collision** instead of replacing: a second file called `plan.md` lands as `plan (2).md`. That is a legal path, so the push succeeds silently and the failure surfaces later — on #120 a duplicate `FoodScoreboardTest (2).kt` produced a redeclaration error that read like a test failure, and #101's real `plan.md` and `spec.md` never existed at all, only their `(2)` and `(3)` copies. The `android` workflow now refuses any tracked path matching ` ([0-9]).` with `browser duplicate filename - rename before pushing` (PR #131), which turns a wasted CI cycle into a nine-second failure. Editing an existing path through the editor avoids the whole class of problem; uploading is only for files that do not exist yet.

## 12. Sources

| ID | Source | What was taken from it |
|---|---|---|
| S1 | [GitLab Handbook — AI-Assisted Development Playbook](https://handbook.gitlab.com/handbook/engineering/workflow/ai-assisted-development/) | failing test before every feature; fix the environment, not the prompt; constraints in CI, not prompts; repo is the source of truth; risk-tiered review; an author cannot review their own change; test-count guard; role personas per phase; worktrees for parallel branches |
| S2 | [Anthropic — The AI-native SDLC playbook](https://claude.com/resources/articles/the-ai-native-sdlc-playbook) | every stage commits an artefact the next stage reads; an approved `plan.md` before code, and the diff is reviewed against it; hooks as deterministic guardrails while skills stay advisory; parallel sessions in worktrees; review passes in `REVIEW.md` with severity and a nit cap |
| S3 | [FEAST — Agentic Workflow Best Practices](https://uw-madison-dsi.github.io/FEAST_educational_materials/docs/guides/13-agentic-workflow-best-practices) | the spec → plan → execute → verify → document loop; the four verification checks (tests, diff, complexity, plan update); a fresh session for review; common failure modes including scope creep and deferred verification; what a context file must not carry |
| S4 | [LogRocket — How to build a Git-driven agentic workflow](https://blog.logrocket.com/git-driven-agentic-workflow/) | an issue triggers a bounded run; the harness independently rejects out-of-scope diffs; deterministic checks decide pass/fail, not the agent's claim; failure classification; capped repair attempts; merge and deploy stay outside the agent's authority until trust is earned |
| S5 | [Operating Coding Agents: Workflows (Agentic Engineering, ch. 8)](https://ssudake.com/books/agentic-engineering/operating-coding-agents-workflows/) | split along review boundaries, not code boundaries; no-op and escalate as legitimate outcomes; gates early, where a mistake is cheap; two agents on the same files is a planning defect; retry caps on every feedback edge; the PR is the deliverable |
| S6 | [GitHub Docs — Kick off a task with Copilot agents](https://docs.github.com/en/copilot/how-tos/copilot-on-github/use-copilot-agents/kick-off-a-task) | assigning an issue is the trigger and it always produces a PR; the agent requests review when it finishes; the issue is the contract |
| S7 | [Kiro — Specs](https://kiro.dev/docs/specs.md) | requirements / design / tasks as separate committed artefacts with discrete, trackable tasks that can be run one at a time |
| S8 | [Claude Code best practices](https://code.claude.com/docs/en/best-practices) | deterministic (harness-enforced) versus non-deterministic (prompt) instructions; give the agent a check that returns pass or fail; an independent reviewer in a fresh context; "skip style" in a review prompt or the reviewer invents work; worktrees for parallel sessions |
| S9 | [DORA — State of AI-assisted Software Development 2025](https://dora.dev/research/2025/dora-report/) | AI is an amplifier of the existing system; returns come from the system around the tools, not the tools |
| S10 | [Thoughtworks Technology Radar — Spec-driven development](https://www.thoughtworks.com/radar/techniques/spec-driven-development) | spec-driven workflows are still elaborate and opinionated, and long spec files are hard to review — the reason this model keeps two short artefacts per slice rather than a document set |

Repo evidence is cited by PR, commit, issue or report section and comes from `team/reports/instinct-2026-12-19-project-investigation.md` and `team/reports/instinct-audit-of-investigation-2026-12-19.md`.
