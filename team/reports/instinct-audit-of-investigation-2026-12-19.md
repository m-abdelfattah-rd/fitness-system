# Audit of `instinct-2026-12-19-project-investigation.md`

**Audited report:** `team/reports/instinct-2026-12-19-project-investigation.md`, PR #114, merge commit `ad6a11ba7623cfa956361d209599d78ae365e0f4`.
**Auditor:** the instinct seat. **Audit written:** 19 December 2026, after the stop.
**Method:** every row and number re-derived from `git` on a full clone, the GitHub REST API, and the files on `main` at `836240f`. The report's own text was never used as evidence for its own claims.

---

## ملخص عربي

- **الحكم: التقرير موثوق في جوهره.** 99 صف في جدول الـPR اتفحصوا كلهم واحد واحد مقابل GitHub API وgit: الرقم، الحالة، وقت الدمج أو الإغلاق، SHA الدمج، عدد الملفات والإضافات والحذف. **صفر صف غلط.**
- كل الأرقام الكبيرة صح: 240 كوميت على main وقت الوقفة، 99 PR = 76 مدموج + 11 مقفول بدون دمج + 12 مفتوح، 543 تشغيل CI = 368 ناجح + 1 شغال + 163 فاشل + 11 ملغي، 24 ريندر، 235 صنف في كتالوج الأكل، 60 استعلام في السكوربورد، FLOOR 81.0، 82 ملف Kotlin منهم 19 اختبار.
- التقسيم اليومي صح كمان لما الكوميتات تتحول لتوقيت القاهرة: 48/29/163 كوميت، و43/23/110 غير دمج. (16 كوميت في الريبو مسجلين بتوقيت UTC، فأي عدّ من غير تحويل بيطلع 60/17/163 وده غلط.)
- **خمس جمل غلط**، كلها صغيرة ومحدش منها بيغيّر نتيجة: أرقام حجم الـartifacts منسوبة لتشغيل غلط، وقت دمج #55 مكتوب 03:13 وهو 05:13، "تمانية" قضايا handoff والجدول فيه عشرة، "+22/−5" في Screens.kt وهي +20/−2، و"عشرين اتصلحوا" وفيهم اتنين التقرير نفسه بيقول عنهم مش متصلحين.
- **تسع حاجات مهمة مش موجودة في التقرير خالص**، وتلاتة منهم كلفوا وقت حقيقي:
  1. **workflow اسمه `ui-apply`** اتبنى واتجرب واتقفل في نفس اليوم: 15 تشغيل من 11:17 لـ14:01، فيهم 7 فشل، على فروع `ui/mfp-dark` و`sw/mfp-dark`، وعمره ما وصل main. التقرير مفيهوش ولا كلمة عنه.
  2. **بوابة موافقة الـActions** اللي وقفت تشغيل الـCI على الـPRs يوم 18 ديسمبر: اللوج بيقول `action_required` ومفيش jobs، والشغل اتعمل بـmanual runs. دليلها في الأرقام: 46 تشغيل `workflow_dispatch` يوم 18 مقابل 4 يوم 17 و4 يوم 19.
  3. **تلات فروع `verify/merge-result-pr18/19/20`** اتعملوا 18 ديسمبر 15:47–15:52 للتحقق من merge result، واتسابوا. التقرير مفيهوش كلمة "merge-result".
- كمان ناقص: **Copilot كمنفّذ** (7 سطور في team/log.md يوم 18 ديسمبر، برنامج W1–W6)، و**سجل الفريق سكت** بعد 18 ديسمبر 01:56 يعني 41 ساعة قبل الوقفة، و**SPRINT-LOG وقف** عند S11 الساعة 04:19، و**مفيش أمر مكتوب بـ`ORD-###`** زي ما SWARM.md بيشترط، و**46 فرع** مش مدموجين، و**ملف `fdm.kt`** اتضاف واتمسح في نفس الدقيقة، و**فترتين فاضيتين**: 18 ديسمبر 01:57→12:14 (10س 17د) و19 ديسمبر 07:06→10:55 (3س 49د).
- يعني: الأرقام والجدول يتوثق فيهم. اللي مش موجود هو الحاجات اللي **مطلعتش كوميت**، وهي بالظبط اللي التقرير كان المفروض يمسكها لأن عنوانه "what broke, what is unverified".

