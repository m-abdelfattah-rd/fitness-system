#!/usr/bin/env bash
# test-count (#273): عدد التستات ما ينقصش، وملف تست ما يخسرش assertions.
#   --self-test  بيختبر منطق العدّ والحكم، وممكن يفشل (وده المطلوب).
#   --check      بيقارن كل ملف تست في الفرع بنسخته في الـbase.
set -euo pipefail

summary() {
  if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then printf '%s\n' "$1" >> "$GITHUB_STEP_SUMMARY"; fi
  return 0
}

# test_removal_reason <body> → نص سبب حذف ملف تست من «Test-removal: ...» (فاضي لو مفيش)
test_removal_reason() {
  printf '%s\n' "${1:-}" \
    | grep -iE '^[[:space:]]*test-removal:' \
    | head -1 \
    | sed -E 's/^[[:space:]]*[Tt][Ee][Ss][Tt]-[Rr][Ee][Mm][Oo][Vv][Aa][Ll]:[[:space:]]*//' \
    | sed -E 's/[[:space:]]+$//' || true
}

# removal_allowed <total-base> <total-head> <reason> → 0 مسموح
# حذف ملف تست بيعدّي بس بسبب مكتوب، وبشرط إن إجمالي التستات ما نزلش (فيه بديل مكانه).
removal_allowed() {
  local base="$1" head="$2" reason="${3:-}"
  [ -n "$reason" ] || return 1
  [ "$head" -ge "$base" ] || return 1
  return 0
}

# counts <نص الملف> → "تستات فعالة assertions"
# الفعال = @Test ناقص @Ignore/@Disabled، لأن تعطيل تست موجود تناقص.
counts() {
  local text="${1:-}" tests ignored asserts
  tests=$(printf '%s\n' "$text" | grep -cE '(^|[[:space:]])@Test([[:space:](]|$)' || true)
  ignored=$(printf '%s\n' "$text" | grep -cE '(^|[[:space:]])@(Ignore|Disabled)([[:space:](]|$)' || true)
  asserts=$(printf '%s\n' "$text" | grep -oE '\b(assert[A-Za-z]*|assertThat|fail|shouldBe|expect|verify)\s*\(' | wc -l)
  printf '%s %s\n' "$((tests - ignored))" "$asserts"
}

# judge <base-text> <head-text> → 0 مسموح، 1 مرفوض، 2 مرفوض بسبب assertions
judge() {
  local b_tests b_asserts h_tests h_asserts
  read -r b_tests b_asserts <<< "$(counts "$1")"
  read -r h_tests h_asserts <<< "$(counts "$2")"
  [ "$h_tests" -lt "$b_tests" ] && return 1
  [ "$h_asserts" -lt "$b_asserts" ] && return 2
  return 0
}

self_test() {
  local fails=0 report=""
  ok() { echo "ok   $1"; report="${report}- ok: $1"$'\n'; }
  bad() { echo "FAIL $1"; report="${report}- **FAIL**: $1"$'\n'; fails=$((fails + 1)); }

  # expect <الاسم> <base> <head> <allow|deny>
  expect() {
    local got rc
    rc=0; judge "$2" "$3" || rc=$?
    got=allow; [ "$rc" -ne 0 ] && got=deny
    if [ "$got" = "$4" ]; then ok "$1"; else bad "$1 (متوقع $4، طلع $got)"; fi
  }

  local two='@Test
fun a() { assertEquals(1, 1) }

@Test
fun b() { assertTrue(true) }'
  local one='@Test
fun a() { assertEquals(1, 1) }'
  local weaker='@Test
fun a() { assertEquals(1, 1) }

@Test
fun b() { }'
  local ignored='@Test
fun a() { assertEquals(1, 1) }

@Ignore
@Test
fun b() { assertTrue(true) }'
  local three='@Test
fun a() { assertEquals(1, 1) }

@Test
fun b() { assertTrue(true) }

@Test
fun c() { assertNull(null) }'

  expect "زيادة تست مسموحة" "$two" "$three" allow
  expect "نفس العدد مسموح" "$two" "$two" allow
  expect "تست اتشال مرفوض" "$two" "$one" deny
  expect "assertion اتشالت من غير ما العدد يتغيّر مرفوض" "$two" "$weaker" deny
  expect "@Ignore على تست موجود مرفوض" "$two" "$ignored" deny
  expect "ملف تست جديد مسموح" "" "$one" allow
  expect "assertions أكتر مسموحة" "$one" "$two" allow

  # rt <الاسم> <base> <head> <سبب> <allow|deny>
  rt() {
    local got=deny
    if removal_allowed "$2" "$3" "$4"; then got=allow; fi
    if [ "$got" = "$5" ]; then ok "$1"; else bad "$1 (متوقع $5، طلع $got)"; fi
  }
  rt "حذف ملف تست بسبب والإجمالي ثابت مسموح" 423 423 "مجسّ مؤقت بيتشال والحارس الجديد بيغطي" allow
  rt "حذف ملف تست بسبب والإجمالي زاد مسموح" 423 424 "مجسّ مؤقت بيتشال والحارس الجديد بيغطي" allow
  rt "حذف ملف تست من غير سبب مرفوض" 423 423 "" deny
  rt "حذف ملف تست بسبب والإجمالي نزل مرفوض" 423 422 "سبب" deny

  summary "### test-count · self-test"$'\n'"$report"
  if [ "$fails" -gt 0 ]; then
    echo "self-test: $fails فشل — المنطق مش سليم."
    summary "**النتيجة:** $fails فشل."
    exit 1
  fi
  echo "self-test: كله نجح."
  summary "**النتيجة:** كله نجح."
}

