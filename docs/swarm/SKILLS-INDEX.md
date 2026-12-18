# SKILLS-INDEX.md — فهرس المهارات الموحّد

كل مهارة في المشروع، ومتى تُستخدم. **ابدأ من المستوى 1 دايمًا.**

| المستوى | المجلد | العدد | مين يقراه | الطبيعة |
|---|---|---|---|---|
| 1 — عمليات | `swarm/skills/` | 11 | كل الأعضاء قبل أي شغل | إلزامي — طريقة الشغل |
| 2 — نطاق الفريق | `team/skills/` | 33 | حسب النطاق | معرفة أندرويد/تغذية مكتوبة للفريق |
| 3 — مرجع خارجي | `.github/skills/` | 145 | Copilot يقراها تلقائيًا | مرجع طرف تالت، ما يتجاوزهوش على `copilot-instructions.md` |

**قاعدة الأولوية:** مستوى 1 يغلب 2 و3 · مستوى 2 يغلب 3 · `SWARM.md` يغلب الكل · أمر محمد يغلب الكل.

---

## المستوى 1 — مهارات العمليات (`swarm/skills/`)

| المهارة | تُستخدم لما |
|---|---|
| [`scope-check`](swarm/skills/scope-check/SKILL.md) | قبل أي تعديل — تتأكد الملف في نطاقك |
| [`open-branch`](swarm/skills/open-branch/SKILL.md) | بداية أي أمر جديد |
| [`write-pr`](swarm/skills/write-pr/SKILL.md) | بعد ما الكود والاختبارات تخلص |
| [`read-ci`](swarm/skills/read-ci/SKILL.md) | الـCI فشل، أو `action_required`، أو قبل الدمج |
| [`resolve-conflict`](swarm/skills/resolve-conflict/SKILL.md) | `main` اتقدم أو حصل تعارض ملفات |
| [`add-screen`](swarm/skills/add-screen/SKILL.md) | شاشة Compose جديدة (muse-1) |
| [`add-room-table`](swarm/skills/add-room-table/SKILL.md) | جدول/عمود/migration جديدة (muse-2) |
| [`build-apk`](swarm/skills/build-apk/SKILL.md) | بناء APK محليًا أو من الـartifact (muse-3) |
| [`code-review`](swarm/skills/code-review/SKILL.md) | مراجعة PR مقعد تاني |
| [`phase-audit`](swarm/skills/phase-audit/SKILL.md) | إغلاق مرحلة في `PHASES.md` |
| [`handoff`](swarm/skills/handoff/SKILL.md) | تسليم، أو طلب تعديل في ملف مش بتاعك |

---

## المستوى 2 — مهارات الفريق (`team/skills/`) — 33 مهارة

**مهارات الفريق (كلها في `team/skills/`):**
`fitness-nutrition` · `arabic-rtl-mobile` · `arabic-rtl-best-practices` · `rtl-localization` · `litert-lm` · `roborazzi` · `android-cli` · `edge-to-edge` · `navigation-3` · `room-database` · `android-room-database` · `ci-cd-android` · `testing-setup` · `setting-up-host-vs-device-tests` · `compose-state-hoisting` · `compose-state-and-effects` · `kotlin-concurrency-and-flow` · `jetpack-compose-performance` · `android-profiler` · `android-screenshot-testing` · `compose-ui-testing-patterns` · `android-compose-accessibility` · `android-permissions-security` · `android-performance-observability` · `android-local-persistence-datastore` · `android-media3-exoplayer` · `anr-audit-and-fix` · `r8-analyzer` · `gradle-kotlin-dsl-doctor` · `glance-appwidget-updates-and-memory` · `copilot-docs` · `github-copilot-starter` · `suggest-awesome-github-copilot-instructions`

**قاعدة الاستخدام:** مهارة الفريق تُقرأ لو المحتوى محلي/خاص بالمشروع. المهارة العامة في المستوى 3 تُقرأ لو محتاجة مرجع أوسع.