---

## 1. Verdict

**The report is reliable on everything it states as a number, and incomplete on what it does not state at all.** I re-derived the full PR ledger against the GitHub API and `git`: **99 rows checked, 0 rows wrong** (number, state, merge or close time, merge commit SHA, files / additions / deletions). Every headline count I could recompute is correct: 240 commits on `main` at `836240f`, 99 PRs (76 merged, 11 closed unmerged, 12 open), 543 CI runs (368 success + 1 running + 163 failure + 11 cancelled), 24 renders, 235 catalog rows, 60 scoreboard queries, `FLOOR = 81.0`, 82 Kotlin files of which 19 are tests. The 30 findings are real: every cited commit exists with the date and subject the row gives, and every finding I opened the diff for shows the defect or fix it claims. **Five statements are wrong** (all small, none changes a conclusion). **Nine material strands are missing**, and three of them account for most of one working day: a whole workflow (`ui-apply`, 15 runs, 7 failures, retired without ever reaching `main`), the Actions approval gate that stopped PR CI on 18 December and forced manual runs, and three `verify/merge-result-*` branches created and abandoned. The report reads as the history of what was committed; it is not the history of what was done.

---

## 2. What was checked, and how

| Source | What it gave | Used for |
|---|---|---|
| `git clone` of `m-abdelfattah-rd/fitness-system` (full history, all 108 remote refs) | every commit, committer timestamp with its recorded UTC offset, parents, diffs, numstat, branch tips, merge state | the day split, the per-finding diffs, branch analysis, files added then deleted |
| GitHub REST `pulls?state=all` (100 records, both pages) | `merged_at`, `closed_at`, `created_at`, `merge_commit_sha`, `state`, head ref | the whole ledger |
| GitHub REST `issues?state=all` (114 records: 100 PRs + 14 issues) | the 14 non-PR issues, their state and open time | F-21 to F-24 |
| GitHub REST `issues/comments` (20 records) | the close reason on each of the 11 unmerged PRs | §3.4 of the report |
| GitHub REST `actions/runs` (557 records, 6 pages) | conclusion, event, workflow name, head SHA, creation time | every CI number, the workflow inventory, the idle windows |
| GitHub REST `commits/{sha}/check-runs` for `4a34b74`, `d535d42`, `836240f` | 0 / 3 / 2 check runs | §4.3 item 5, §5 build claim |
| GitHub REST `actions/runs/{id}/artifacts` for `50514182572` and `50512389490` | four artifacts each, exact byte sizes | §5 artifact claim |
| Files on `main` at `836240f` | `docs/swarm/*`, `docs/ui/captures/README.md`, `FoodScoreboardTest.kt`, `Screens.kt`, `egypt-food-offline.json`, `team/*` | the defect and process claims |

Two things this audit deliberately does not do: it does not take the report's own quoted numbers as evidence, and it does not treat the operator's chat record as a repository fact. Where a claim can only be settled outside the repo, §9 says so.

**On time zones, because it decides the day split.** 16 of the 240 commits carry a `+00:00` offset and 224 carry `+02:00`. `git log --date=format:` renders each commit in the offset it was recorded with, so a naive per-day count returns **60 / 17 / 163**. Converted to a single instant and bucketed in EET it is **48 / 29 / 163** (non-merge 43 / 23 / 110), which is exactly what the report says. The report is right here and a careless audit would have called it wrong.

---

## 3. The PR ledger: 99 rows, 0 wrong

Each row was matched on five fields against `pulls?state=all`, and the merge commit was resolved in `git` to recompute files / additions / deletions from the actual diff.

