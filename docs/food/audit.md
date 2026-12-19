# Food domain audit — muse-1

Base: main `2249d32e`. Scope: dataset loading, FoodParser, search ranking,
offline cache, meal suggestion, needsReview, per-food source/licence.
Every stage: what it does, what breaks on real Arabic input, what is untested.
Line references are to the base above.

Baseline scoreboard (before fixes): **49/60 = 81.7%** top-1 accuracy on 60
Egyptian Arabic queries over the real 235-row catalog, measured with an exact
local replica of `FoodParser.parse`; the same fixture runs in CI as
`FoodScoreboardTest`. Known dataset gaps (not parser defects): حواوشي,
بطاطس مقلية, رز بشعرية, كفتة and سلطة have no catalog row.

## 1. Dataset loading

What it does
- `data/FoodCatalog.kt:53-88` decodes `egypt-food-offline.json`
  (`ignoreUnknownKeys`), requires schema 1, non-blank version,
  count == rows == unique ids (`:55-56`), non-blank id/name/source dataset,
  finite non-negative macros, positive portion (`:58-60`). Kcal comes from
  the dataset, never macro-derived (`:65-66`). Barcode is derived from an
  `off:` id prefix (`:73`); aliases are blank-filtered/distinct (`:74`).
- `data/Seed.kt:22-36` decodes legacy `foods_ar.json` with no validation.
- `data/FoodDatasetUpgrade.kt:18-90` installs transactionally: same version
  is a no-op (`:20`); unedited rows update with nutrition snapshot + meal
  pinning on macro change (`:42-49`); edited rows are preserved and pended
  (`:50-53`); legacy rows match a unique catalog replacement by normalized
  name/alias with a branded-barcode guard (`:58-79`); removed unedited rows
  deprecate (`:80-83`); version, SHA-256 digests and pending ids persist
  (`:85-89`).

What breaks
- Validation holes: blank `kind`, `carb_basis`, portion label, `record_id`,
  `url` and `license` pass (`FoodCatalog.kt:58`); macros >100 g/100 g,
  macro sum >100, kcal >900 and huge portions pass (`:59-60`); `off:` with
  an empty suffix yields an empty barcode; duplicate barcodes and duplicate
  normalized Arabic names/aliases are not detected — the latter makes legacy
  matching ambiguous and pends the row (`FoodDatasetUpgrade.kt:66-67`).
  Header `locale`/`units` are not in the schema class, so a wrong-units file
  loads silently; `portion.kind`, `portion.source` and `recipe_components`
  provenance is dropped by `ignoreUnknownKeys`.
- `Seed.parse` loads duplicate ids, blank names, negative/NaN nutrition as
  baseline truth; duplicates collapse silently in upgrade (`:22-23`).
- Corrupt `sourceDigestsJson` throws on decode (`FoodDatasetUpgrade.kt:25`)
  inside the transaction: every launch retries and fails the whole upgrade.
  Same for a corrupt list column (`data/FoodConverters.kt:12`).
- Same-version install is a blind no-op (`:20`): deleted/corrupted catalog
  rows are never repaired until a version bump.
- Only macro changes pin meal nutrition (`:44-47`); name/portion-label
  changes rewrite history display without a snapshot.

Untested
- Every `FoodCatalog.read` rejection branch; `Seed.parse` invalid input;
  corrupt digest/list JSON; same-version repair; second-version upgrade.
  `FoodDatasetMigrationTest` covers one combined V1→V2 scenario, catalog
  row count/source labels, FTS, and backup round-trips.

## 2. FoodParser — aliases, thousands, quantity words

What it does
- `ArabicText.normalize` (`domain/FoodParser.kt:12-29`): Eastern/Persian
  digits to ASCII, Arabic decimal/thousands separators, diacritics stripped,
  `أ إ آ→ا`, `ى→ي`, `ة→ه`, `ؤ→و`, `ئ→ي`, tatweel removed, Latin thousands
  comma in `1,234` shape only (`:23`), other digit-internal `,`/`.` becomes
  a decimal point (`:24`).
- Aliases: searchable names are `nameAr + nameEn + aliasesAr` (`:64-65`);
  the parser invents no synonyms, so `فراخ/دجاج`, `طعمية/فلافل`, `عيش/خبز`,
  `رز/أرز` match only where the dataset carries the alias. Exact contiguous
  name/alias phrase earns +0.5 (`:83-84`).
- Quantity (`:45,47-54,90-110`): first number only; unit only immediately
  after it, longest key wins. Units جرام/جم/غرام, كيلو/كجم, مل, كوباية/كوب
  (240), معلقة (15), شريحة (30). No unit: 0–20 means count × portion,
  above 20 means raw grams (`:96-97`). No number: one portion.

What breaks on real Egyptian input (verified against code)
- Unit-prefix false positives, no word boundary (`:106`): `٣ جمبري` = 3 g,
  `٢ ملوخية`/`٢ ملح` = 2 g. Worst defect: silent, shrinks the log.
- Count cliff: `٢٥ بيضة` = 25 g; `١٥ فراخ` = 15 portions. Boundary invisible.
- Quantity words unsupported: `نص كوباية رز`, `ربع فرخة`, `اتنين بيض` fall
  back to one portion. Bare unit `كوباية رز` likewise (unit needs a digit).
