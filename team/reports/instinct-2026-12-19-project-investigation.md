# fitness-system: investigation of the project from the first commit to 19 December 2026

**Repo:** `m-abdelfattah-rd/fitness-system` (public) · **Created:** 17 Dec 2026, 16:07:11 UTC (18:07 EET) · **Stop order:** 19 Dec 2026, 19:00 EET · **`main` at the stop:** `836240f` · **Report written:** 19 Dec 2026, after the stop, from a full clone of the repo, the GitHub API and the Actions runs.

Every claim below carries the commit, PR, run or file it came from. Times are EET (UTC+2) everywhere; GitHub reports UTC, and the conversion was done once, at the source.

---

## ملخص عربي

- الفترة: من إنشاء الريبو 17 ديسمبر 18:07 لحد أمر الإيقاف 19 ديسمبر 19:00، يعني 48 ساعة و53 دقيقة.
- على `main`: 240 كوميت، و99 PR: 76 اتدمجوا، 11 اتقفلوا من غير دمج، 12 لسه مفتوحين وقت الوقفة.
- الدمج بالأيام (بتوقيت القاهرة): 14 يوم 17، 10 يوم 18، 52 يوم 19. الكوميتات غير الدمج: 43 / 23 / 110.
- يوم 17: التطبيق كله نزل في 20 كوميت بين 18:11 و18:17، وبعده كتالوج الأكل المصري v2، 28 فيديو تمرين أوفلاين، تسجيل وجبة بضغطة، إصلاحات البارسر، والـCI.
- يوم 18: Room المرحلة التانية والمستودعات، الماي والصيام، تشغيل FTS العربي، توثيق الـCI، وتسجيل عائق الجهاز (W4).
- يوم 19: 52 PR و163 كوميت. المقاعد التلاتة اشتغلت، Room v4 بـ15 جدول، 9 تابات، الشل والثيم وخط Noto، مساعد، بارسر أكل، موديل سعرات، وهارنس اللقطات.
- 30 finding تحت: أعطال اتصلحت، أعطال لسه مفتوحة، وعيوب في العملية نفسها. منهم 11 من ملخص 19 ديسمبر، وتلاتة من الـ11 دول مش مطابقين للريبو (هامش السكوربورد، ملف إصلاح الحالات الفاضية، ورقم 5,477 سطر).
- الـCI أحمر في 163 من 543 تشغيل (30%). البناء نفسه أخضر على آخر كوميت في التلات أيام.
- متأكد: البناء، الاختبارات، والـAPK بيتولد كـartifact (25,095,603 بايت).
- مش متأكد: الـAPK عمره ما اتركب على موبايله، مفيش تشغيل end-to-end، كل الادعاءات البصرية على 24 ريندر + لقطة جهاز واحدة، ودقة الأكل رقم على 60 استعلام.
- حال المشروع وقت الوقفة: الشل والبيانات والأكل والطاقة شغالين على `main`؛ المساعد وتسجيل التمرين وواجهات السعرات المحروقة وRTL لسه مفتوحين.
- الموجة التانية: #33 و#61 شايلين الشغل اللي مش على `main` (بلوتوث الساعة والميزان، الفيديو، خطوات اليوم، ووحدة التكامل).

---

## 1. What was checked, and how

| Source | What it gave | Used for |
|---|---|---|
| `git clone --bare` of the repo, plus `refs/pull/*/head` | 240 commits on `main`, every branch, every PR head | every SHA, timestamp, diffstat and file claim |
| GitHub REST: `pulls?state=all`, `issues?state=all`, single issue bodies, PR comments | 99 PRs, their `merged_at`, `merge_commit_sha`, state, close reasons | the ledger, and the reason each unmerged PR was closed |
| GitHub Actions API and `gh run view --log` | 543 runs, 368 success / 163 failure / 11 cancelled / 1 running; artifacts of the last android run | CI claims, run ids, APK size |
| Files on `main` | `docs/swarm/*`, `docs/ui/captures/README.md`, `docs/food/audit.md`, `FoodScoreboardTest.kt`, `ExerciseCalories*.kt`, `owners.tsv` | defect claims that only a file can settle |

Two independent sources were used for every time: the commit committer date in git, and `merged_at` from the API. They agree to the minute except where noted.

What this report cannot settle: anything that only a device or a person could observe. Section 5 lists those items one by one.

---

## 2. The three days

### 2.1 17 December, 18:07 to 24:00 EET

**48 commits (43 non-merge), 14 PRs merged: #1, #2, #3, #5, #4, #6, #9, #7, #8, #10, #11, #12, #14, #15.**

The repository was created at 18:07 and the whole Android application landed in 20 commits between 18:11 and 18:17: Gradle configuration, manifest, `MainActivity`, `AppDb`, DAOs and entities, `FoodParser`, `Nutrition`, `AppViewModel`, `Screens.kt`, `SportTheme`, the first tests, and the Android workflow. The first merge is #1 at 18:37.

What the rest of the evening added, in order:

- 19:12 #2, Arabic labels and screenshots.
- 20:01 #3, backup feedback and startup form behaviour.
- 20:17 to 20:24, the team folder: `team/orders.md`, `decisions.md`, `log.md`, and the first two seat reports.
- 20:30 #4, the Egyptian food catalog v2 (the 235-row `egypt-food-offline.json` that is still on `main`).
- 21:17 #9, log a usual meal in one tap, suggested by device time.
- 21:39 #7, 28 offline exercise videos with credits.
- 22:23 to 22:53, seven direct commits and three PRs fixing the parser and the nutrition model: fractional count becoming raw grams (`38a768f`), silent 80 kg default and eastern numerals (`3dadfce`), clashing type names (`75dcb25`), thousands separator read as a decimal point (`21dad96`), barcode tests (`63436bf`).
- 22:58 to 23:53, documentation and skills: #8 phase-2 spec, #14 Android skill references, #15 CI failure summary, #21 Copilot and Arabic/RTL skills, #23 146 Android skills.

**State at 24:00:** one app module that builds; food catalog v2, parser and nutrition tests; 28 offline videos; usual-meal shortcut; CI producing a debug APK. No Room v4, no repositories, no water/fasting/recipes. Build check on the day's tip `2ef21d5`: `build: success`.

### 2.2 18 December

**29 commits (23 non-merge), 10 PRs merged: #21, #23, #13, #22, #16, #17, #18, #19, #20, #29.**