| Section | Rows | Number | State | Time | Merge SHA | files / + / − |
|---|---:|---|---|---|---|---|
| 3.1 merged 17 Dec | 14 | 14/14 | 14/14 | 14/14 | 14/14 | 14/14 |
| 3.2 merged 18 Dec | 10 | 10/10 | 10/10 | 10/10 | 10/10 | 10/10 |
| 3.3 merged 19 Dec | 52 | 52/52 | 52/52 | 52/52 | 52/52 | 52/52 |
| 3.4 closed unmerged | 11 | 11/11 | 11/11 | 11/11 (close time) | n/a | 11/11 |
| 3.5 open at the stop | 12 | 12/12 | 12/12 | 12/12 (open time) | n/a | 12/12 |
| **Total** | **99** | **99/99** | **99/99** | **99/99** | **76/76** | **99/99** |

Two details worth recording because they are easy to get wrong and the report gets them right:

- **#55 merged at 05:13 EET, not 03:13.** `merged_at` is `2026-12-19T03:13:27Z`; the ledger row converts it and says 05:13. Only the F-18 row in §4.1 uses the raw UTC time (see §6, E2).
- **#114 is not in the ledger and should not be.** It was created at 19:05:35 EET, five minutes after the stop order, and is the report's own PR. The 99 figure is the count at the stop, not the count in the repository.

The close reasons in §3.4 are faithful to the comments. Quoted against source, all eleven hold: #27 ("Superseded: docs/swarm (SWARM.md, PHASES.md, PORT-PLAN.md, SPRINT-LOG.md) is on main…"), #28, #30, #31, #32, #37 ("Its own 121 lines are an older copy of work #61 carries on a current main base"), #54 ("الحراس فشلوا على 4 ملفات… واتنين منهم ملك instinct"), #65, #69 ("carries 22 commits and 51 files"), #71, #72. One generalisation overshoots: #65's comment says `domain/CalorieEngine.kt` is byte-identical and that every line of its test is present in #74; the report shortens that to "the files are byte-identical". Nothing turns on it.

---

## 4. Headline counts, recomputed

| Claim in the report | Recomputed | Source | Result |
|---|---|---|---|
| 240 commits on `main` at the stop | 240 (`git rev-list --count 836240f`) | git | correct |
| 48 / 29 / 163 commits per day; 43 / 23 / 110 non-merge | 48 / 29 / 163; 43 / 23 / 110 | git, bucketed in EET | correct |
| 99 PRs = 76 merged + 11 closed + 12 open | 99 = 76 + 11 + 12 | REST `pulls?state=all` | correct |
| 14 / 10 / 52 merged per day | 14 / 10 / 52 | REST `merged_at` | correct |
| 543 runs = 368 success + 163 failure + 11 cancelled + 1 running | 543 before 19:00 EET = 369 success + 163 failure + 11 cancelled, of which one run (`50514182575`) was still in progress at 19:00 | REST `actions/runs` (557 total, 14 after the stop) | correct |
| CI red for a third of the project's life | 163 / 543 = 30.0% | same | correct |
| 82 Kotlin files, 19 tests | 82, 19 | `git ls-tree` on `836240f` | correct |
| 235-row catalog | `"count": 235`, 235 objects in `foods` | `egypt-food-offline.json` | correct |
| 60-query scoreboard, `FLOOR = 81.0` | 60 query literals, `const val FLOOR = 81.0` | `FoodScoreboardTest.kt` | correct |
| 24 renders, 1 of 30 device rows | 24 files under `docs/ui/captures/render/`; the index marks 29 rows "not captured" | `docs/ui/captures/README.md` | correct |
| 9 tabs, named in order | 9 `NavigationBarItem`, labels اليوم / لوحة / يوميات / أهداف / أكل / الجسم / تمارين / مساعد / نسخ | `Screens.kt` | correct |
| 20 commits between 18:11 and 18:17 on 17 Dec | 20 | git | correct |
| Repo created 18:07:11 EET | `created_at` `2026-12-17T16:07:11Z` | REST `repos` | correct |
| 11 seat skills, 146 Copilot skills | 11 named `*.SKILL.md` (12 files with `SKILL.md`), 146 `SKILL.md` under `.github/skills/` | git | correct |
| `build: success` on `2ef21d5`, `484eb05`, `836240f` | `836240f`: 2 check runs, `build` success, `apk-proof` success | REST `check-runs` | correct |