- Fractions/leading decimal: `١/٢ كوباية` = one portion; `.٥ كوباية` =
  1200 g. Dot-thousands `1.000 جرام` = 1 g.
- Missing/plural units: `لتر`, `معلقة صغيرة` priced as tablespoon (15 g),
  `معالق`, `شرايح`, `رغيف/حبة/قطعة/طبق/علبة` only work by count accident.
- Multi-item input reads only the first quantity; attached `200جرام` parses
  quantity but pollutes name scoring.

Untested
- Every unit except جرام; prefix collisions; 20/21 boundary; quantity
  words; bare units; fractions; Persian digits; deprecated filtering;
  phrase bonus; tie order; null portion fallback. `FoodParserTest` has
  9 tests over a 4-food fixture.

## 3. Search ranking

What it does
- Deprecated rows excluded (`FoodParser.kt:63`); per query token length ≥2,
  exact token 1.0, substring either direction 0.5 (`:68-80`); score =
  hits / all query tokens + phrase bonus (`:83-84`); stable sort, top 5.

What breaks
- Quantity/unit tokens pollute the denominator (`٢٠٠ جرام فراخ` scores over
  3 tokens), so ranking is not comparable across phrasings; the phrase bonus
  grows proportionally for quantity queries. Scoreboard evidence:
  `٥٠٠ جرام فول` tops طعمية (alias contains فول), `٢٠٠ جرام فراخ` tops
  بيض فراخ.
- Substring matching has no length ratio/boundary: `رز` matches any token
  containing it; `بطاطس مقلية` tops طعمية مقلية because مقلية is exact and
  بطاطس has no fried row. No `ال`/clitic handling (`الفراخ` scores 0.5),
  no stemming (`فرخة` misses `فراخ`; scoreboard `فرخة مشوية` tops بطاطا).
- No token weighting or name-length penalty: generic tokens (مطبوخ، مقلي)
  count as much as the food token; alias-rich foods get more chances.
- No minimum score: any hit > 0 surfaces. Ties resolve by dataset order
  (`لبن` tops buffalo over cow purely by row order). Duplicate query
  tokens double-count. needsReview foods rank identically to reviewed ones;
  `parse()` receives no pending set (caller is non-owned UI — handoff).

Untested
- Ranking order among plausible foods, ties, `ال` queries, denominator
  effect, duplicates, threshold, limit, alias-vs-name priority.

## 4. Offline cache (Open Food Facts)

What it does
- `data/OffSearchRepository.kt:36-56` cache-first: rank newest 2000
  products in memory, network only when cache empty/stale (7-day query TTL,
  `:52,68-71`); fetch tries raw then folded spelling (`:73-83`); caps 2000
  products / 300 queries (`:92-120`). `domain/OffSearch.kt` builds URLs,
  ranks exact 1.0 / prefix-token 0.8 / substring 0.5 / all-tokens 0.4
  (`:67-86`), parses kcal-or-kJ with Arabic-name bonus (`:118-172`).
  `domain/OffBarcode.kt` checksums EAN-8/UPC-A/EAN-13, rate-limits, caches.

What breaks
- Brand is never ranked: online score uses names only
  (`OffSearch.kt:143-144`), cached rank passes null brand
  (`OffSearchRepository.kt:127`). «فول أمريكانا» is dropped online and
  unfindable from cache. English name is lost in cache.
- `resultJson` is write-only (`:110-117`); barcode-less products are
  dropped at parse (`OffSearch.kt:134-135`) and can never be recalled
  offline. No negative caching: repeated no-result queries burn the
  10/min budget (`OffSearchRepository.kt:52,80`).
- `refresh` double-consumes the limiter (`:61` then `:74`) and can report
  Offline after passing; one fetch can issue two requests on one token.
- Stale nutrition never expires; missing macros silently become 0.0
  (`:135-137`); portion label lost in cache; zero-kcal products excluded
  from rank though the catalog allows 0.
- `store()` non-transactional; trim orders only by `fetched_at` while one
  store shares `now`, so trimming can delete just-fetched rows arbitrarily
  (`OffSearchDao.kt:27-31`). TTL cleanup queries are never called.
- Barcode: Eastern-Arabic digits pass `isDigit()` but checksum arithmetic
  is wrong for them, so «٤٠٠٦٣٨١٣٣٣٩٣١» is rejected (`OffBarcode.kt:6-20`);
  NaN kcal passes the mapper (`:61`); `OffJson` does not decode `\uXXXX`
  escapes, so Arabic names arrive escaped (`:76-96`); `searchUrl` leaves
  Arabic/`&` unencoded (`:139-145`).

Untested
- The entire repository/DAO cache layer (TTL, trim, limiter, brand,
  staleness); serving variants; EAN-8/UPC-A and Arabic-digit barcodes;
  mapper/JSON/client/cache classes. `OffSearchTest` (7) and
  `OffBarcodeTest` (3) cover URL folding, rank folding, parse basics,
  checksum and limiter window.

## 5. Meal suggestion

