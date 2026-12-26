#!/usr/bin/env bash
# review-gate (#275): المراجعة المستقلة قبل الدمج، بعلامات الوكلاء في التعليقات.
#   --self-test  بيختبر منطق قراءة العلامات والحكم، وممكن يفشل (وده المطلوب).
#   --check      بيقرا العلامات على الـPR الحقيقي ويحكم.
#
# ليه علامات مش GitHub reviews: كل الكوميتات في الريبو بتتكتب بحساب واحد، فـGitHub ما بيفرقش
# بين الوكلاء على مستوى الحساب. الهوية اللي بتفرق هي معرّف الوكيل اللي بيكتبه في تعليق،
# زي ما CLAIM بيعمل بالظبط.
set -euo pipefail

summary() {
  if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then printf '%s\n' "$1" >> "$GITHUB_STEP_SUMMARY"; fi
  return 0
}

# marker <text> <NAME> → قيمة العلامة (فاضية لو مفيش)
marker() {
  printf '%s\n' "${1:-}" \
    | grep -iE "^[[:space:]]*$2:" \
    | head -1 \
    | sed -E "s/^[[:space:]]*[A-Za-z-]+:[[:space:]]*//" \
    | sed -E 's/[[:space:]]+$//' || true
}

# review_exemption_reason <body> → سبب إعفاء معلن من «Review-exemption: ...» (فاضي لو مفيش)
review_exemption_reason() {
  printf '%s\n' "${1:-}" \
    | grep -iE '^[[:space:]]*review-exemption:' \
    | head -1 \
    | sed -E 's/^[[:space:]]*[Rr][Ee][Vv][Ii][Ee][Ww]-[Ee][Xx][Ee][Mm][Pp][Tt][Ii][Oo][Nn]:[[:space:]]*//' \
    | sed -E 's/[[:space:]]+$//' || true
}

# checklist_counts <text> → "العدد الكلي للبنود، عدد الـFAIL"
# البنود بتتكتب «1. PASS — ...» أو «3. FAIL — ...» جوه بلوك الحكم.
checklist_counts() {
  local text="${1:-}" total fail
  total=$(printf '%s\n' "$text" | grep -cE '^[[:space:]]*[0-9]+[.)][[:space:]]+(PASS|FAIL)([[:space:]]|$)' || true)
  fail=$(printf '%s\n' "$text" | grep -cE '^[[:space:]]*[0-9]+[.)][[:space:]]+FAIL([[:space:]]|$)' || true)
  printf '%s %s\n' "$total" "$fail"
}

# judge <claim-author> <reviewer> <verdict> <items> <fails> <merged-by> <has-claim>
# → 0 مسموح، 1 مرفوض. السبب في STDOUT.
judge() {
  local claim="$1" reviewer="$2" verdict="$3" items="$4" fails="$5" merged="$6" hasclaim="$7" exempt="${8:-}"
  if [ "$hasclaim" != "yes" ]; then echo "مفيش CLAIM على الـissue — تحذير مش حكم"; return 0; fi
  # اللي مينفعش يتعفى أبداً: مراجع هو المؤلف، أو بند FAIL، أو دامج هو المؤلف.
  if [ -n "$reviewer" ] && [ "$reviewer" = "$claim" ]; then echo "المراجع هو نفسه صاحب الـCLAIM ($claim)"; return 1; fi
  if [ "$fails" -gt 0 ]; then echo "فيه $fails بند FAIL — الدمج ممنوع"; return 1; fi
  if [ -n "$merged" ] && [ "$merged" = "$claim" ]; then echo "الدامج هو نفسه المؤلف ($claim)"; return 1; fi
  if [ -z "$reviewer" ] || [ -z "$verdict" ] || [ "$items" -lt 8 ]; then
    if [ -n "$exempt" ]; then echo "إعفاء معلن (السبب: $exempt) — المراجعة المستقلة لسه مش موجودة"; return 0; fi
  fi
  if [ -z "$reviewer" ]; then echo "مفيش REVIEWER: على الـPR"; return 1; fi
  if [ -z "$verdict" ]; then echo "مفيش REVIEW: <agent-id> APPROVE"; return 1; fi
  case "$verdict" in
    *APPROVE) ;;
    *) echo "الحكم مش APPROVE: $verdict"; return 1 ;;
  esac
  local vwho="${verdict%% *}"
  if [ "$vwho" != "$reviewer" ]; then echo "الحكم مكتوب باسم $vwho والمراجع المعلن $reviewer"; return 1; fi
  if [ "$items" -lt 8 ]; then echo "بنود المراجعة $items من 8 — لازم الثمانية"; return 1; fi
  echo "المراجعة مستقلة وسليمة: $reviewer راجع شغل $claim"
  return 0
}