---

## 5. The 30 findings, checked one by one

For F-01 to F-15 the evidence is a commit; I confirmed each commit exists on `main`'s history, that its committer date matches the row to the minute, and that its subject states the defect or fix claimed. For F-01, F-03, F-05, F-06, F-10, F-11 and F-14 I also read the diff and confirmed it does what the row says. For F-16 to F-30 the evidence is a file, a PR, an issue or a run, and each was opened.

| ID | Claim | Checked | Result |
|---|---|---|---|
| F-01 | Fractional count became raw grams | `38a768f`: `1.0..20.0` → `0.0..20.0`, plus a test asserting `0.5 بيض` = 27.5 g | correct |
| F-02 | Silent 80 kg, eastern numerals, FAO line | `3dadfce`, subject and date match | correct |
| F-03 | Eastern thousands separator read as a decimal point | `21dad96`: `'٬' -> ','` replaced by strip; `0389471` same window | correct |
| F-04 | Room FTS migration and test signature disagreed | `b4b003b`, 18 Dec 00:38 EET (recorded 22:38Z) | correct |
| F-05 | Two active fasting sessions possible | `beefeec`: partial unique index replaced by BEFORE INSERT/UPDATE triggers | correct |
| F-06 | Arabic FTS off | `7cec9bc`: `tokenize=unicode61` on both FTS tables and `FtsOptions.TOKENIZER_UNICODE61` | correct |
| F-07 | Water and fasting screens did not compile | `3c023db`, 18 Dec 15:50 | correct |
| F-08 | Arabic digits not normalised on wellness entry | `b8f9d72`, 18 Dec 15:55 | correct |
| F-09 | Water goal defaulted to 2000 ml | `484eb05`, 18 Dec 18:38 | correct |
| F-10 | `MIGRATIONS` declared before `MIGRATION_3_4` | `3c59f6c`: the declaration block moved below the constant | correct |
| F-11 | Nav labels wrapped at 9 tabs | `adf39ed`: `NavLabel` with `maxLines = 1`, 23 insertions | correct |
| F-12 | Invented grams for unknown candidates | `cedf53e`, `bfa406d`, `256c0fe` at 11:04–11:05, `d5c64be` at 11:47 | correct |
| F-13 | Missing `HttpUrlTransport` import | `7021371`, 11:46 | correct |
| F-14 | Dark scheme tied to system; background unpainted | `64bfb6b`: `if (isSystemInDarkTheme()) Dark else Light` → `Dark`; `3dc21db` 12:49 | correct |
| F-15 | Two test imports that do not exist | `0f902ce`, 14:41 | correct |
| F-16 | #77 carried 17 files outside its lane | `7ed5f97`: "17 files changed, 11 insertions, 158 deletions"; `c909ca3` deletes `LogWorkoutScreen.kt`; #77 merged at 18:19 with 2 files | correct |
| F-17 | Add-food empty states lost under the theme shell | `e6ea013`: `Content.kt` only, +14/−2 | correct |
| F-18 | Guard read `owners.tsv` from the PR head | `f9cf09a` (05:10) changes the guard to read the base branch; PR #55 | correct on substance, wrong on merge time (E2) |
| F-19 | 29 of 30 device rows never captured | `docs/ui/captures/README.md`: "device (1 of 30)"; the three fixes are on the branches of #83, #84, #85 | correct |
| F-20 | `tatus --short` and `.tmp/.tmp/.tmp/b.py` committed | both added by `164a6f2` and both still present in `git ls-tree 836240f` | correct |
| F-21 | Seven RTL and numeral defects | issue #93, open, seven numbered items each with file:line | correct |
| F-22 | Exercise-calories returns a burn for NaN and infinity | PR #111 open; the branch carries `nonFiniteDurationIsMissing`, `infiniteDurationIsMissing`, `nonFiniteWeightIsMissing`, `infiniteWeightIsMissing`; the model diff is two conditions | correct |
| F-23 | Three food-repository bugs from 18 December | issues #24, #25, #26, all open, all created 18 Dec 12:15 | correct |
| F-24 | Handoff issues never picked up | the items are all open and filed 17:12–17:30, but the row says "Eight" and lists ten (E3) | wrong count |
| F-25 | 163 failed runs out of 543, 11 cancelled | exact | correct |
| F-26 | A PR can pass the guard carrying another seat's files | same evidence as F-16 | correct |
| F-27 | Ownership map changed twice; `SWARM.md` still describes the first | `SWARM.md` §1 gives muse-1 UI, muse-2 data, muse-3 integrations; `owners.tsv` gives muse-3 the whole `ui/` lane, muse-1 food, muse-2 energy; `dd2efbf` at 14:39 | correct |
| F-28 | `SWARM.md` calls the repo private | `SWARM.md` line 4: "(private)"; `get-repo` returns `"private": false` | correct |
| F-29 | Five calorie-engine PRs in three hours | #65 11:41, #69 13:11, #71 13:37, #72 13:48, #74 14:04 — 2h23m | correct |
| F-30 | A correct PR failed the guard because the map was incomplete | `407da6c` adds exactly six lines (`docs/food/`, `FoodScoreboardTest.kt`, `ExerciseCalories.kt`, `ExerciseCaloriesTest.kt`, `EnergyModelTest.kt`, `strings_assistant.xml`); issue #89 open | correct |