What it does
- Clock buckets only: `MealTimes.suggestHour` BREAKFAST 5–10, LUNCH 11–15,
  DINNER 16–21, else SNACK (`data/UsualMeal.kt:14-22`). One saved template
  in SharedPreferences (`:28-41`), one-tap log into the clock bucket
  (`:66-81`). `domain/RecipesQuickAdd.kt` has no suggestion/search at all.

What breaks
- No history/frequency/recency, already-logged, remaining-calorie or
  fasting awareness; fixed buckets mislabel Ramadan nights and night-shift
  eating. `logNow` cannot be overridden and the template does not store its
  source meal (`:26,66-69`).
- Corrupt preferences JSON crashes `read()` with no fallback (`:32-34`);
  no schema version. SharedPreferences contradicts the DataStore rule
  (migration touches non-owned wiring — handoff).
- Deprecated/needsReview foods remain loggable via the template (`:45,74`);
  snapshot nutrition is pinned forever with no staleness flag (`:57-59`);
  single unnamed slot, silent overwrite; all items share one timestamp.
- `QuickAdd` default label is English "Quick add"
  (`RecipesQuickAdd.kt:195`); recipes forbid duplicate foodId ingredients;
  meal copy allows same-day repeats with no dedupe.

Untested
- Corrupt prefs, deprecated template items, overwrite, bucket-boundary
  logNow, duplicate-ingredient recipe, copy-to-same-day. `UsualMealTest`
  (5) and `RecipesQuickAddTest` (8) cover buckets, save/log, backup
  restore, recipe totals and copy rejections.

## 6. needsReview list

What it does
- `install()` carries the pending set forward (`FoodDatasetUpgrade.kt:26`)
  and adds: edited V2 rows (`:50-52`), legacy edited/unmatched/ambiguous/
  branded-collision rows (`:61-79`), removed unedited rows (`:80-82`).
  Sorted ids persist (`:85-89`).

What breaks
- No resolution path in owned code: nothing removes an id except legacy
  repointing (`:76`). Edited rows stay pending across every version (digest
  never recorded, version still advances) and their catalog updates never
  apply. Removed-but-edited rows escape review and stay searchable (`:80`).
  Removed unedited rows are deprecated and pended forever (`:81-82`).
  Pending ids are never pruned.
- Legacy matching ignores legacy aliases (`:65` vs catalog aliases
  `:29-32`), so an alias-only legacy food (فلافل vs طعمية) can never match.
  One edited catalog row also strands its legacy twin (`:51-54,69`).
- Only ids are stored — no reason, timestamp, or old-vs-new values — so no
  UI can explain the review. Pending state is invisible to ranking and to
  usual-meal logging. Review UI/entity fields are non-owned (handoff).

Untested
- Removed-edited, removed-unedited persistence, pruning, next-version
  behaviour, alias-only legacy match, any resolution.

## 7. Per-food source and licence lines

What it does
- Attribution asset is thorough: 235 items, version 2026-12-17.1, per-source
  terms (USDA CC0, OFF ODbL/DbCL share-alike warning, FAO non-commercial,
  falafel paper, cheese sources, CoFID review-only) and required in-app
  OFF attribution text (`egypt-food-attribution.md:19-27,46-51`).
- In code, `sourceLabel` is only the dataset name (`FoodCatalog.kt:76`);
  `sourceNote` joins note, description, record id, licence, carb basis and
  URL as bare unlabeled lines (`:77-84`).

What breaks
- A licence string is indistinguishable from a note; duplicates kept;
  blank licence passes validation; portion source/kind and recipe
  components are dropped at load, so per-food provenance is incomplete
  even though the dataset carries it. Cached OFF hits carry
  "Open Food Facts (ODbL)" (`OffSearch.kt:36`); whether the required
  attribution text is displayed is outside owned files.

Untested
- `sourceNote` content (licence/record/url lines), blank-licence rejection,
  portion-provenance retention.

## Top ten defects, priority order

1. Unit-prefix collisions shrink logs silently (`FoodParser.kt:106`).
2. Quantity words / bare units ignored (`نص كوباية`, `كوباية رز`).
3. Ranking denominator polluted by quantity tokens; substring false tops
   (`٥٠٠ جرام فول` → طعمية).
4. needsReview has no resolution; edited/removed rows stuck or invisible
   (`FoodDatasetUpgrade.kt:50-53,80-89`).
5. Brand queries unfindable online and from cache (`OffSearch.kt:143`,
   `OffSearchRepository.kt:127`).
6. Corrupt digest/list JSON aborts every upgrade
   (`FoodDatasetUpgrade.kt:25`, `FoodConverters.kt:12`).
7. Catalog validation holes incl. blank licence (`FoodCatalog.kt:58-60`).
8. Fractions / leading decimal / dot-thousands misparse.
9. Missing/plural Egyptian units; teaspoon priced as tablespoon.
10. Cache: double limiter, no negative caching, stale-as-truth, trim ties;
    barcode Arabic digits rejected, NaN mapped, escaped Arabic undecoded.

Fixes land test-first in small `m1/` PRs; the scoreboard number must rise
and never fall.