check() {
  : "${BASE_REF:?BASE_REF مطلوب}"
  git fetch --no-tags --quiet origin "$BASE_REF"
  local base="origin/$BASE_REF" f rc base_text head_text bad=0 total_base=0 total_head=0 lines=""
  local bt ba ht ha

  while IFS= read -r f; do
    [ -z "$f" ] && continue
    head_text=$(cat "$f")
    if git cat-file -e "$base:$f" 2>/dev/null; then
      base_text=$(git show "$base:$f")
    else
      base_text=""
    fi
    read -r bt ba <<< "$(counts "$base_text")"
    read -r ht ha <<< "$(counts "$head_text")"
    total_base=$((total_base + bt))
    total_head=$((total_head + ht))
    rc=0; judge "$base_text" "$head_text" || rc=$?
    if [ "$rc" -eq 1 ]; then
      echo "::error file=$f::عدد التستات الفعالة نزل من $bt لـ $ht."
      lines="${lines}- \`$f\`: تستات $bt → $ht"$'\n'; bad=$((bad + 1))
    elif [ "$rc" -eq 2 ]; then
      echo "::error file=$f::الـassertions نزلت من $ba لـ $ha."
      lines="${lines}- \`$f\`: assertions $ba → $ha"$'\n'; bad=$((bad + 1))
    fi
  done < <(find app/src/test -name '*.kt' -type f | sort)

  # ملف تست اتشال بالكامل — بيعدّي بس بسبب مكتوب وإجمالي ما نزلش
  local removal_reason
  removal_reason=$(test_removal_reason "${PR_BODY:-}")
  while IFS= read -r f; do
    [ -z "$f" ] && continue
    if [ ! -f "$f" ]; then
      read -r bt ba <<< "$(counts "$(git show "$base:$f")")"
      if [ "$bt" -gt 0 ]; then
        if removal_allowed "$total_base" "$total_head" "$removal_reason"; then
          echo "::notice file=$f::ملف تست اتشال بسبب مكتوب، والإجمالي ما نزلش: $removal_reason"
          lines="${lines}- \`$f\`: الملف اتشال (كان فيه $bt تست) — **سبب معلن**: $removal_reason"$'\n'
        else
          echo "::error file=$f::ملف تست اتشال وفيه $bt تست، ومفيش سبب معلن كافي."
          lines="${lines}- \`$f\`: الملف اتشال (كان فيه $bt تست)"$'\n'; bad=$((bad + 1))
        fi
      fi
    fi
  done < <(git diff --name-only --diff-filter=D "$base...HEAD" -- 'app/src/test/**/*.kt' || true)

  echo "تستات فعالة: $total_base في الـbase → $total_head في الفرع · مخالفات: $bad"
  summary "### test-count"$'\n'"- تستات فعالة: $total_base → $total_head"$'\n'"- مخالفات: $bad"$'\n'"$lines"

  if [ "$bad" -gt 0 ]; then
    summary "**النتيجة:** مرفوض — تست اتشال أو اتضعّف."
    exit 1
  fi
  echo "مفيش تناقص في التستات ولا في الـassertions."
  summary "**النتيجة:** مسموح."
}

case "${1:---check}" in
  --self-test) self_test ;;
  --check) check ;;
  *) echo "usage: $0 --self-test|--check" >&2; exit 2 ;;
esac