**The two findings the report itself marks unverifiable stay unverifiable.** 4.3 item 6 (an approval card that said "merge #102") and item 10 (the 60-per-hour API budget being exhausted) have no record in the repository, the API or the run history. Marking them as unverifiable rather than asserting them is the right call, and I could not do better.

**4.3 item 7 is also right.** `FoodScoreboardTest.kt` on `main` says `const val FLOOR = 81.0` with the comment "The floor only ratchets up", and no ref carries a ratchet or 85. The report's verdict "not confirmed: the change is not in the repo" is correct.

**4.3 item 8 is right on the catalog.** No row or alias in `egypt-food-offline.json` contains حواوشي, كفتة, سلطة or رز بشعرية; بطاطس exists as `fdc:170440`.

---

## 6. Claims that are wrong

Five. Each is quoted, then corrected, with its source.

**E1 — artifacts attributed to the wrong run.**
> "The last `android` run on `836240f` (`50514182572`) succeeded and produced artifacts: `app-debug-apk` 25,095,603 bytes, `room-schemas` 9,417 bytes, `compose-screenshots` 2,303,328 bytes, `offline-exercise-device-proof` 534,229 bytes."

`GET /actions/runs/50514182572/artifacts` returns `app-debug-apk` **25,095,321**, `room-schemas` 9,417, `compose-screenshots` **2,298,345**, `offline-exercise-device-proof` **527,860**. The four figures in the report are run **`50512389490`** (commit `fde6b66`), which §7 of the report cites correctly. Three of the four byte counts therefore do not describe the run they are attached to. The claim the sentence is making — the last run succeeded and produced a debug APK — holds for both runs.

**E2 — a UTC time printed as EET.**
> F-18: "… `f9cf09a`, PR #55 | merged 19 Dec 03:13"

`merged_at` for PR #55 is `2026-12-19T03:13:27Z`, which is **05:13 EET**. The report's own ledger row for #55 (§3.3) says 05:13. The header states "Times are EET (UTC+2) everywhere"; this one row is the exception.

**E3 — a count that disagrees with its own list.**
> F-24: "**Eight** handoff issues never picked up: #87 (muscle-group filter), #89 (owners for muse-2), #94 to #97 (data, repositories, strings), #98 to #101 (budget hook, budget surfaces, logging UI, assistant and screenshots)"

The items named are #87, #89, #94, #95, #96, #97, #98, #99, #100, #101 — **ten**, not eight. All ten are open and were filed between 17:12 and 17:30 EET. Also, #96 is the `docs/food/audit.md` and scoreboard-path ownership handoff, not "data, repositories, strings" as the parenthetical says.

**E4 — a diffstat that does not match the diff.**
> 4.3 item 2: "`Screens.kt` changed in the #91 merge itself (+22/−5)"

