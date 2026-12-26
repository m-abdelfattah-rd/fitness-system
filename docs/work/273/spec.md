# #273 — test-count

## المشكلة

عدد التستات بيتقاس بالعين من run summary، ومفيش حاجة بتمنع PR يشيل تست أو يفرّغه من الـassertions
ويفضل أخضر. `docs/process/operating-model-v2.md` §4 بيحط القاعدة في CI، و§6.1 G3 بيشترط إن عدد
التستات ما ينقصش، و§5.3 البند 4 بيمنع «test deleted, skipped, weakened, or assertion loosened».

## القرار

- التستات الفعالة = `@Test` ناقص `@Ignore` و`@Disabled`، لأن تعطيل تست موجود تناقص مش حياد.
- الـassertions = كل نداء لـ`assert*` أو `assertThat` أو `fail(` أو `shouldBe` أو `expect(` أو `verify(`.
- المقارنة لكل ملف في `app/src/test/**` بين الفرع و`git show <base>:<path>`.
- تناقص التستات الفعالة في أي ملف، أو تناقص assertions في أي ملف، أو حذف ملف تست كان فيه تست = أحمر.
- ملف تست جديد، أو زيادة، أو نفس العدد = أخضر.

## خارج النطاق

`slice-gate`، `merge-result`، `review-gate`. والحارس بيعدّ، مش بيحكم على جودة التست.
