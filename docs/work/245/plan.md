# Plan — #245

## Files (4 ≤ 15)
1. `app/src/test/java/com/mohammad/sport/NetworkPolicyTest.kt` — استخراج `NetworkPolicyScan` (العلامات + الفحص) واستخدامها في التست القديم، ثم تضييق العلامات على بناء الاتصال.
2. `app/src/test/java/com/mohammad/sport/NetworkPolicyPrecisionTest.kt` — التستات التلاتة الجديدة على نفس الدالة بملفات اصطناعية.
3. `docs/work/245/spec.md`, `docs/work/245/plan.md`, `team/log.md`.

## Order
1. الـspec والـplan.
2. الكوميت الأحمر: استخراج `NetworkPolicyScan` بالعلامات **الحالية** (وفيها `"URL("` خام) + التست الجديد ⇒ `aUrlInsideAStringIsNotAConnection` بيقع على القيمة، والبناء بيتكومبايل.
3. التنفيذ: العلامات بقت بناء اتصال بس، من غير أي تغيير في التستات ⇒ أخضر.
4. `team/log.md` ثم الـPR.

## Test per criterion
- 1 → `everyMarkerIsAConnectionConstruct`.
- 2 → `aUrlInsideAStringIsNotAConnection`.
- 3 → `aRealConnectionCallFailsAndNamesTheFile`.
- 4 → `onlyTheOneTransportOpensConnections` (زي ما هو) و`theManifestKeepsInternetAndSaysWhy`.
- 5 → التستين بينادوا `NetworkPolicyScan.filesWithConnectionMarkers`.
- 6 → عدّاد التستات في رن `android`.

## Risks
- علامة `= URL(` بتفوت `URL(url)` اللي مش متسندة لمتغير — بس `openConnection(` و`HttpURLConnection` بيمسكوها، والاتنين في القائمة.
- `java.net.Socket` بتفوت `Socket(` المستورد؛ مقصودة زي ما الـissue كتبها، وأي اتصال جديد لازم يعدي على `NetworkGate` برضه.
- التست بيقرا ملفات من الشجرة، فمحتاج مسار السورس؛ الاختبار القديم بيجرب `src/main/java` و`app/src/main/java` وده ما اتغيّرش.