`git show --numstat 836240f` gives `app/src/main/java/com/mohammad/sport/ui/Screens.kt` **20 insertions, 2 deletions** (and `Content.kt` 52/54, which the merge stat reports as 72/56 for the two files together). The substance of the row — that `Screens.kt` moved inside the #91 merge rather than in `e6ea013` — is right.

**E5 — the summary of the findings contradicts two of them.**
> "Thirty findings across the period: **twenty that were fixed**, four that are still open, and six about how the work was run."

F-19's own fix column reads "not fixed. Documented and stopped on cost" and F-20's reads "not cleaned up". Of F-01 to F-20, **eighteen** were fixed. The total of 30 and the split of 4 + 6 are right; the "twenty" is not.

**Minor, not counted above:** §5 says "24 Roborazzi renders exist … one per screen". The captures index lists 30 rows, of which 6 have no render (3 of those have neither a device capture nor a render). "One per screen" overstates what exists; the index the report itself cites says "one per screen or dialog that can be drawn from state alone".

---

## 7. Internal consistency

- **Arabic summary against the English body: consistent.** Every figure in the summary matches the body: 240 commits, 99 = 76 + 11 + 12, 14 / 10 / 52 merged per day, 43 / 23 / 110 non-merge, 163 of 543 CI failures, 30 findings, 11 from the brief of which 3 did not survive verification, 60 queries, 24 renders, one device capture.
- **Day sections against the ledger: consistent.** 14 + 10 + 52 = 76 merged, and each day's list names exactly the PRs the ledger puts on that day.
- **Totals add up.** 48 + 29 + 163 = 240; 43 + 23 + 110 = 176 = 240 − 64 merges; 76 + 11 + 12 = 99; 368 + 163 + 11 + 1 = 543.
- **Two contradictions**, both already listed: F-18's merge time against §3.3 (E2), and §4's "twenty that were fixed" against F-19 and F-20 (E5).
- **One loose phrase**: "one per screen" in §5 against the 30-row index it cites.

---

## 8. Material omissions

What follows is work inside the window 17 Dec 18:07 – 19 Dec 19:00 that the report does not mention at all. Each item is something a reader would need to understand where the time went.

### O1. The `ui-apply` workflow — 15 runs, 7 failures, built and retired inside one day

Not one mention of "ui-apply" in the report. The Actions inventory for the period names five workflows; the report describes three (`android`, `apk-proof`, `swarm-scope`) and never accounts for the fourth:

| Workflow | Runs before the stop |
|---|---:|
| `android` | 359 |
| `swarm-scope` | 90 |
| `apk-proof` | 79 |
| `ui-apply` (+ one run recorded under the file name `.github/workflows/ui-apply.yml`) | 15 |

All 15 ran on 19 December between **11:17 and 14:01 EET**, all on `ui/mfp-dark` or `sw/mfp-dark`, **7 of them failed**. The workflow file itself was written and rewritten six times that day — `c8a3b6f` 11:15:53, `afda736` 11:26, `60bceda` 11:27, `e7aaeff` 11:37, `fd265f7` 11:49, then recreated on a second branch by `dc5b4dd` 14:34 and `40b3788` 14:40 — and never reached `main`. Its last trace is the review comment on #113 at 18:47 EET: "`docs/ui/last-run.md` is dropped from this branch on review — a captured log of the retired `ui-apply` workflow is not documentation".

That is a mechanism invented to push UI payloads through CI, iterated for three hours, and abandoned, sitting exactly inside the window the report summarises as "13:00 to 15:17, RTL and the capture harness". Two branches carry the same work (`ui/mfp-dark` and `sw/mfp-dark`), which is also why #66 and #113 overlap.

### O2. The Actions approval gate on 18 December, and the manual runs it forced

`team/log.md` records it four times on 18 December: 00:01 ("PR-run #67 action_required، لا jobs"), 00:27 ("لم يُدمج بسبب PR-run #72 action_required، والمالك مسؤول المستودع"), and the same entry twice. The team's workaround was to run the build by hand on a branch head and say plainly that it was not a merge-result verification ("هذا manual run ناجح وليس تحققاً على merge result").

