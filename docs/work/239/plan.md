# خطة #239

1. `.github/scripts/claim-check.sh` — استخراج الأسطح من الوصف أو من CLAIM comment، ومطابقة
   `covered`، و`--self-test` بيختبر المنطق نفسه، و`--check` بيشتغل على تغييرات الـPR.
2. `.github/workflows/claim-check.yml` — بيشغّل الـself-test الأول وبعده الفحص الحقيقي على
   `git diff origin/<base>...HEAD`.
3. `.github/PULL_REQUEST_TEMPLATE.md` — قسم `Surfaces:` عشان الإعلان يبقى جزء من الوصف نفسه.

## الدليل المطلوب

- رن أحمر على منطق ناقص (مطابقة بالاسم بالظبط بس) قبل الإصلاح — الـself-test بيفشل ٤ حالات.
- رن أحمر حقيقي على ملف بره الأسطح المعلنة، وبيسمّي الملف.
- رن أخضر بعد ما الملف الغريب يتشال.