---

## المستوى 3 — مرجع Android (`.github/skills/`) — 145 مهارة

الفهرس التفصيلي (فئات + «امتى تُقرأ»): [`.github/skills/INDEX.md`](.github/skills/INDEX.md).
الفئات: ui 28 · data 9 · testing 16 · build-release 15 · performance 6 · accessibility 3 · process 28 · other 41.

**⛔ ممنوع استخدام:** أي مهارة معلَّمة ⛔ في فهرس المستوى 3 (تعتمد Firebase / Play Services / ML Kit / Play Billing). التطبيق بلا خدمات جوجل وبلا `INTERNET`.

---

## خطة تنسيق المكرر (تنفّذ في P0 بواسطة Instinct + المقعد المالك)

القاعدة: **نسخة واحدة canonical، والباقي stub من سطر واحد** بيشاور عليها. ممنوع نسختين بمحتوى متضارب.

| الموضوع | النسخ الموجودة | الـcanonical | مين ينفّذ |
|---|---|---|---|
| Room/persistence | `team/skills/room-database` · `team/skills/android-room-database` · `.github/skills/data/android-room-database` · `data/android-room-datastore` · `data/android-data-persistence` | `.github/skills/data/android-room-database` | muse-2 |
| الحالة في Compose | `team/skills/compose-state-hoisting` · `team/skills/compose-state-and-effects` · `.github/skills/ui/android-state-management` | `.github/skills/ui/android-state-management` | muse-1 |
| التنقّل | `team/skills/navigation-3` · `.github/skills/ui/android-navigation-3` · `ui/android-navigation-expert` | `.github/skills/ui/android-navigation-3` | muse-1 |
| RTL/العربي | `team/skills/arabic-rtl-mobile` · `arabic-rtl-best-practices` · `rtl-localization` | `team/skills/arabic-rtl-mobile` (دمج الثلاثة) | muse-1 |
| اللقطات | `team/skills/android-screenshot-testing` · `team/skills/roborazzi` · `.github/skills/testing/android-screenshot-testing` | `team/skills/roborazzi` (المشروع يستخدم Roborazzi) | muse-1 |
| CI | `team/skills/ci-cd-android` · `.github/skills/build-release/android-ci-cd-expert` · `build-release/ci-cd-and-automation` | `team/skills/ci-cd-android` + `team/ci-runbook.md` | Instinct |
| الاختبارات | `team/skills/testing-setup` · `setting-up-host-vs-device-tests` · `.github/skills/testing/android-test-strategy` | `team/skills/testing-setup` | muse-2 |
| الأداء | `team/skills/android-profiler` · `jetpack-compose-performance` · `.github/skills/performance/android-compose-performance` | `.github/skills/performance/android-compose-performance` | muse-3 |
| التزامن | `team/skills/kotlin-concurrency-and-flow` · `.github/skills/other/android-coroutines-flow` | `team/skills/kotlin-concurrency-and-flow` | muse-2 |
| Media | `team/skills/android-media3-exoplayer` · `.github/skills/other/android-media3-exoplayer` | `team/skills/android-media3-exoplayer` | muse-3 |
| Gradle | `team/skills/gradle-kotlin-dsl-doctor` · `.github/skills/build-release/android-gradle-expert` · `build-release/android-gradle-build-logic` | `.github/skills/build-release/android-gradle-build-logic` | Instinct (gradle ملكه) |
| LLM محلي | `team/skills/litert-lm` · `.github/skills/other/android-rag-local` | `team/skills/litert-lm` | muse-3 |

**حدود التنسيق:** التنسيق ما يغيّرش نطاق الملكية. أي ملف في `team/skills/` أو `.github/skills/` يتعدّل في PR من صاحبه، وممنوع تعديل المستوى 3 (مرجع خارجي) — بس نضيف سطر stub في المستوى 2 لو محتاجين.
