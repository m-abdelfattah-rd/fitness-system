# Spec — #245: حراسة الشبكة تفشل على اتصال حقيقي بس

## Problem
`NetworkPolicyTest` بيدوّر على العلامة `"URL("` كجزء من نص الملف، فأي ملف فيه `"URL("` جوه نص (زي رابط في رسالة أو تعليق أو `const val DOCS = "https://…/URL("`) بيفشل البناء من غير أي اتصال. الملاحظة دي مسجّلة على PR #170 من قرار #125 ولسه مش متعالجة على main (اتحقّق يوم 26 ديسمبر 2026: `networkMarkers` فيه `"URL("` خام، والمقارنة `text.contains(marker)`).

## Outcome
الحراسة تفشل على **بناء اتصال** بس، وتفضل تفشل على أي نداء اتصال تاني. النص اللي فيه رابط مش بيفشل حاجة، والملف الوحيد المسموح يفضل `HttpUrlTransport.kt`.

## Non-goals
- تغيير `NetworkGate` أو `HttpUrlTransport`: القرار وسلوكه زي ما هما.
- تحليل كود حقيقي (AST) بدل مطابقة نص: الشريحة بتصلّح العلامات مش بتبني محلل.
- فحص ملفات غير Kotlin في `src/main`: النطاق زي ما هو.

## Acceptance criteria
1. العلامات بقت بناء اتصال فعلي بس: `= URL(`, `openConnection(`, `HttpURLConnection`, `OkHttpClient`, `java.net.Socket`, `HttpClient` — مفيش `"URL("` خام: `everyMarkerIsAConnectionConstruct`.
2. ملف فيه رابط جوه نص مش بيفشل الفحص: `aUrlInsideAStringIsNotAConnection`.
3. ملف فيه `URL("https://…").openConnection()` بيفشل، والرسالة بتسمّي الملف: `aRealConnectionCallFailsAndNamesTheFile`.
4. `HttpUrlTransport.kt` لسه الملف الوحيد اللي بيتلاقى، والاختبار القديم بيفضل شغال زي ما هو: `onlyTheOneTransportOpensConnections`.
5. القاعدة نفسها في مكان واحد: التست القديم والتست الجديد بيستخدموا `NetworkPolicyScan` واحدة.
6. `android run: <run id>` أخضر + عدّاد تستات + أسماء التستات الجديدة في الإيفيدنس.

## Evidence
`android run: <run id> · job build · <tests> tests, <failures> failures · <conclusion>` — أحمر على علامة النص قبل التنفيذ، وأخضر بعده.

## Rollback
رجوع `NetworkPolicyTest.kt` و`NetworkPolicyPrecisionTest.kt` لـ`main`. مفيش تغيير في كود التطبيق ولا في الداتابيز.

## Shipped
(يتكتب بعد الدمج)
