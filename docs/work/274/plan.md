# خطة #274

1. `.github/workflows/merge-result.yml` — checkout على `refs/pull/<n>/merge`، نفس تجهيز JDK 17 وAndroid SDK
   وGradle 8.9 وكاش Robolectric بتاع `android.yml`، وبعده `:app:testDebugUnitTest`.
2. ملخص الرن: merge sha + head sha + base sha، وسطر بيقول إن التستات على نتيجة الدمج.
3. عند الفشل: عنوان بيقول «الفشل على نتيجة الدمج» وسطور الخطآت وآخر اللوج في الملخص.
4. `docs/work/274/` — الـspec والخطة دي، وسطر في `team/log.md` (ومعاه سطر مكتبة الـ50 مهارة اللي اتأجل).

## الدليل المطلوب

- رن أحمر حقيقي على تعارض دلالي: الفرعين أخضر لوحدهم ونتيجة الدمج حمرا، والـrun id في الإيفيدنس.
- رن أخضر على PR سليم، والملخص بيقول إنه اشتغل على merge sha.
