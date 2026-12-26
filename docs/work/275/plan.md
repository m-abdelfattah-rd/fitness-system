# خطة #275

1. `.github/scripts/review-gate.sh` — `marker` بيقرا علامة واحدة، `checklist_counts` بيعدّ بنود الحكم،
   و`judge` بيطبّق الشروط السبعة؛ `--self-test` 12 حالة وبيشغّل جوه الـworkflow قبل الفحص.
2. `.github/workflows/review-gate.yml` — بيشتغل على `pull_request` وعلى تعليقات الـPR (عشان العلامات
   بتتكتب في تعليق)، وبيمرّر رقم الـPR من الحدثين.
3. `docs/work/275/` — الـspec والخطة دي، وسطر في `team/log.md`.

## الدليل المطلوب

- رن أحمر على نسخة بتتأكد بس إن فيه `REVIEWER` (الحالات الباقية بتفشل في الـself-test).
- رن أحمر حقيقي على PR من غير `REVIEWER`.
- رن أخضر لما العلامات والحكم الثمانية يتكتبوا.
