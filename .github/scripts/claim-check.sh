#!/usr/bin/env bash
# claim-check (#239): PR ما يلمسش ملف بره الأسطح اللي أعلنها.
#   --self-test  بيختبر منطق المطابقة والاستخراج نفسه، وممكن يفشل (وده المطلوب).
#   --check      بيقارن الأسطح المعلنة بتغييرات الـPR الحقيقية.
set -euo pipefail

# summary <text> → سطر في ملخص الرن (لو شغالين في Actions)
summary() {
  if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then printf '%s\n' "$1" >> "$GITHUB_STEP_SUMMARY"; fi
  return 0
}

# extract_surfaces <text> → مسار في كل سطر
# بياخد «Surfaces: a, b» من وصف الـPR، أو «... surfaces: a, b» من CLAIM comment.
extract_surfaces() {
  printf '%s\n' "${1:-}" \
    | grep -iE '(^|[[:space:]])surfaces:' \
    | sed -E 's/.*[Ss][Uu][Rr][Ff][Aa][Cc][Ee][Ss]:[[:space:]]*//' \
    | tr ',' '\n' \
    | sed -E 's/`//g; s/^[[:space:]]+//; s/[[:space:]]+$//; s/[[:space:]]+\(.*\)$//' \
    | grep -vE '^$' || true
}

# covered <file> <surfaces> → 0 لو الملف جوه الأسطح
covered() {
  local f="$1" s
  while IFS= read -r s; do
    [ -z "$s" ] && continue
    s="${s%/}"
    [ "$f" = "$s" ] && return 0
    case "$f" in "$s"/*) return 0 ;; esac
    case "$s" in
      *'*'*) case "$f" in $s) return 0 ;; esac ;;
    esac
  done <<< "${2:-}"
  return 1
}

self_test() {
  local fails=0 report=""
  ok() { echo "ok   $1"; report="${report}- ok: $1"$'\n'; }
  bad() { echo "FAIL $1"; report="${report}- **FAIL**: $1"$'\n'; fails=$((fails + 1)); }

  # expect <name> <file> <surfaces> <yes|no>
  expect() {
    local got=no
    if covered "$2" "$3"; then got=yes; fi
    if [ "$got" = "$4" ]; then ok "$1"; else bad "$1 (want $4, got $got)"; fi
  }

  expect "ملف بالاسم بالظبط" "app/A.kt" "app/A.kt" yes
  expect "ملف جوه مجلد معلن (بسلاش)" "app/src/test/java/X.kt" "app/src/test/" yes
  expect "ملف جوه مجلد معلن (بلا سلاش)" "docs/work/239/plan.md" "docs/work/239" yes
  expect "ملف بره الأسطح" "app/B.kt" "app/A.kt" no
  expect "بادئة مش مجلد" "app/src/testing/X.kt" "app/src/test" no
  expect "سطح بنجمة" "app/src/main/java/a/B.kt" "app/src/main/java/**/*.kt" yes
  expect "تاني سطح بيغطي" "docs/work/239/spec.md" $'.github/workflows/x.yml\ndocs/work/239' yes

  # st <name> <text> <expected lines>
  st() {
    local got
    got=$(extract_surfaces "$2")
    if [ "$got" = "$3" ]; then ok "$1"; else bad "$1 (want [$3], got [$got])"; fi
  }

  st "Surfaces: في وصف الـPR" $'## Summary\nSurfaces: `.github/workflows/x.yml`, docs/work/239/' $'.github/workflows/x.yml\ndocs/work/239/'
  st "surfaces: في CLAIM comment" "CLAIM instinct2 #239 2026-12-24T17:51:36Z surfaces: a.kt, b/c.kt" $'a.kt\nb/c.kt'
  st "من غير إعلان" $'## Summary\nمفيش حاجة' ""

  summary "### claim-check · self-test"$'\n'"$report"
  if [ "$fails" -gt 0 ]; then
    echo "self-test: $fails فشل — المنطق مش سليم."
    summary "**النتيجة:** $fails فشل — البوابة مش سليمة."
    exit 1
  fi
  echo "self-test: كله نجح."
  summary "**النتيجة:** كله نجح."
}

check() {
  : "${PR_NUMBER:?PR_NUMBER مطلوب}"
  : "${BASE_REF:?BASE_REF مطلوب}"
  local body="${PR_BODY:-}" surfaces issues changed f
  surfaces=$(extract_surfaces "$body")
  issues=$(gh pr view "$PR_NUMBER" --json closingIssuesReferences --jq '.closingIssuesReferences[].number' 2>/dev/null || true)

  if [ -z "$surfaces" ]; then
    for n in $issues; do
      surfaces=$(extract_surfaces "$(gh issue view "$n" --json comments --jq '.comments[].body' 2>/dev/null || true)")
      [ -n "$surfaces" ] && break
    done
  fi

  if [ -z "$surfaces" ]; then
    echo "::warning::الـPR مش معلن أسطحه — مفيش Surfaces: في الوصف ولا CLAIM comment على الـissue. تحذير مش أحمر لحد ما النموذج يبقى معتمد."
    exit 0
  fi

  echo "الأسطح المعلنة:"
  printf '%s\n' "$surfaces" | sed 's/^/  - /'
  summary "### claim-check · الأسطح المعلنة"$'\n'"$(printf '%s\n' "$surfaces" | sed 's/^/- /')"

  if [ -z "$issues" ]; then
    echo "::error::الـPR معلن أسطحه بس مش مربوط بـCloses #n — الشريحة لازم تقفل الـissue بتاعتها."
    exit 1
  fi
  echo "بيغلق: $(printf '%s' "$issues" | tr '\n' ' ')"

  git fetch --no-tags --quiet origin "$BASE_REF"
  changed=$(git diff --name-only "origin/$BASE_REF...HEAD")
  if [ -z "$changed" ]; then
    echo "مفيش ملفات متغيّرة."
    exit 0
  fi

  local bad=()
  while IFS= read -r f; do
    [ -z "$f" ] && continue
    if ! covered "$f" "$surfaces"; then bad+=("$f"); fi
  done <<< "$changed"

  echo "ملفات متغيّرة: $(printf '%s\n' "$changed" | grep -c .) · بره الأسطح: ${#bad[@]}"
  summary "### claim-check · النتيجة"$'\n'"- ملفات متغيّرة: $(printf '%s\n' "$changed" | grep -c .)"$'\n'"- بره الأسطح: ${#bad[@]}"
  if [ "${#bad[@]}" -gt 0 ]; then
    for f in "${bad[@]}"; do
      echo "::error file=$f::الملف ده بره الأسطح المعلنة — يا يتشال من الـPR يا يتضاف للسطح المعلن في الـissue."
      summary "- بره الأسطح: \`$f\`"
    done
    exit 1
  fi
  echo "كل الملفات المتغيّرة جوه الأسطح المعلنة."
}

case "${1:---check}" in
  --self-test) self_test ;;
  --check) check ;;
  *) echo "usage: $0 --self-test|--check" >&2; exit 2 ;;
esac