self_test() {
  local fails=0 report=""
  ok() { echo "ok   $1"; report="${report}- ok: $1"$'\n'; }
  bad() { echo "FAIL $1"; report="${report}- **FAIL**: $1"$'\n'; fails=$((fails + 1)); }

  # expect <الاسم> <claim> <reviewer> <verdict> <items> <fails> <merged> <hasclaim> <allow|deny>
  expect() {
    local out rc got
    rc=0; out=$(judge "$2" "$3" "$4" "$5" "$6" "$7" "$8") || rc=$?
    got=allow; [ "$rc" -ne 0 ] && got=deny
    if [ "$got" = "$9" ]; then ok "$1"; else bad "$1 (متوقع $9، طلع $got: $out)"; fi
  }

  # expect_ex <الاسم> <claim> <reviewer> <verdict> <items> <fails> <merged> <hasclaim> <سبب> <allow|deny>
  expect_ex() {
    local out rc got
    rc=0; out=$(judge "$2" "$3" "$4" "$5" "$6" "$7" "$8" "$9") || rc=$?
    got=allow; [ "$rc" -ne 0 ] && got=deny
    if [ "$got" = "${10}" ]; then ok "$1"; else bad "$1 (متوقع ${10}، طلع $got: $out)"; fi
  }

  expect "مراجع مستقل وحكم سليم" "instinct2" "muse-1" "muse-1 APPROVE" 8 0 "" yes allow
  expect "من غير REVIEWER" "instinct2" "" "" 0 0 "" yes deny
  expect "المراجع هو المؤلف" "instinct2" "instinct2" "instinct2 APPROVE" 8 0 "" yes deny
  expect "من غير حكم" "instinct2" "muse-1" "" 0 0 "" yes deny
  expect "الحكم REQUEST-CHANGES" "instinct2" "muse-1" "muse-1 REQUEST-CHANGES" 8 0 "" yes deny
  expect "الحكم باسم حد تاني" "instinct2" "muse-1" "muse-2 APPROVE" 8 0 "" yes deny
  expect "سبعة بنود بس" "instinct2" "muse-1" "muse-1 APPROVE" 7 0 "" yes deny
  expect "بند FAIL" "instinct2" "muse-1" "muse-1 APPROVE" 8 1 "" yes deny
  expect "الدامج هو المؤلف" "instinct2" "muse-1" "muse-1 APPROVE" 8 0 "instinct2" yes deny
  expect "لسه مش مدموج — مسموح" "instinct2" "muse-1" "muse-1 APPROVE" 8 0 "" yes allow
  expect "PR من غير CLAIM = تحذير" "" "" "" 0 0 "" no allow
  expect_ex "إعفاء معلن بيغطي غياب المراجع" "instinct2" "" "" 0 0 "" yes "البوابة نفسها" allow
  expect_ex "إعفاء مش بيغطي بند FAIL" "instinct2" "muse-1" "muse-1 APPROVE" 8 1 "" yes "سبب" deny
  expect_ex "إعفاء مش بيغطي مراجع = المؤلف" "instinct2" "instinct2" "instinct2 APPROVE" 8 0 "" yes "سبب" deny

  # قراءة العلامات من نص حقيقي
  local text='REVIEWER: muse-1
REVIEW: muse-1 APPROVE
1. PASS — كل معيار ليه تست
2. PASS — التست الأحمر موجود
3. PASS — الديف جوه الأسطح
4. PASS — مفيش تست اتشال
5. PASS — مفيش سر
6. PASS — الأرقام العربية
7. PASS — اللقطات موجودة
8. PASS — الإيفيدنس كامل'
  local r v it
  r=$(marker "$text" REVIEWER); v=$(marker "$text" REVIEW); read -r it _ <<< "$(checklist_counts "$text")"
  if [ "$r" = "muse-1" ] && [ "$v" = "muse-1 APPROVE" ] && [ "$it" = "8" ]; then ok "قراءة العلامات من بلوك حقيقي"; else bad "قراءة العلامات (reviewer=$r verdict=$v items=$it)"; fi

  summary "### review-gate · self-test"$'\n'"$report"
  if [ "$fails" -gt 0 ]; then
    echo "self-test: $fails فشل — المنطق مش سليم."
    summary "**النتيجة:** $fails فشل."
    exit 1
  fi
  echo "self-test: كله نجح."
  summary "**النتيجة:** كله نجح."
}

