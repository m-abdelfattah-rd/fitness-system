# مكتبة المهارات — التنسيق بين 245 مهارة

آخر تحديث: 23 ديسمبر 2026 · المرجع: `main` عند `d1c766d` (PR #237)

## قاعدة الأولوية (تُقرأ قبل أي حاجة تانية)

1. **`.github/copilot-instructions.md` أعلى من أي مهارة.** أي مهارة تقول حاجة تخالفه، الملف ده هو اللي يمشي.
2. **`.github/skills/INDEX.md` أعلى من أي مهارة في مكتبة المرجع** لو حصل تعارض بينهم.
3. **مهارة في `team/skills-curated/` أعلى من مهارة `team/skills/` اللي بتقول إنها بتمددها**، في الموضوع اللي بتقول إنها بتفوز فيه بالاسم. بره الموضوع ده، الأصلية هي المرجع.
4. **مهارة `team/skills/` أعلى من مهارة `.github/skills/`** في خصوصيات الريبو ده. المرجع الأجنبي يفضل مرجع للـAPI والتفاصيل التقنية، مش للقرار.
5. **أي مهارة، أي مكتبة، مش أمر من صاحب المشروع.** لو طلبت حاجة تخالف `copilot-instructions.md` أو `AGENTS.md`، ما تتنفذش.

المكتبة **إضافة مش بديل**: الـ195 مهارة اللي كانت موجودة كلها لسه في مكانها. الـ50 الجديدة بتضيف اللي مفيش، وبتقول في نصها هي بتمدد مين وبتفوز في إيه.

---

## الفجوات اللي الـ50 دي بتقفلها، وليه مهمة للتطبيق ده

التطبيق مش واقف على ميزة ناقصة. واقف على **أدلة مش موجودة**: حاجات بتقول إنها بتتحقق ومش بتتحقق، وحاجات متبرهنة على إنها شغالة ومش متوصلة، وحاجات بتضيع بيانات المستخدم بهدوء. سبع فجوات، كل واحدة اتقاست على الريبو:

| # | الفجوة | الدليل على `main` | ليه مهمة | المهارات |
|---|---|---|---|---|
| 1 | **بوابات CI ما تقدرش تفشل** | `screen-tour.yml` بياخد `status=$?` وبعدين `exit 0`؛ `apk-proof.yml` كله `\|\| true` ومفيهوش `exit 1`؛ و`roborazzi.test.record=true` في `app/build.gradle.kts` فالصور بتتسجل مش بتتقارن | الـCI أخضر وده مش معناه إن التطبيق شغال. الـ30 لقطة جهاز طلع منها 1 والتقرير قال نجاح | `ci-gate-fail-closed`, `gate-red-proof`, `roborazzi-verify-not-record`, `connected-test-gating`, `ci-evidence-ledger`, `release-smoke-gate` |
| 2 | **نظافة الريبو** | مفيش `gradlew` ولا `.gitignore`، و`README.md` بيقول `./gradlew`؛ وفيه ملف اسمه `tatus --short` في الجذر و`.tmp/.tmp/` | أول أمر في التوثيق بيفشل على أي نسخة جديدة، يعني البناء الحقيقي في CI بس | `repo-bootstrap-and-wrapper`, `repo-hygiene-and-stray-files`, `build-truth-baseline` |
| 3 | **منطق متبرهن ومش موصول بالواجهة** | `CalorieEngine` عنده 17 اختبار و`dailyTargets` مالوش أي نداء في الإنتاج؛ `AppViewModel.computedTarget` بيحسب نفس الرقم في 5 سطور، و`buildAssistantSnapshot` بيجمع الماكروز بـ`?: 0.0` | رقم السعرات اللي على الشاشة مش هو الرقم اللي عليه الاختبارات، والقيم الناقصة بتتحسب صفر | `domain-single-source-of-truth`, `tested-logic-wiring-audit`, `viewmodel-state-contract`, `missing-value-contract` |
| 4 | **أمان Room** | 37 جدول، 11 منهم مفيش DAO بيقرأهم ولا بيكتبهم، و4 DAO مالهمش نداء في الإنتاج (`usdaFoodDao`, `swarmProfileDao`, `swarmFoodDao`, `swarmFoodEntryDao`) | جداول ميتة = migrations أكتر، نسخ احتياطي أكبر، وسؤال "الجدول ده فيه إيه" من غير جواب | `room-dead-table-audit`, `room-migration-gate`, `room-backup-coupling`, `arabic-fts-search-integrity` |
| 5 | **توافق صيغة النسخ الاحتياطي** | `backupFormatVersion = 4`، `require(schema in 1..4)`، و`restoreRawTables` بيطلب تطابق أسماء الأعمدة بالحرف (`Column mismatch for <table>`) | أي تغيير في الـschema بيرفض كل النسخ القديمة، والرسالة اللي بتوصل للمستخدم "Unsupported backup format" | `backup-format-compatibility`, `restore-atomicity`, `dataset-seed-and-upgrade` |
| 6 | **الأرقام العربية وترتيب القراءة** | issue #93: سبع عيوب، منها الخلية اللي بتطبع الهدف قبل المستهلك، وسطر التمرين اللي بيطبع الوزن قبل التكرار، ونظامين أرقام، وصيغتين تاريخ | الأرقام في شاشة واحدة بتتنطق غلط، واختبار نصي مش بيشوف العيب ده أصلًا | `arabic-numeral-format-contract`, `rtl-reading-order-test`, `arabic-ui-copy-review`, `rtl-render-matrix` |
| 7 | **تكلفة لقطات الجهاز** | `docs/ui/captures/README.md`: 24 رندر مقابل **1 من 30** لقطة جهاز، والتلات إصلاحات (#83, #84, #85) ما ظبطوش مطابقة اللابل العربي، والفريق وقف على التكلفة | الـ30 صف بيدّعوا تغطية مش موجودة. المطلوب قرار: أنهي شاشة تستاهل لقطة جهاز | `device-capture-budget`, `rtl-render-matrix`, `empty-and-error-states` |

---

## اقرأ إيه الأول، وبعدين إيه (الترتيب اللي التطبيق محتاجه فعلًا)

الترتيب ده مش ترتيب الموضوعات، هو ترتيب **اللي بيفتح اللي بعده**. كل مرحلة بتقول لك إمتى تنتقل للتانية.

**المرحلة 0 — تعرف البناء شغال (قبل أي شغل)**
`build-truth-baseline` → `repo-bootstrap-and-wrapper` → `repo-hygiene-and-stray-files`.
تنتقل لما `./gradlew :app:testDebugUnitTest` يشتغل من نسخة نضيفة، وتلاقي عدد الاختبارات من الـXML.

**المرحلة 1 — تخلي البوابات تفشل**
`ci-gate-fail-closed` → `gate-red-proof` → `roborazzi-verify-not-record` → `connected-test-gating` → `ci-evidence-ledger`.
تنتقل لما كل بوابة ليها رِد بروف (run أحمر متسجل)، والـledger فيه صفوف.

**المرحلة 2 — رقم واحد للحقيقة**
`tested-logic-wiring-audit` → `domain-single-source-of-truth` → `missing-value-contract` → `viewmodel-state-contract`.
تنتقل لما `CalorieEngine` يبقى هو المصدر الوحيد لهدف اليوم، والاختبارات بتقيس المسار اللي بيوصل للشاشة.

**المرحلة 3 — البيانات ما تضيعش**
`room-dead-table-audit` → `room-migration-gate` → `room-backup-coupling` → `backup-format-compatibility` → `restore-atomicity`.
تنتقل لما يبقى فيه مصفوفة إصدارات للنسخ الاحتياطي (v1..v4) كلها بتستعيد أو بترفض برسالة مفهومة.

**المرحلة 4 — الشاشة تتقرأ صح**
`arabic-numeral-format-contract` → `rtl-reading-order-test` → `arabic-ui-copy-review` → `rtl-render-matrix` → `empty-and-error-states`.
تنتقل لما كل سطر فيه رقم يبقى عليه تأكيد على النص المرسوم، مش على النص المصدري.

**المرحلة 5 — تكمّل الناقص**
`feature-completion-ledger` → `open-pr-triage` → `burned-calories-surface` → `workout-logging-persistence` → `assistant-answer-grounding` → `food-catalog-accuracy` → `navigation-and-back-stack` → `settings-store-contract` → `theme-tokens-and-contrast` → `accessibility-touch-and-talkback` → `performance-budget-sd680` → `anr-and-crash-triage`.
تنتقل لما الـledger كله إما عنده دليل إغلاق أو له إصدار مفتوح بيحمله.

**المرحلة 6 — تنشر بأمان**
`dependency-and-sdk-policy` → `offline-and-no-gms-constraints` → `privacy-and-export-scope` → `licensing-and-attribution` → `release-signing-and-versioning` → `release-smoke-gate` → `device-install-proof` → `release-notes-and-changelog`.
تنتقل لما يبقى فيه APK موقّع ومتركّب على الموبايل، ولقطة من الموبايل، وsha256 في الـrelease.

**المرحلة 7 — الريبو يفضل صادق**
`docs-truth-audit` → `device-capture-budget` → `evidence-bundle-and-handoff` → `skill-library-maintenance` → `broken-reference-audit` → `definition-of-done`.

---

## الـ50 مهارة

العمود الأخير: **جديد** = مفيش حاجة بتغطيه في الـ195 · **يمدد** = بيمدد المهارات المكتوبة ويقول إنه بيفوز في إيه (والأصلية بتفضل مرجع للباقي).

| # | المهارة | امتى تستخدمها | الأصل |
|---:|---|---|---|
| 1 | `repo-bootstrap-and-wrapper` | أول ما تحتاج تبني من نسخة نضيفة، أو `./gradlew` في README مش موجود | جديد (يمدد `android-gradle-build-logic`, `gradle-kotlin-dsl-doctor`) |
| 2 | `repo-hygiene-and-stray-files` | قبل أي PR أو release، أو لما `git status` يبقى فيه ضوضاء | جديد (يمدد `git-workflow-and-versioning`) |
| 3 | `build-truth-baseline` | في أول كل جلسة وقبل أي "البناء شغال" | يمدد `android-build-verification`, `agent-evidence-bundle` |
| 4 | `dependency-and-sdk-policy` | قبل إضافة أو ترقية أي مكتبة أو SDK | يمدد `android-dependency-audit`, `android-api-compatibility` |
| 5 | `ci-gate-fail-closed` | وانت بتكتب أو بتراجع step في `.github/workflows/` | جديد (يمدد `android-ci-cd-expert`, `agent-verification-gates`) |
| 6 | `gate-red-proof` | بعد أي بوابة جديدة، وقبل ما تقول إنها بتحمي حاجة | جديد (يمدد `agent-verification-gates`, `doubt-driven-development`) |
| 7 | `ci-evidence-ledger` | لما تحتاج تعرف الـpipeline بيثبت إيه دلوقتي | جديد (يمدد `agent-evidence-bundle`, `read-ci`) |
| 8 | `roborazzi-verify-not-record` | لما اختبار لقطة المفروض يمسك تغيير بصري | جديد (يمدد `roborazzi`, `android-screenshot-testing`) |
| 9 | `connected-test-gating` | وانت بتضيف أو بتصلح اختبار على المحاكي | يمدد `android-device-testing`, `android-e2e-verification` |
| 10 | `release-smoke-gate` | قبل نشر أي APK | جديد (يمدد `android-release-readiness`, `android-ci-cd-release-playstore`) |
| 11 | `domain-single-source-of-truth` | لما رقم على الشاشة بيتحسب في أكتر من مكان | جديد (يمدد `compose-state-integrity`, `android-clean-architecture`) |
| 12 | `tested-logic-wiring-audit` | لما تلاقي كود عليه اختبارات ومحدش بيناديه | جديد (يمدد `agent-regression-analysis`, `code-simplification`) |
| 13 | `viewmodel-state-contract` | وانت بتضيف شاشة أو حالة في `AppViewModel` | يمدد `compose-state-integrity`, `compose-state-hoisting` |
| 14 | `missing-value-contract` | لما قيمة ممكن تغيب ومكانها افتراضي | يمدد `silent-input-contract` |
| 15 | `arabic-numeral-format-contract` | أي رقم أو تاريخ أو نسبة بتظهر للمستخدم | جديد (يمدد `arabic-rtl-*`, `rtl-localization`) |
| 16 | `rtl-reading-order-test` | سطر فيه رقم أو لاتيني وسط عربي | جديد (يمدد `arabic-rtl-mobile`, `compose-ui-testing-patterns`) |
| 17 | `arabic-ui-copy-review` | قبل دمج أي نص عربي جديد | يمدد `arabic-rtl-best-practices`, `android-localization-per-app-language` |
| 18 | `rtl-render-matrix` | شاشة جديدة أو تغيير ثيم | يمدد `android-screenshot-testing` |
| 19 | `room-dead-table-audit` | قبل أي تغيير schema، ولما تسأل "الجدول ده بيتقرأ فين" | جديد (يمدد `room-schema-change-gate`, `android-room-database`) |
| 20 | `room-migration-gate` | قبل رفع نسخة الـschema | يمدد `room-schema-change-gate`, `room-database` |
| 21 | `room-backup-coupling` | أي تغيير schema مع نسخة احتياطية | جديد (يمدد `room-schema-change-gate`, `android-serialization-offline-sync`) |
| 22 | `backup-format-compatibility` | قبل رفع `backupFormatVersion` أو تغيير الـDTO | جديد (يمدد `android-serialization-offline-sync`, `deprecation-and-migration`) |
| 23 | `restore-atomicity` | أي تغيير في مسار الاستيراد | جديد (يمدد `android-data-persistence`) |
| 24 | `dataset-seed-and-upgrade` | تعديل كتالوج الأكل أو الـseed | يمدد `fitness-nutrition`, `android-offline-first` |
| 25 | `arabic-fts-search-integrity` | البحث العربي بيرجع فاضي | جديد (يمدد `android-room-database`, `room-database`) |
| 26 | `feature-completion-ledger` | "فاضل إيه؟" أو خطة release | يمدد `android-feature-implementation`, `planning-and-task-breakdown` |
| 27 | `open-pr-triage` | 11 PR مفتوحين وقرارات مؤجلة | جديد (يمدد `write-pr`, `phase-audit`) |
| 28 | `burned-calories-surface` | توصيل سعرات التمرين للشاشات (#98–#101) | يمدد `fitness-nutrition`, `compose-state-integrity` |
| 29 | `workout-logging-persistence` | تسجيل تمرين من الشاشة للقاعدة | جديد (يمدد `android-room-database`) |
| 30 | `assistant-answer-grounding` | أي تغيير في المساعد أو الـsnapshot | جديد (يمدد `litert-lm`) |
| 31 | `food-catalog-accuracy` | تغيير الترتيب أو الـscoreboard | جديد (يمدد `fitness-nutrition`, `android-unit-testing`) |
| 32 | `offline-and-no-gms-constraints` | أي نداء شبكة أو مكتبة جوجل | يمدد `android-offline-first`, `android-connectivity` |
| 33 | `device-install-proof` | قبل أي كلام عن إن التطبيق شغال على الموبايل | جديد (يمدد `android-hardware-testing`, `android-adb-terminal`) |
| 34 | `performance-budget-sd680` | شاشة تقيلة أو إحساس بالبطء | جديد (يمدد `android-performance-audit`, `jetpack-compose-performance`) |
| 35 | `anr-and-crash-triage` | freeze أو crash من logcat | يمدد `anr-audit-and-fix`, `android-debugging-expert` |
| 36 | `empty-and-error-states` | شاشة جديدة أو مصدر بيانات جديد | يمدد `android-ui-states-validation` |
| 37 | `navigation-and-back-stack` | تاب جديد أو زر رجوع غريب | جديد (يمدد `navigation-3`, `android-navigation-3`) |
| 38 | `settings-store-contract` | إعداد جديد أو إعداد بيرجع لقيمته | يمدد `android-local-persistence-datastore` |
| 39 | `theme-tokens-and-contrast` | تغيير لون أو خط أو الثيم الغامق | يمدد `android-compose-design-system`, `android-material3-design-system` |
| 40 | `accessibility-touch-and-talkback` | زر بأيقونة، هدف صغير، TalkBack بالعربي | يمدد `android-compose-accessibility`, `android-accessibility` |
| 41 | `privacy-and-export-scope` | صلاحية، تصدير، لوج، أو مشاركة لقطة | يمدد `android-privacy-compliance`, `android-security-best-practices` |
| 42 | `licensing-and-attribution` | مكتبة، خط، فيديو، داتا، أو نشر | جديد |
| 43 | `release-signing-and-versioning` | بناء الـrelease أو تغيير الـkeystore | يمدد `android-ci-cd-release-playstore`, `android-release-readiness` |
| 44 | `release-notes-and-changelog` | نشر إصدار | يمدد `git-workflow-and-versioning`, `documentation-and-adrs` |
| 45 | `docs-truth-audit` | مستند بيقول لك شغّل حاجة | يمدد `documentation-and-adrs`, `agent-technical-documentation` |
| 46 | `skill-library-maintenance` | إضافة أو تعارض بين مهارتين | يمدد `using-agent-skills`, `context-engineering` |
| 47 | `broken-reference-audit` | مهارة بتشاور على ملف مش موجود | جديد (يمدد `using-agent-skills`) |
| 48 | `evidence-bundle-and-handoff` | تسليم شغل لناس تانية | يمدد `agent-evidence-bundle`, `mobile-feature-verification-loop` |
| 49 | `device-capture-budget` | قرار: أنهي شاشة تستاهل لقطة جهاز | جديد (يمدد `android-emulator-automation`, `android-maestro-e2e`) |
| 50 | `definition-of-done` | قبل أي "خلصت / اتحل / اتنشر" | يمدد `agent-evidence-bundle`, `agent-verification-gates`, `mobile-feature-verification-loop` |

**العدّ**: 19 مهارة جديدة بالكامل (مفيش حاجة في الـ195 بتغطي موضوعها) و31 بتمدد مهارات موجودة بالاسم. ولا واحدة منهم بتحذف أو تعدّل مهارة قديمة.

---

## خريطة التداخل: 11 مجموعة، ومين بيفوز في كل واحدة

المجموعات دي هي اللي بتخلي الوكيل يحتار بين مهارتين شبه بعض. القاعدة: **الجديدة بتفوز في خصوصيات التطبيق، والقديمة تفضل مرجع للـAPI.** لو الموضوع مش في الجديدة، ارجع للقديمة المذكورة.

| المجموعة | المهارات الموجودة (195) | المهارة الحاكمة دلوقتي | ملاحظة |
|---|---|---|---|
| **عربي وRTL** | `team/arabic-rtl-best-practices`, `team/arabic-rtl-mobile`, `team/rtl-localization`, `.github/ui/android-localization-per-app-language` | `arabic-numeral-format-contract` + `rtl-reading-order-test` + `arabic-ui-copy-review` | الأربعة الأصليين للتخطيط والاتجاه والترجمة. الأرقام وترتيب القراءة والنصوص بقت عند التلاتة الجداد |
| **Room** | `team/android-room-database`, `team/room-database`, `team/room-schema-change-gate`, `.github/data/android-room-database`, `.github/data/android-room-datastore`, `.github/data/android-data-persistence` | `room-migration-gate` + `room-dead-table-audit` + `room-backup-coupling` | `room-schema-change-gate` بيفضل مرجع للنية، والجديد بيمشي على السلسلة الفعلية v1→v6 والـschemas المصدّرة |
| **اختبار اللقطات** | `team/android-screenshot-testing`, `team/roborazzi`, `team/compose-ui-testing-patterns`, `.github/testing/android-screenshot-testing` | `roborazzi-verify-not-record` + `rtl-render-matrix` | القديمة للـAPI؛ الجديدة لقرار record مقابل verify، وللـmatrix بالـlocale |
| **حالة Compose** | `team/compose-state-and-effects`, `team/compose-state-hoisting`, `team/compose-state-integrity`, `.github/ui/android-compose-state-effects`, `.github/ui/android-state-management` | `viewmodel-state-contract` + `domain-single-source-of-truth` | `compose-state-integrity` بيفضل للحالة والـeffects؛ الجديدة لمحتوى الحالة (الناقص والفاشل) ومكان الرقم |
| **التنقل** | `team/navigation-3`, `.github/ui/android-navigation-3`, `.github/ui/android-navigation-expert`, `.github/ui/android-navigation-deeplinks` | `navigation-and-back-stack` | التطبيق مش بيستخدم Navigation 3؛ الجديدة بتوصف الـshell الحقيقي (9 تابات بحالة، مش NavController) |
| **الأداء** | `team/android-performance-observability`, `team/android-profiler`, `team/jetpack-compose-performance`, `.github/performance/*` (6) | `performance-budget-sd680` | القديمة للتقنية؛ الجديدة للميزانيات وطريقة القياس على SD680 |
| **CI** | `team/ci-cd-android` (فاضي عمليًا), `.github/build-release/android-ci-cd-expert`, `.github/build-release/ci-cd-and-automation`, `.github/build-release/android-ci-cd-release-playstore` | `ci-gate-fail-closed` + `gate-red-proof` + `ci-evidence-ledger` | القديمة لشكل الـpipeline؛ الجديدة لآلية إن الـstep يفشل وإثبات إنه بيفشل |
| **Gradle** | `team/gradle-kotlin-dsl-doctor`, `.github/build-release/android-gradle-expert`, `.github/build-release/android-gradle-build-logic`, `.github/performance/android-gradle-build-performance` | `repo-bootstrap-and-wrapper` | القديمة لبناء الـbuild logic؛ الجديدة للـwrapper والتوزيعة المثبّتة |
| **التخزين والإعدادات** | `team/android-local-persistence-datastore`, `.github/data/android-local-persistence-datastore`, `.github/data/android-data-persistence`, `.github/data/android-offline-first` | `settings-store-contract` + `restore-atomicity` | القديمة للـAPI؛ الجديدة لتقسيم DataStore مقابل Room وللاستعادة الذرّية |
| **الوصولية** | `.github/accessibility/android-accessibility`, `.github/accessibility/android-accessibility-guillemroca`, `.github/accessibility/android-compose-accessibility`, `team/android-compose-accessibility` | `accessibility-touch-and-talkback` | الجديدة بتضيف مرور TalkBack بالعربي وأحجام اللمس |
| **المعمارية** | `.github/process/android-architecture`, `.github/process/android-architecture-clean`, `.github/process/android-clean-architecture` | `domain-single-source-of-truth` | القديمة للحدود النظرية؛ الجديدة بتسمّي الحد اللي اتعدّى فعلًا في `AppViewModel` |

فيه تداخل تاني خارج الـ11 (الكوروتينات، اختبارات الوحدة، مراجعة الكود، الـdebugging) — دول مالهمش مهارة جديدة هنا، فالأصلية هي المرجع وخلاص.

---

## وين الـ195 مكانهم في الصورة

| المكتبة | العدد | إيه هي | إمتى تروح لها |
|---|---|---|---|
| `.github/skills/` | 146 | مهارات أندرويد من طرف تالت، 8 تصنيفات (ui, data, testing, build-release, performance, accessibility, process, other)، بيقراها Copilot | للـAPI والتفاصيل التقنية. الـ`INDEX.md` بتاعها بيقول كل واحدة إمتى تتقرأ. **اللي عليها ⛔ بتعتمد على Google Play Services أو Firebase أو Play Billing — ما تتستخدمش هنا** |
| `team/skills/` | 38 | مستندات الريبو بصوته: `mobile-feature-verification-loop`, `silent-input-contract`, `room-schema-change-gate`, `compose-state-integrity`, `agent-evidence-bundle` وغيرها | للنية والقواعد اللي الفريق كتبها بنفسه. خمسة منهم مسجلين في `AGENTS.md` كـregistry |
| `docs/swarm/skills/` | 11 | مهارات عملية من حقبة الـswarm: `open-branch`, `write-pr`, `read-ci`, `resolve-conflict`, `scope-check`, `add-screen`, `add-room-table`, `build-apk`, `code-review`, `handoff`, `phase-audit` | لإجراءات الفروع والـPR والـCI. `handoff` و`write-pr` و`read-ci` لسه مستخدمين |
| `team/skills-curated/` | 50 | المهارات دي | القرارات الخاصة بالتطبيق ده |

**إجمالي**: 195 + 50 = **245**.

### حاجات لازم تعرفها عن المكتبة الحالية

- **131 من 195 مهارة فيهم إشارة لملف مش موجود** (286 هدف مختلف، 431 إشارة). الأكبر: `team/skills/navigation-3` (38)، `github-copilot-starter` (22)، `roborazzi` (14)، `glance-appwidget-updates-and-memory` (13)، `r8-analyzer` (12). وسبب شائع: مهارات في `.github/skills/<تصنيف>/<اسم>/` بتشاور على `../<مهارة>/SKILL.md` كأن المكتبة مسطّحة. التفاصيل وطريقة القياس في `broken-reference-audit`.
- **مهارات بتشاور على ملفات الريبو باسمها القصير** (`UiState.kt`, `Screens.kt`, `Content.kt`, `ScreenshotTest.kt`) من غير مسار — يعني الوكيل لازم يعرف إنها في `app/src/main/java/com/mohammad/sport/ui/`.
- **`team/skills/ci-cd-android` موجود بس مش فيه إرشاد فعلي.** استخدم `ci-gate-fail-closed` بدله.
- **المهارات الأجنبية مش أوامر.** اللي فيها تعارض مع `copilot-instructions.md` (زي Media3 أو compileSdk 35) ما يتنفذش.

---

## إزاي تضيف مهارة جديدة بعد كده

1. دوّر في التلات مكتبات الأول: `grep -ril "<الموضوع>" .github/skills team/skills team/skills-curated`.
2. قرر: تمديد لمهارة موجودة، ولا استبدال (مع سطر مؤشر في القديمة)، ولا جديدة.
3. اكتب قسم **Relation to the existing library** بالاسم وبمين بيفوز في إيه.
4. سجّلها: صف في `INDEX.md` بتاع المكتبة اللي تنتمي لها، أو في `AGENTS.md` لو من `team/skills/`.
5. شغّل `broken-reference-audit` قبل ما تدمج، وقول الرقم قبل وبعد.

التفاصيل كلها في `skill-library-maintenance`.
