# مصدر الأكل الأونلاين + الكاش

الفرع: `data/arabic-food-db`. الملفات المضافة: `domain/OffSearch.kt`، `data/OffSearchRepository.kt`، `data/OffSearchDao.kt`، `data/HttpUrlTransport.kt`، وتيست `OffSearchTest.kt`.

## 1. الـAPI: Open Food Facts — بحث بالاسم

`https://world.openfoodfacts.org/cgi/search.pl?search_terms=<كلمة>&search_simple=1&action=process&json=1&page_size=20&fields=code,product_name,product_name_ar,brands,nutriments,serving_quantity,serving_size`

السبب، بعد تجربة فعلية في 19 ديسمبر 2026:

| المحاولة | النتيجة |
| --- | --- |
| `cgi/search.pl?search_terms=جبنة` | 183 منتج، وفيه أسماء عربية (`فول مدمس` رجّع 26 منتج من أمريكانا ولونا وكاليفورنيا جاردن) |
| `api/v2/search?search_terms=جبنة` | تجاهل الكلمة ورجّع 4,974,279 (القاعدة كلها) |
| `api/v3/search?q=...` | مش موجود |
| `search.openfoodfacts.org/search?q=...` | شغال، بس خدمة تانية بشكل رد مختلف وحدود مختلفة |

الحدود: 10 عمليات بحث في الدقيقة (OFF)، و`RateLimiter` في الكود بيحترمها. البحث بيتبعت عند الضغط/الإرسال بس، مش مع كل حرف.

**التغطية العربية:** الأسماء العربية موجودة بشكل جيد للمنتجات المستوردة والمسجلة (فول مدمس، تونة، جبنة فيتا). الأكل المصري المطبوخ (`جبنة قريش` رجّع صفر) مش مغطى، وعشان كده الـseed المحلي هو اللي بيغطي الأكل المصري.

## 2. الكاش

1. كل استعلام بيتخزن في `search_cache` بمفتاح مطبّع (أ/إ/آ→ا، ة→ه، ى→ي، بدون تشكيل) عشان «جبنه» و«جبنة» ما يعملوش استعلامين، والصلاحية 7 أيام.
2. كل منتج راجع بيتخزن في `off_product` (اسم، براند، باركود، قيم لكل 100 جم، حصة) فبيبقى قابل للبحث أوفلاين، والسقف 2000 منتج — الأقدم بـ`fetched_at` بيتشال.
3. سقف الاستعلامات 300، و`meal_entry` بياخد نسخة من القيم وقت التسجيل فاليوم المسجل ما بيتغيرش لو الكاش اتنضف أو المنتج اتحدّث.

## 3. المطابقة العربية

`ArabicText.normalize` (موجود في `domain/FoodParser.kt`) هو نفس المطبّع المستخدم في البحث المحلي، وبيتطبق على:
- نتايج الـAPI (`OffSearchRank.score`) — ترتيب: مطابق 1.0، يبدأ بكلمة 0.8، جواه 0.5، كل الكلمات موجودة 0.4.
- استعلام الكاش (مفتاح واحد لكل تهجئة).
- إعادة محاولة واحدة بالتهجئة المطبّعة لو البحث الأصلي رجّع صفر.

## 4. التركيب

- `AndroidManifest.xml`: `<uses-permission android:name="android.permission.INTERNET" />` — التطبيق ما كانش فيه صلاحية نت خالص.
- `AppDb`: `abstract fun offSearchDao(): OffSearchDao` (مفيش أعمدة جديدة، فمفيش ميجريشن).
- `AppRepository`: `searchOnlineFoods(query, limit, allowNetwork)` و`refreshOnlineFoods(query, limit)`.
- الشاشة: `AddFoodForm` بتبني النتايج من `FoodParser.parse(query, foods, 8)` على الـseed. عشان الأونلاين يظهر: نادي `refreshOnlineFoods` عند الإرسال، وضيف النتايج (`FoodHit`) على نفس قائمة `CandidateUi` بـ`id` و`name` و`kcal100.toInt()` و`grams` — الـ`FoodHit` فيه كل الحقول دي.

## 5. الترخيص

راجع `app/src/main/assets/egypt-food-attribution.md` — قسم «البحث الأونلاين والكاش». Open Food Facts تحت ODbL 1.0 (القاعدة) وDbCL 1.0 (المحتوى الفردي)، والإسناد مطلوب، والصور مش بتتحمّل.