check() {
  : "${PR_NUMBER:?PR_NUMBER مطلوب}"
  local body text claim reviewer verdict items fails merged hasclaim issues out rc
  body=$(gh pr view "$PR_NUMBER" --json body --jq '.body' 2>/dev/null || true)
  text=$(gh pr view "$PR_NUMBER" --json body,comments --jq '(.body // "") + "\n" + ([.comments[].body] | join("\n"))' 2>/dev/null || true)
  issues=$(gh pr view "$PR_NUMBER" --json closingIssuesReferences --jq '.closingIssuesReferences[].number' 2>/dev/null || true)

  claim=""
  hasclaim=no
  for n in $issues; do
    local ctext
    ctext=$(gh issue view "$n" --json body,comments --jq '(.body // "") + "\n" + ([.comments[].body] | join("\n"))' 2>/dev/null || true)
    claim=$(printf '%s\n' "$ctext" | grep -iE '^[[:space:]]*CLAIM[[:space:]]' | head -1 | awk '{print $2}' || true)
    [ -n "$claim" ] && { hasclaim=yes; break; }
  done

  local exempt
  exempt=$(review_exemption_reason "${PR_BODY:-}")
  reviewer=$(marker "$text" REVIEWER)
  verdict=$(marker "$text" REVIEW)
  merged=$(marker "$text" MERGED-BY)
  read -r items fails <<< "$(checklist_counts "$text")"

  echo "المؤلف (CLAIM): ${claim:-—} · المراجع: ${reviewer:-—} · الحكم: ${verdict:-—} · بنود: $items (FAIL: $fails) · الدامج: ${merged:-—}"
  summary "### review-gate"$'\n'"- إعفاء معلن: ${exempt:-—}"$'\n'"- المؤلف (CLAIM): ${claim:-—}"$'\n'"- المراجع: ${reviewer:-—}"$'\n'"- الحكم: ${verdict:-—}"$'\n'"- بنود المراجعة: $items (FAIL: $fails)"$'\n'"- الدامج: ${merged:-—}"

  rc=0; out=$(judge "$claim" "$reviewer" "$verdict" "$items" "$fails" "$merged" "$hasclaim" "$exempt") || rc=$?
  echo "$out"
  summary "- النتيجة: $out"
  if [ "$rc" -ne 0 ]; then
    echo "::error::$out"
    exit 1
  fi
  if [ "$hasclaim" = "no" ]; then
    echo "::warning::الـPR مش مربوط بـCLAIM — تحذير مش أحمر لحد ما النموذج يبقى معتمد."
  fi
  echo "المراجعة المستقلة تمام."
}

case "${1:---check}" in
  --self-test) self_test ;;
  --check) check ;;
  *) echo "usage: $0 --self-test|--check" >&2; exit 2 ;;
esac