The run history shows the workaround in the aggregate: **46 of the 123 runs on 18 December were `workflow_dispatch`**, against 4 on 17 December and 4 on 19 December. The report's 18 December section describes data and CI work landing between 00:02 and 01:33 without mentioning that PR CI was blocked, that the blocker belonged to the repository owner, or that half the day's runs were manual. A reader cannot tell from the report why 18 December has 123 runs and only 29 commits.

### O3. The merge-result verification branches

Three branches exist for this and nothing else: `verify/merge-result-pr18` (18 Dec 15:47:20), `verify/merge-result-pr19` (15:52:43), `verify/merge-result-pr20` (15:52:50). They match three PR comments on the same afternoon — "@muse-3 please review PR #18 … Merge-result candidate commit 5642fb37… passed CI run #50308306143", and the same for #19 and #20 — posted from the user's own GitHub account. None of the three branches was merged. The report contains no occurrence of "merge-result".

### O4. Copilot as a worker, and the W1–W6 programme

`team/log.md` carries seven entries signed "Copilot" between 18 Dec 00:01 and 01:56, working a numbered queue (W1 approval gate, W2 Robolectric cache, W3 runbook, W4 device baseline blocked, W5 Room v3 + DataStore, W6 repositories and DAOs), with a stated queue of 47 items and 0 merged. The report mentions "Copilot" only as the name inside two skill-batch PR titles (#21, #23). The identities that did the work — Instinct1, Instinct2, Copilot, muse-1/2/3 — are never named, and the report never says that "instinct" in the `sw/` lane is the same actor that wrote the report. For a document about who did what, that is the largest single gap.

### O5. The governance record stops before the work does

`team/log.md` has 27 lines: 16 dated 17 December, 8 dated 18 December, **0 dated 19 December**. Its last line is 18 Dec 01:56 — 41 hours before the stop. `docs/swarm/SPRINT-LOG.md`, the append-only sprint record, ends at **S11, 04:19 EET on 19 December**, while the sprint structure it documents ran to 19:00.

The report does not mention either. It matters because `SWARM.md`, merged at 01:55 on 19 December, makes both files load-bearing: rule 4 is "دورة 5 دقائق إلزامية: قراءة orders وdecisions وlog… السكوت تعطيل" and rule 3 is "مفيش عمل من غير أمر مكتوب… بمعرّف (`ORD-###`)". On the record the project itself defines, the last 41 hours have no log and the last 15 have no sprint entry.

### O6. No order was ever written the way the project's own law requires

`grep -rn 'ORD-'` finds the string only in `SWARM.md` and three skill files that require it. No `ORD-###` exists in `team/orders.md`, and `team/orders.md` was last touched on 17 December (`d1ad3d6`, `8ca78c3`). The orders file still holds muse-3's orders 1–3 and the twelve strict rules; it says nothing about the 19 December seat structure, the ownership map, the sprint cadence, or the stop.

So the report's account of 19 December — "the day the work was parallelised into seats" — describes an arrangement that has no written order behind it anywhere in the repository. The instruction that set it is not recoverable from the repo, and the report does not say so.

### O7. Branches pushed and abandoned

108 remote branches; **46 never merged into `main`** (excluding `main` itself). The report discusses PRs, never branches, so the reader cannot see the work that was pushed and dropped. Among them:

| Branch | Tip | What it was |
|---|---|---|
| `team/sprint-2026-12-17` | 17 Dec 21:19 | "Record verified sprint results and official progress" |
| `verify/merge-result-pr18/19/20` | 18 Dec 15:47–15:52 | merge-result verification (O3) |
| `m3/integration`, `m3/integration-main` | 19 Dec 02:23, 11:15 | two cuts of the same integration work |
| `ui/mfp-dark`, `sw/mfp-dark` | 19 Dec 11:17, 14:37 | two cuts of the MFP theme (#66 / #113) |
| `sw/theme-port` | 19 Dec 14:40 | the `ui-apply` rewrite (O1) |
| `calorie-engine-main`, `m2/calorie-engine-1`, `m2/calorie-engine-main` | 19 Dec 13:38–18:38 | the calorie-engine branches that produced #71, #72, #74 |
| `m2/exercise-calories`, `m2/exercise-calories-finiteness` | 19 Dec 13:32, 18:32 | the finiteness work behind #111 |

Three calorie-engine branches and two theme branches for work that ended in one open PR each is the same finding as F-29, seen from the branch side; the report never counts it.

### O8. A file added and deleted inside the same minute

`app/src/test/java/com/mohammad/sport/fdm.kt` was added to `main`'s history and deleted again. `SPRINT-LOG` S3 records it: "ملف زيادة اسمه `fdm.kt` اترفع غلط على الفرع واتمسح في نفس الدقيقة". The report lists two stray files (F-20) and misses this one, which is the same defect class — a stray file reaching `main` — and the only one the team noticed and cleaned up at the time.

### O9. Time that produced nothing

Two windows with no commit and no workflow run at all:

- **18 Dec 01:57 → 12:14** — 10 h 17 m.
- **19 Dec 07:06 → 10:55** — 3 h 49 m (last commit #60 at 07:06, next #62 at 11:14).

The first is overnight and needs no defence. The second is inside the day the report calls continuous parallel work, and nothing in the report accounts for it. Neither is a fault by itself; the point is that the report's narrative is built from commits, so four hours of a fourteen-hour day simply disappear.

---

## 9. What this audit could not settle

- **The two items the report itself flags** (4.3 item 6, the approval card; item 10, the API budget) have no record in the repository, the API or the run history. They remain unverifiable, and the report is right to say so.
- **The operator's own messages** — the order that opened the work on 17 December, the block order on 19 December, the stop at 19:00 — are not in the repository. The stop time is consistent with the commit and run history (last commit 18:57, last run created 18:58, next activity 19:05 on #114). The other two I cannot confirm from primary sources inside the repo, and O6 is the consequence.
- **Whether the harness failure was a string-comparison bug** (F-19, `docs/ui/captures/README.md` says "the fault is in the harness's string comparison") is a diagnosis, not a fact I can test: the workflow ran on GitHub's runners, and the dump itself is not retained in the repository.

---

## 10. Recommendation

1. **Keep the report as the record of what landed.** Its ledger and its counts hold under independent recomputation, and the 30 findings are real. Do not rewrite it.
2. **Add the missing record as an appendix, not as an edit.** O1–O9 are the part of the period that produced no commit on `main`; they belong in the same document because a reader of the current one will conclude the project spent 19 December merging PRs, when a large share of it went into a workflow that never shipped, a blocked CI gate, and three verification branches.
3. **Fix the five statements in place** (E1–E5). None changes a conclusion; all five are the kind of number that gets quoted later.
4. **Do not repeat the method without the time-zone conversion.** Sixteen commits carry `+00:00`; a per-day count taken from `git log --date=format:` returns 60 / 17 / 163 and would have "corrected" a right number into a wrong one.
5. **The two open questions the report leaves are still the right ones:** whether the APK runs on the phone, and whether the food accuracy figure survives a benchmark larger than a 60-query fixture. Nothing in this audit changes either.

---

## Appendix: commands used

```
git rev-list --count 836240f                      # 240
git log 836240f --pretty='%H|%ct|%P'              # day split, bucketed in EET
git show --numstat 836240f                        # Screens.kt 20/2, Content.kt 52/54
git show --stat 7ed5f97                           # 17 files, 11 insertions, 158 deletions
git show 407da6c                                  # six added lines
git branch -r --merged 836240f                    # 46 unmerged branches
git log --diff-filter=A/D --name-only             # files added then deleted
GET /repos/.../pulls?state=all&per_page=100       # 100 PRs, two pages
GET /repos/.../issues?state=all                   # 114 items, 14 non-PR issues
GET /repos/.../issues/comments                    # 20 comments
GET /repos/.../actions/runs?per_page=100          # 557 runs, six pages
GET /repos/.../commits/{4a34b74,d535d42,836240f}/check-runs
GET /repos/.../actions/runs/{50514182572,50512389490}/artifacts
```