The day splits in two. Between 00:02 and 01:33 the work was data and CI: Robolectric SDK caching (`02d7eb2`, `6aac4e1`, #17), the CI recovery runbook (#18), the W4 device baseline blocker (#19, `b69002d`), the phase-2 Room schema and migrations (#20, `b393bf2`), the FTS migration fix (`b4b003b`), the fasting-session trigger fix (`beefeec`), Arabic full-text search (`7cec9bc`), and the 146-skill Copilot batch (#23, `164a6f2`).

Between 12:14 and 18:38 the work was features and repositories: the nutrition rules reference (#13), phase-two repositories (#22, `12dd708`), the thousands-separator tests (#16), water and fasting trackers (#29, `4642daf` with three fix commits behind it), and the water goal computed from weight instead of a silent 2000 ml (`484eb05`).

**State at 24:00:** Room at the phase-2 schema with repositories over it, water and fasting screens wired, Arabic search working, device-baseline blocker written down but not resolved. Build check on the day's tip `484eb05`: `build: success`.

### 2.3 19 December, 00:00 to 19:00 EET

**163 commits (110 non-merge), 52 PRs merged, 12 left open, 11 closed without merging (all 11 were closed on this day).**

This is the day the work was parallelised into seats. The phases, in order:

- **01:55 to 02:40, the port lands.** #35 the swarm pack (24 files: `docs/swarm/SWARM.md`, `owners.tsv`, `PHASES.md`, `PORT-PLAN.md`, the seat skills, the two guards), then seven UI screens as separate PRs (#36, #38, #39, #40, #42, #43, #44), Room v4 with 15 entities and `MIGRATION_3_4` (#34, `f3b508a`), and the ownership moves (#41, #46, #47). In the same window five old phase-2 PRs were closed as superseded (#27, #28, #30, #31, #32).
- **03:00 to 06:51, the assistant, twice.** #45 landed and was reverted the same night (`a4040cb`, PR #49). #54 was closed unmerged because the guard failed on four files, two of them instinct's. The assistant came back through five separate PRs (#56, #57, #58, #59, #60), one file each, plus the nav-label fix `adf39ed` at 06:51.
- **09:00 to 12:00, food online source and dark theme.** Open Food Facts: parser, repository, DAO, transport (#62, #63, #64), then the dark theme default (#67, #68) and the MFP dark colours (`9a7a830`).
- **13:00 to 15:17, RTL and the capture harness.** The RTL root (#70, `19404fa`), the calorie engine (#73, `76de290`), then the harness: six direct commits between 15:00 and 15:16, three CI fixes after it (#83, #84, #85), and the honest index (#86).
- **16:00 to 19:00, owners, theme, food, energy.** Theme tokens (#88), the Arabic font (#103), the food parser fixes (#102), the owners entries for energy (#104), theme components (#90), the food audit (#106), the exercise-calories model (#77), food ranking (#108), the 60-query scoreboard (#109), and the theme shell (#91, `836240f`, the last commit on `main` at 18:57).

**State at the stop:** 12 open PRs, 14 open non-PR issues, and the last `apk-proof` run on `836240f` (`50514182575`) still in progress at the moment of the stop. The `android` run on the same commit (`50514182572`) succeeded.

---

## 3. Complete PR ledger

99 PRs. 76 merged, 11 closed without merging, 12 open at the stop. The `lane` column is the branch prefix the seats used: `m1/` muse-1, `m2/` muse-2, `m3/` muse-3, `sw/` instinct's own lane. PRs opened before 19 December 01:55 have `no seat` because the seat structure did not exist yet.

### 3.1 Merged on 17 December (14)

| PR | merged (EET) | merge | lane | what changed | files / + / − |
|---:|---|---|---|---|---|
| #1 | 17 Dec 18:37 | `28803f2` | no seat | Update the fitness app and fix Android CI | 13 / +821 / −300 |
| #2 | 17 Dec 19:12 | `158847e` | no seat | Polish Arabic labels and fitness screenshots | 3 / +46 / −5 |
| #3 | 17 Dec 20:01 | `77b1729` | no seat | Fix backup feedback and startup form behavior | 8 / +403 / −89 |
| #5 | 17 Dec 20:28 | `7844e6b` | no seat | Add team communication folder | 6 / +171 / −0 |
| #4 | 17 Dec 20:30 | `90f38d7` | no seat | Integrate Egyptian food catalog v2 without changing logged meals | 18 / +725 / −64 |
| #6 | 17 Dec 20:45 | `a8a38e8` | no seat | muse-2 reports: verification cycles 1-6 and log lines | 13 / +981 / −0 |
| #9 | 17 Dec 21:17 | `58a3530` | no seat | Log a usual meal in one tap and suggest meal by device time | 7 / +381 / −34 |
| #7 | 17 Dec 21:39 | `b8c78d8` | no seat | Bundle and play 28 offline exercise videos with credits | 37 / +2274 / −7 |
| #8 | 17 Dec 22:58 | `5fe807d` | no seat | docs(team): add Instinct2 phase 2 specification | 2 / +1092 / −0 |
| #10 | 17 Dec 23:03 | `86ef6a8` | no seat | Fix fractional count becoming raw grams | 2 / +18 / −2 |
| #11 | 17 Dec 23:03 | `75b7cbc` | no seat | Phase 2 domain modules: barcode OFF, water fasting, recipes | 6 / +899 / −0 |
| #12 | 17 Dec 23:03 | `4c10bec` | no seat | Fix silent defaults: 80kg, eastern numerals, FAO line | 2 / +26 / −12 |
| #14 | 17 Dec 23:05 | `46050c1` | no seat | docs(team): add Android skills references | 21 / +4067 / −0 |
| #15 | 17 Dec 23:06 | `2ef21d5` | no seat | ci: summarize failing unit tests in the job summary | 1 / +38 / −0 |

### 3.2 Merged on 18 December (10)

| PR | merged (EET) | merge | lane | what changed | files / + / − |
|---:|---|---|---|---|---|
| #21 | 18 Dec 01:32 | `629f365` | no seat | chore(skills): Copilot and Arabic/RTL skill batch, wire Copilot instructions | 20 / +2805 / −0 |
| #23 | 18 Dec 01:53 | `164a6f2` | no seat | chore(skills): add 146 Android skills in .github/skills for Copilot | 151 / +19235 / −11 |
| #13 | 18 Dec 12:14 | `7bc1c18` | no seat | docs(team): nutrition rules reference with test cases (Instinct2) | 1 / +1131 / −0 |
| #22 | 18 Dec 12:18 | `12dd708` | no seat | feat: add phase two repositories | 6 / +887 / −47 |
| #16 | 18 Dec 12:47 | `1a65d68` | no seat | Thousands separators: latin comma and eastern tests | 3 / +10 / −0 |
| #17 | 18 Dec 12:59 | `6491725` | no seat | ci: cache pinned Robolectric SDK for offline tests | 3 / +40 / −1 |
| #18 | 18 Dec 16:42 | `fc9d71a` | no seat | docs: add Android CI failure recovery runbook | 2 / +62 / −0 |
| #19 | 18 Dec 17:08 | `c891de6` | no seat | docs: record W4 device baseline blocker | 1 / +1 / −0 |
| #20 | 18 Dec 17:16 | `18bf371` | no seat | feat: add phase two Room schema and migrations | 14 / +2928 / −52 |
| #29 | 18 Dec 19:04 | `011d140` | no seat | feat: add water and fasting trackers | 9 / +1005 / −18 |

### 3.3 Merged on 19 December (52)

| PR | merged (EET) | merge | lane | what changed | files / + / − |
|---:|---|---|---|---|---|
| #35 | 19 Dec 01:55 | `5ad7575` | instinct | Sw/swarm pack | 24 / +1125 / −0 |
| #36 | 19 Dec 01:59 | `a8e27d9` | instinct | feat(ui): DashboardScreen — calorie ring, macro cards and day cards | 1 / +245 / −0 |
| #38 | 19 Dec 02:01 | `6d4a45d` | instinct | feat(ui): DiaryScreen — the day grouped by meal with per-meal totals | 1 / +150 / −0 |
| #39 | 19 Dec 02:03 | `a896cd3` | instinct | feat(ui): FoodSearchScreen and FoodEntryAddScreen — search, portion, … | 2 / +230 / −0 |
| #34 | 19 Dec 02:07 | `f3b508a` | instinct | feat(data): Room v4 data layer — 15 entities, MIGRATION_3_4, DAOs, snapshot test | 19 / +703 / −4 |
| #41 | 19 Dec 02:19 | `3f2269d` | instinct | chore(swarm): ui and res paths move to instinct while the seats are out | 1 / +5 / −5 |
| #40 | 19 Dec 02:22 | `0e47884` | instinct | feat(ui): GoalsScreen — calorie and macro targets for the day | 1 / +132 / −0 |
| #42 | 19 Dec 02:44 | `8ceb66d` | instinct | Sw/settings screen | 3 / +168 / −2 |
| #43 | 19 Dec 02:45 | `528ddb4` | instinct | feat(ui): ExercisesLibraryScreen — muscle-group filter and exercise list | 1 / +103 / −0 |
| #44 | 19 Dec 02:46 | `ba85f05` | instinct | feat(ui): ActiveWorkoutScreen — current exercise, sets, add set, finish | 1 / +125 / −0 |
| #46 | 19 Dec 03:13 | `6210c40` | instinct | feat(ui): wire dashboard, diary and goals tabs into AppHome | 1 / +112 / −0 |
| #47 | 19 Dec 03:14 | `16c077a` | instinct | chore(swarm): hand the assistant paths to muse-3 and register the screen | 1 / +5 / −0 |
| #45 | 19 Dec 03:16 | `9ba8fbc` | muse-3 | feat: rules-based assistant screen | 5 / +412 / −1 |
| #48 | 19 Dec 03:22 | `7fa841c` | instinct | ci(apk-proof): run on every push to main, not only on workflow edits | 1 / +0 / −2 |
| #49 | 19 Dec 03:31 | `0d920c6` | no seat | Revert "feat: rules-based assistant screen" | 5 / +1 / −412 |
| #50 | 19 Dec 03:43 | `a757326` | instinct | ci(apk-proof): shoot the dashboard, diary and goals tabs and name sho… | 1 / +24 / −7 |
| #51 | 19 Dec 03:58 | `d1b7f1e` | instinct | ci(apk-proof): save the weight before shooting the today and dashboar… | 1 / +5 / −3 |
| #52 | 19 Dec 04:09 | `4130212` | instinct | ci(apk-proof): shoot the new tabs after the weight is saved, not before | 1 / +10 / −9 |
| #53 | 19 Dec 04:21 | `7b9fdfd` | instinct | docs(swarm): sprint log S9-S11 with the merge and screenshot evidence | 1 / +12 / −0 |
| #55 | 19 Dec 05:13 | `370fa5d` | instinct | fix(swarm): scope guard reads owners.tsv from the base branch, not th… | 1 / +6 / −0 |
| #56 | 19 Dec 05:45 | `cc38735` | instinct | Sw/assistant strings | 2 / +33 / −0 |
| #57 | 19 Dec 06:25 | `da954b6` | muse-3 | M3/assistant clean | 3 / +210 / −0 |
| #58 | 19 Dec 06:35 | `1190fa5` | instinct | Sw/assistant route | 3 / +96 / −1 |
| #59 | 19 Dec 07:03 | `289ec17` | muse-3 | feat(assistant): wrap the question chips to two lines so none hide of… | 1 / +9 / −2 |
| #60 | 19 Dec 07:06 | `90892d6` | instinct | Sw/assistant nav labels | 2 / +31 / −11 |
| #62 | 19 Dec 11:14 | `92d0455` | instinct | Sw/domain owners nullable grams | 4 / +13 / −5 |
| #63 | 19 Dec 11:41 | `6d0440f` | instinct | chore(swarm): register domain/OffSearch.kt so the integration PR can … | 1 / +4 / −0 |
| #64 | 19 Dec 12:09 | `d150fd2` | instinct | Sw/integration food dark | 13 / +652 / −27 |
| #67 | 19 Dec 12:33 | `fff6c4b` | instinct | fix(ui): dark scheme by default, and capture fasting + real clip-credit | 3 / +14 / −3 |
| #68 | 19 Dec 12:59 | `2c8e153` | instinct | fix(ui): paint the theme background so onboarding is dark too, and capture fasting last | 2 / +22 / −10 |
| #70 | 19 Dec 13:21 | `b28791a` | instinct | fix(ui): set the whole app to right-to-left layout from the theme | 1 / +9 / −1 |
| #73 | 19 Dec 14:03 | `e8c9938` | muse-3 | feat(nutrition): NONE activity factor 1.0 so zero activity means TDEE = BMR | 1 / +2 / −0 |
| #78 | 19 Dec 14:40 | `0727178` | instinct | ci(apk-proof): one run captures all 16 screens, the six dialogs and t… | 1 / +73 / −0 |
| #79 | 19 Dec 14:46 | `ff0fbd5` | instinct | chore(swarm): assign ownership by domain, not by file | 1 / +58 / −34 |
| #80 | 19 Dec 14:58 | `3f8bedd` | instinct | ci: run apk-proof on pull_request so the screen captures can be produced from a PR | 1 / +2 / −0 |
| #81 | 19 Dec 15:43 | `d5da892` | instinct | Sw/capture hardening | 2 / +615 / −113 |
| #82 | 19 Dec 16:08 | `b97a6ee` | instinct | Sw/captures index | 26 / +57 / −0 |
| #83 | 19 Dec 16:12 | `f4fac91` | instinct | ci(apk-proof): read the dump with exec-out cat, log the dump head whe… | 1 / +10 / −2 |
| #84 | 19 Dec 16:31 | `7eba352` | instinct | ci(apk-proof): force UTF-8 so the Arabic labels survive argv | 1 / +4 / −0 |
| #85 | 19 Dec 16:54 | `6a2149b` | instinct | ci(apk-proof): pass the label through a file and decode it as UTF-8 | 1 / +6 / −4 |
| #76 | 19 Dec 17:03 | `c0db2b4` | instinct | feat(food): empty search states and surface test tags in live add-food flow | 2 / +59 / −2 |
| #86 | 19 Dec 17:12 | `2249d32` | instinct | docs(captures): say plainly that the device rows are not captured and… | 1 / +34 / −30 |
| #88 | 19 Dec 17:32 | `f926bc2` | muse-3 | feat: Sparky theme tokens and shape | 2 / +281 / −0 |
| #103 | 19 Dec 17:43 | `ea6c1aa` | instinct | ui: Noto Sans Arabic font resource (unblocks #90 typography) | 1 / +0 / −0 |
| #102 | 19 Dec 17:49 | `0010592` | muse-1 | fix(food): parser quantity words, unit boundaries, fractions | 2 / +78 / −10 |
| #104 | 19 Dec 17:55 | `d2eab80` | instinct | docs(swarm): owners.tsv entries for the energy seat (unblocks #77 and #89) | 1 / +6 / −0 |
| #90 | 19 Dec 18:01 | `db5287a` | muse-3 | feat: Sparky theme components | 3 / +393 / −31 |
| #106 | 19 Dec 18:19 | `f07ce7d` | muse-1 | docs(food): food domain audit | 1 / +260 / −0 |
| #77 | 19 Dec 18:19 | `ed5e461` | muse-2 | feat(energy): exercise-calories model (MET table, burn estimate, net remaining) + tests | 2 / +156 / −0 |
| #108 | 19 Dec 18:33 | `b9eb416` | muse-1 | fix(food): ranking ignores quantity tokens, name beats alias | 2 / +38 / −11 |
| #109 | 19 Dec 18:40 | `fde6b66` | muse-1 | test(food): 60-query Egyptian scoreboard | 1 / +108 / −0 |
| #91 | 19 Dec 18:58 | `836240f` | muse-3 | feat: wire Sparky theme shell | 2 / +72 / −56 |

### 3.4 Closed without merging (11)

All eleven were closed on 19 December. Each one carries the reason the closer gave in the PR comments, quoted here in short form.

| PR | state | opened (EET) | lane | title | files / + / − |
|---:|---|---|---|---|---|
| #27 | closed | 18 Dec 13:50 | no seat | docs: analyze current app state and completion plan | 5 / +157 / −1 |
| #28 | closed | 18 Dec 14:00 | no seat | Reject invalid numeric input and silent food portions | 13 / +611 / −98 |
| #30 | closed | 18 Dec 15:51 | no seat | feat: create and log recipe meals | 10 / +820 / −24 |
| #31 | closed | 18 Dec 15:59 | no seat | feat: log gym sessions and training sets | 15 / +2644 / −16 |
| #32 | closed | 18 Dec 16:15 | no seat | feat: add sleep walking and activity calendar | 17 / +3154 / −20 |
| #37 | closed | 19 Dec 01:40 | muse-3 | feat: video position restore and watch daily steps | 51 / +5944 / −130 |
| #54 | closed | 19 Dec 05:00 | muse-3 | feat: rules-based assistant rebuilt on main | 4 / +238 / −0 |
| #65 | closed | 19 Dec 11:41 | muse-2 | feat(nutrition): calorie engine — BMR/TDEE, macro targets, day totals + tests (D1) | 51 / +6195 / −127 |
| #69 | closed | 19 Dec 13:11 | muse-2 | feat(nutrition): calorie engine on main — BMR/TDEE, macro targets, day totals + tests (D1) | 51 / +6195 / −127 |
| #71 | closed | 19 Dec 13:37 | no seat | feat(nutrition): calorie engine on main — BMR/TDEE, macros, day totals + tests (D1) | 3 / +367 / −0 |
| #72 | closed | 19 Dec 13:48 | muse-2 | feat(nutrition): calorie engine on main — BMR/TDEE, macros, day totals + tests (D1) | 3 / +367 / −0 |

| PR | closed | reason given |
|---:|---|---|
| #27 | 02:40 | Superseded by `docs/swarm` (SWARM.md, PHASES.md, PORT-PLAN.md, SPRINT-LOG.md), which is on main. |
| #28 | 02:40 | Superseded: the numeric-input and portion rules are on main with their tests. |
| #30 | 02:39 | Superseded: the recipe tables ship in Room v4 (#34); food logging is on main. |
| #31 | 02:39 | Superseded: the gym data layer landed in Room v4 (#34); the workout screen is #44. |
| #32 | 02:38 | Superseded: sleep and activity screens are owned by the swarm port (`PORT-MAP.tsv`). |
| #37 | 18:44 | Superseded: its 121 lines are an older copy of what #61 carries on a current base. |
| #54 | 05:43 | Closed and replaced by #57: the guard failed on 4 files, 2 of them instinct's. |
| #65 | 18:44 | Superseded by #74, the same work rebased on current main; the files are byte-identical. |
| #69 | 13:30 | Closed: the branch sits on `feat/all-slices`, so against main it carries 51 files, not the nutrition engine alone. |
| #71 | 13:49 | Superseded by #72: the scope guard maps branch prefixes to seats and `calorie-engine-main` matches none. |
| #72 | 14:04 | Split in two at the ownership map: `Nutrition.kt` is muse-3, `domain/` is muse-2, so #73 and #74 carry it instead. |

### 3.5 Open at the stop (12)

| PR | state | opened (EET) | lane | title | files / + / − |
|---:|---|---|---|---|---|
| #33 | open | 18 Dec 22:53 | no seat | feat: integrate all slices | 49 / +5837 / −127 |
| #61 | open | 19 Dec 10:55 | muse-3 | feat: Bluetooth watch, offline video, daily steps and gym progress/recipes integration | 6 / +604 / −22 |
| #66 | open | 19 Dec 12:00 | instinct | ui: MyFitnessPal Premium dark theme + feature parity matrix | 81 / +1583 / −240 |
| #74 | open | 19 Dec 14:04 | muse-2 | feat(nutrition): CalorieEngine — BMR/TDEE, macro targets, day totals + tests | 2 / +365 / −0 |
| #75 | open | 19 Dec 14:24 | instinct | feat(exercises): filter the library by muscle group with chips | 1 / +29 / −0 |
| #92 | open | 19 Dec 17:26 | muse-3 | feat: rules-based assistant rebuilt on main | 4 / +240 / −0 |
| #105 | open | 19 Dec 17:59 | instinct | docs(swarm): assign docs/energy to muse-2 | 1 / +1 / −0 |
| #107 | open | 19 Dec 18:04 | muse-2 | test(energy): table-driven model tests for BMR/TDEE/activity/goals | 1 / +262 / −0 |
| #110 | open | 19 Dec 18:29 | muse-3 | feat: rules-based assistant on current main | 3 / +3 / −11 |
| #111 | open | 19 Dec 18:40 | muse-2 | fix(energy): finiteness guard in estimateKcal + 4 non-finite tests | 2 / +31 / −2 |
| #112 | open | 19 Dec 18:42 | instinct | feat(workouts): exercise-logging persistence — WorkoutDao, AppDb accessor, WorkoutRepository (#94) | 3 / +80 / −0 |
| #113 | open | 19 Dec 18:46 | instinct | docs(ui): design tokens, feature parity, font licence and canvas colour from the mfp-dark branch | 4 / +315 / −0 |

---

## 4. Defects and process findings

Thirty findings across the period: twenty that were fixed, four that are still open, and six about how the work was run. The eleven findings in the 19 December brief are F-17, F-20 to F-29 below; three of them did not survive verification and are marked as such.

### 4.1 Defects found and fixed

| ID | Defect | Evidence | Fix |
|---|---|---|---|
| F-01 | A fractional count in the food parser became raw grams | `38a768f` (17 Dec 22:23), PR #10 | merged 17 Dec 23:03 |
| F-02 | Silent 80 kg body-weight default, eastern numerals mishandled, FAO licence line wrong | `3dadfce`, PR #12 | merged 17 Dec 23:03 |
| F-03 | Eastern thousands separator treated as a decimal point | `21dad96`, `0389471`, PR #16 | merged 18 Dec 12:47 |
| F-04 | Room FTS migration and test signature disagreed | `b4b003b` | 18 Dec 00:38 |
| F-05 | Two active fasting sessions could exist at once | `beefeec` | 18 Dec 00:43 |
| F-06 | Arabic Room full-text search was off | `7cec9bc`, evidence in `e22f850` | 18 Dec 01:14 |
| F-07 | Water and fasting screens did not compile | `3c023db` | 18 Dec 15:50 |
| F-08 | Arabic digits not normalised on wellness entry | `b8f9d72` | 18 Dec 15:55 |
| F-09 | Water goal silently defaulted to 2000 ml | `484eb05` | 18 Dec 18:38 |
| F-10 | `MIGRATIONS` declared before `MIGRATION_3_4`, so it could be null | `3c59f6c` | 19 Dec 01:41 |
| F-11 | Nav labels wrapped once the tab count reached 9 | `adf39ed` | 19 Dec 06:51 |
| F-12 | Food candidates with unknown grams were given invented numbers | `cedf53e`, `bfa406d`, `256c0fe`, `d5c64be` | 19 Dec 11:04 to 11:47 |
| F-13 | `HttpUrlTransport` import missing, food repository did not compile | `7021371` | 19 Dec 11:46 |
| F-14 | Dark scheme tied to the system setting; theme background not painted | `64bfb6b`, `3dc21db` | 19 Dec 12:25 and 12:49 |
| F-15 | Two test imports that do not exist | `0f902ce` | 19 Dec 14:41 |
| F-16 | PR #77 carried 17 files outside its lane (muse-3's `LogWorkoutScreen.kt` among them) | `7ed5f97` reverts 17 files, `c909ca3` deletes the extra screen, both pushed to the branch before the merge at 18:19 | repaired by revert, not by the guard |
| F-17 | The add-food empty states disappeared under the new theme shell, and three Roborazzi tests failed | `e6ea013` "restore add-food empty states in theme shell", 18:38, +14/−2 in `Content.kt` | fixed in the surface, not in the tests. See 4.3 for the `Screens.kt` part of the brief's claim |
| F-18 | The scope guard read `owners.tsv` from the PR head instead of the base branch, so a PR could rewrite its own ownership | `f9cf09a`, PR #55 | merged 19 Dec 03:13 |
| F-19 | The apk-proof harness never matched its Arabic labels, so 29 of 30 device rows were never captured | three fixes (#83 `9894ef7`, #84 `8d72286`, #85 `ab620ea`) and the honest index in `docs/ui/captures/README.md` | not fixed. Documented and stopped on cost |
| F-20 | A file named `tatus --short` was committed to the repo root, and `.tmp/.tmp/.tmp/b.py` with it | both added by #23, `164a6f2`, 18 Dec 01:53 | not cleaned up |

### 4.2 Defects still open at the stop

| ID | Defect | Evidence |
|---|---|---|
| F-21 | Seven Arabic/RTL and numeral defects in the ported shell: macro tiles read goal before value, the add-food kcal line reorders, the workout set line reorders, two numeral systems, two date formats, unisolated Latin runs, bare percent signs | issue #93, filed 17:27 EET, with file and line for each of the seven |
| F-22 | The exercise-calories model returned a computed burn for NaN and infinite durations instead of a named missing | PR #111 open; `ExerciseCaloriesTest.kt` on the branch has four new tests (`nonFiniteDurationIsMissing`, `infiniteDurationIsMissing`, `nonFiniteWeightIsMissing`, `infiniteWeightIsMissing`); the model change is 4 lines |
| F-23 | Three food-repository bugs from 18 December: the OFF brand is dropped on save, OFF always fills the search limit and starves USDA, and the cache DAO has no round-trip test | issues #24, #25, #26, open since 18 Dec 12:15 |
| F-24 | Eight handoff issues never picked up: #87 (muscle-group filter), #89 (owners for muse-2), #94 to #97 (data, repositories, strings), #98 to #101 (budget hook, budget surfaces, logging UI, assistant and screenshots) | open issues, filed 17:12 to 17:30 EET on 19 Dec |

### 4.3 The eleven findings in the brief, checked against the repo

| Brief item | What the repository shows | Verdict |
|---|---|---|
| 1. Macro tiles printed goal before consumed ("160 / 96") | issue #93 item 1 names `DashboardScreen.kt:189` and the render that showed it | confirmed |
| 2. Three Roborazzi tests failed after the theme shell, fixed in `Content.kt` and `Screens.kt` | the empty-state repair `e6ea013` touched `Content.kt` only (+14/−2); `Screens.kt` changed in the #91 merge itself (+22/−5) | partly confirmed: the fix commit is `Content.kt` alone |
| 3. Exercise-calories model returned a burn for NaN or infinite input, four red tests, PR #111 | PR #111 open, 4 tests added, 4 lines changed in the model | confirmed |
| 4. `owners.tsv` had no entries for the energy files; PR #104 added six | `407da6c` adds exactly six lines: `docs/food/`, `FoodScoreboardTest.kt`, `ExerciseCalories.kt`, `ExerciseCaloriesTest.kt`, `EnergyModelTest.kt`, `strings_assistant.xml` | confirmed |
| 5. `m3/assistant-main` produced no check suites at all; the same content re-cut as #110 ran normally; cause never established | check-runs for `4a34b74` (branch tip): 0. For `d535d42` (`m3/assistant-v2`, #110): 3, all success | confirmed, still unexplained |
| 6. One approval card said "merge #102" while its effect was a push to another branch; the seat runner denied it | not visible anywhere in the repository or the API. It is a statement about the runner, not about GitHub | unverifiable here |
| 7. The scoreboard asserted a floor of 81 while the real number was 85, so it was changed to a ratchet at the current number | `FoodScoreboardTest.kt` on `main` and on every one of the seven refs that carry the file says `FLOOR = 81.0`. No ref carries a ratchet or 85 | **not confirmed**: the change is not in the repo |
| 8. Five of the 60 Egyptian queries miss because the catalog has no row for those foods | the catalog has 235 rows and no row or alias containing حواوشي, كفتة, سلطة or رز بشعرية; بطاطس exists as plain potato (`fdc:170440`). But the fixture's own comment says the three gaps are "not scored" while `رز بشعرية` is in the fixture and scored | partly confirmed, and the test's comment contradicts its fixture |
| 9. Two numeral systems, two date formats, unisolated Latin runs | issue #93 items 4, 5 and 6, each with file and line | confirmed |
| 10. The unauthenticated GitHub API budget (60 per hour) was exhausted by polling check status | plausible and consistent with the day, but a rate-limit history is not retained by GitHub | unverifiable here |
| 11. Five pre-guard PRs carry 5,477 lines of work that is not on `main` | measured additions: #33 5,837, #61 604, #37 5,944, #65 6,195, #66 1,583, total 20,163. The two that stay open (#33, #61) are 6,441. Two-dot diffs against `main`: 5,928 / 913 / 6,035 / 6,285 / 855 | **the 5,477 figure does not reproduce** under any of these measures |

### 4.4 Process findings

| ID | Finding | Evidence |
|---|---|---|
| F-25 | CI was red for a third of the project's life: 163 failed runs out of 543, 11 cancelled | Actions API, all runs |
| F-26 | A PR can pass the guard while carrying another seat's files: #77 merged with muse-3's screen in it, repaired by two reverts on the branch | `7ed5f97`, `c909ca3`, then merge `ed5e461` |
| F-27 | The ownership map changed under the seats twice in one day (#79 by domain, then `dd2efbf` at 14:39), and `SWARM.md` still describes the first assignment: muse-1 as the UI seat, muse-2 as data, muse-3 as integrations, while `owners.tsv` has muse-3 on the whole UI, muse-1 on food and muse-2 on energy | `docs/swarm/SWARM.md` section 1 against `docs/swarm/owners.tsv` on `main` |
| F-28 | `SWARM.md` describes the repo as private; it is public | `SWARM.md` header against `get-repo` |
| F-29 | Five PRs for the same calorie engine were opened within three hours (#65, #69, #71, #72, #74) before the ownership rule was settled; four were closed | PR comments quoted in 3.4 |
| F-30 | A correct PR failed the ownership guard because the guard's own map was incomplete (#104 unblocked #77, #92 and #96) | `407da6c`, and issue #89 filed for the same gap |

---

## 5. Verified and not verified

**Verified by run or by file:**

- The project builds on the tip of each day: check-runs `build: success` on `2ef21d5`, `484eb05` and `836240f`.
- The last `android` run on `836240f` (`50514182572`) succeeded and produced artifacts: `app-debug-apk` 25,095,603 bytes, `room-schemas` 9,417 bytes, `compose-screenshots` 2,303,328 bytes, `offline-exercise-device-proof` 534,229 bytes.
- 82 Kotlin files on `main`, 19 of them tests.
- The food catalog is 235 rows; the scoreboard fixture is 60 queries; the floor in the test is 81.0.
- 24 Roborazzi renders exist under `docs/ui/captures/render/`, one per screen, produced by run `50492927616`.

**Not verified, and stated plainly:**

- **The APK has never been installed on his Huawei nova 9 SE.** No commit, run, artifact or document shows an install on the device. The only device evidence in the repo is one screenshot, `docs/ui/captures/device/tab-launch.png`, from run `50492927600` on an emulator, not on the phone.
- **There is no end-to-end run of the app.** Every behavioural claim rests on unit tests, Roborazzi renders and that one emulator screenshot. `docs/ui/captures/README.md` says it itself: every device row except `tab-launch` reads "not captured: harness label matching unresolved".
- **Every visual claim rests on the render harness, not on a phone.** A render proves layout and text for a fake state; it does not prove the app behaves.
- **The food accuracy figure is a 60-query fixture, not a benchmark.** The number the operator reported (85%) is not in the CI logs, which do not print test stdout on success; what the repository does show is a floor of 81.0 and no ratchet.
- The BLE watch and scale integration, the local LLM, offline video position restore and daily steps are **not on `main`**; they live in #61 and #37 only.

---

## 6. Where the project stands at the stop

### Works on `main`

- A single Android app, Kotlin and Compose, that builds and produces a debug APK in CI.
- Room v4: 15 entities, `MIGRATION_3_4`, DAOs, a migration snapshot test.
- The 235-row Egyptian food catalog, the Arabic-tolerant parser, the ranking rules, and the Open Food Facts online source with its cache.
- The nutrition engine: BMR, TDEE, activity factors including `NONE` at 1.0, macro targets, day totals.
- The exercise-calories model: MET table, burn estimate, net remaining.
- Nine tabs wired in `Screens.kt`: اليوم (Today), لوحة (Dashboard), يوميات (Diary), أهداف (Goals), أكل (Food), الجسم (Body), تمارين (Exercises), مساعد (Assistant), نسخ (Backup); plus the screens behind them: food search and entry, exercise detail and player, water, fasting, settings and onboarding.
- The Sparky theme: tokens, components, shell, `Type.kt`, and the Noto Sans Arabic font.
- RTL at the root, and the capture harness with 24 renders and an honest index.
- The swarm scaffolding: `SWARM.md`, `PHASES.md`, `PORT-PLAN.md`, `PORT-MAP.tsv`, 11 seat skills, two guards, and an ownership map.

### Half-built

- **Arabic and numerals.** Seven defects in #93, two of them on the two most-used screens (Today's macro tiles and the active workout set line). The shell is RTL but the numbers inside it are not settled.
- **Exercise calories on screen.** The model is on `main`; the budget hook (#98), the burned line on Today/Dashboard/Diary/Goals (#99), the logging entry point and screen (#100), and the assistant answer (#101) are open handoffs. `LogWorkoutScreen.kt` exists only in #77's history.
- **Workout persistence.** #112 open: `WorkoutDao`, the `AppDb` accessor and `WorkoutRepository`.
- **The assistant.** #110 open and green; #92 is a stale duplicate of it on the same branch name. Nothing from the assistant is on `main` beyond the routing added in `a0678b9`.
- **Energy tests and the finiteness guard.** #107 and #111 open, both green-looking work that never landed.
- **The exercises library filter.** #75 open; #87 is the handoff to apply it.
- **Docs from the MFP stream.** #113 open (design tokens, feature parity, font licence), #66 open (the same work as a full branch), #105 open (docs/energy ownership).

### Never started, or started and lost

- The Huawei Watch Fit 4 Pro and Scale 3 Pro integration. #61 holds 604 lines of it and has never been on `main`.
- The local LLM.
- Video position restore and daily steps. #37 held them and was closed as superseded.
- Any install on the phone, any end-to-end run, any performance measurement on the device.
- The `tab-launch` device capture is the only frame the harness ever produced on a device.

### Remaining work

1. **Second wave.** #33 (49 files, 5,837 added lines) and #61 (6 files, 604 added lines) hold the integration work that never reached `main`. #33 is the older, larger slice; #61 is the current-base integration branch. They overlap with what the port already landed, so the first task is a diff against `main`, not a merge.
2. **Close the RTL and numeral defects.** #93's seven items, two of them priority.
3. **Land the four green-but-open fixes.** #111 (finiteness), #107 (energy tests), #112 (workout persistence), #75 plus #87 (exercise filter).
4. **Finish the burned-calories surfaces.** #98 to #101, in that order.
5. **Decide the assistant.** #110 against #92; one of them is redundant.
6. **Device verification.** Install the APK on the Huawei, run the flow once, and replace the harness claim with a real one.
7. **Food accuracy beyond the fixture.** The 60 queries are a fixture with five known dish gaps; a broader set is needed before any accuracy claim goes to the user.
8. **Housekeeping.** The stray `tatus --short` file and `.tmp/.tmp/.tmp/b.py`; `SWARM.md`'s role table and its "private" line.

---

## 7. Sources

- Commits: `git log` on `main`, all 240, with committer dates in EET.
- PRs: `GET /repos/m-abdelfattah-rd/fitness-system/pulls?state=all&per_page=100`, plus per-PR comments for the eleven closed without merging.
- Issues: `GET /repos/.../issues?state=all`, and the body of #93.
- Runs: `GET /repos/.../actions/runs` (543), the artifacts of run `50512389490`, and `gh run view --log`.
- Files read on `main`: `docs/swarm/SWARM.md`, `docs/swarm/owners.tsv`, `docs/ui/captures/README.md`, `app/src/test/java/com/mohammad/sport/FoodScoreboardTest.kt`, `app/src/test/java/com/mohammad/sport/ExerciseCaloriesTest.kt` (on `m2/exercise-calories-finiteness`), `app/src/main/assets/egypt-food-offline.json`.
