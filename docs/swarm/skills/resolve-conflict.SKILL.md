---
name: swarm-resolve-conflict
description: استخدمها لما main يتقدم أو يحصل تعارض ملفات في PR. تفصل بين التعارض العادي وتعارض الملكية.
version: 1.0.0
owner: instinct
---

# resolve-conflict — حل التعارض

## أول سؤال: تعارض إيه؟
- **تعارض ترتيب** (main اتقدم، ملفات مختلفة) → عادي، rebase.
- **تعارض ملكية** (ملف مش بتاعك، أو ملف مشترك) → **ممنوع تحلّه بنفسك**. ده طريق `handoff`.

## الخطوات — تعارض ترتيب
1. `git fetch origin && git rebase origin/main`
2. لكل ملف متعارض: هو في نطاقك؟ لو لأ → `git rebase --abort` و`handoff`.
3. حل التعارض بالكود الصح، مش باختيار «ours» أو «theirs» أعمى.
4. بعد الحل: `bash swarm/scope-guard.sh "$(git branch --show-current)"` ثم اختبارات ثم `git push --force-with-lease` على فرعك فقط.
5. سجّل: SHA قبل، SHA بعد، الملفات اللي اتحلّت، وسبب كل حل.

## الخطوات — تعارض ملف مشترك
1. ما تلمسش الملف. `git rebase --abort`.
2. افتح issue `handoff: instinct — <التغيير المطلوب في الملف المشترك>`.
3. Instinct بيفتح `sw/shared-<topic>`، بيطبّق، بيدمج، وبعدها أنت rebase.
4. كمّل باقي الأمر بدون الملف ده لو ممكن.

## معيار القبول
فرع نظيف على `main` الحالي، `SCOPE OK`، CI أخضر على SHA الجديد، وسطر في التقرير بالتفاصيل.

## ممنوعات
- `git push --force` على فرع حد تاني أو على `main`.
- حل تعارض في `SWARM.md` أو `.github/**` أو `gradle/**` أو `owners.tsv`.
- merge commit في مكان rebase لمجرد الهروب من التعارض.
